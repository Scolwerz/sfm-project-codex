package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.TicketConfirmationRequest;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketDto;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketStatusRequest;
import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {
    private static final List<TicketStatus> BLOCKING_STATUSES = List.of(
                                TicketStatus.ACCEPTED,
                                TicketStatus.IN_PROGRESS,
                                TicketStatus.WAITING_FOR_PARTS,
                                TicketStatus.AWAITING_CUSTOMER);

    private final AccessService access;
    private final TicketViewMapper ticketMapper;
    private final UserRepository users;
    private final ServiceTypeRepository services;
    private final TicketRepository tickets;

    public TicketService(AccessService access, TicketViewMapper ticketMapper, UserRepository users, ServiceTypeRepository services, TicketRepository tickets) {
        this.access = access;
        this.ticketMapper = ticketMapper;
        this.users = users;
        this.services = services;
        this.tickets = tickets;
    }


    // Ticket elfogadás (szerelőhöz rendelés)
    private void acceptTicket(Ticket ticket, User mechanic) {
        boolean alreadyAccepted = ticket.getStatus() != TicketStatus.PENDING;
        boolean hasScheduleConflict = tickets.mechanicOverlap(mechanic.getId(), BLOCKING_STATUSES, ticket.getStartAt(), ticket.getEndAt());
        if (alreadyAccepted || hasScheduleConflict)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A ticketet már elfogadták, vagy ütközik egy saját időpontoddal.");
        
        ticket.setMechanic(mechanic);
        ticket.setStatus(TicketStatus.ACCEPTED);
    }

    // Szerelőhöz rendelt ticket státuszmódosítása
    private void updateAssignedTicket(Ticket ticket, User mechanic, TicketStatus nextStatus) {
        checkAssignedMechanic(ticket, mechanic);
        validateStatusTransition(ticket.getStatus(), nextStatus);

        ticket.setStatus(nextStatus);
        if (nextStatus == TicketStatus.PENDING)
            ticket.setMechanic(null);
        if (nextStatus == TicketStatus.AWAITING_CUSTOMER)
            ticket.setClosedAt(LocalDateTime.now());
    }

    // Ellenőrzi hogy a szerelőhöz tartozik-e a ticket
    private void checkAssignedMechanic(Ticket ticket, User mechanic) {
        boolean isAssignedToMechanic = ticket.getMechanic() != null && ticket.getMechanic().getId().equals(mechanic.getId());
        if (!isAssignedToMechanic)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Csak a hozzárendelt szerelő módosíthatja ezt a munkát.");
    }

    // Ellenőrzi a státuszváltás érvényességét
    private void validateStatusTransition(TicketStatus currentStatus, TicketStatus nextStatus) {
        boolean isValidTransition = switch (currentStatus) {
            case ACCEPTED -> nextStatus == TicketStatus.IN_PROGRESS || nextStatus == TicketStatus.PENDING;
            case IN_PROGRESS ->nextStatus == TicketStatus.WAITING_FOR_PARTS || nextStatus == TicketStatus.AWAITING_CUSTOMER;
            case WAITING_FOR_PARTS -> nextStatus == TicketStatus.IN_PROGRESS;
            case COMPLAINT -> nextStatus == TicketStatus.IN_PROGRESS;
            default -> false;
        };
        if (!isValidTransition)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Érvénytelen státuszváltás.");
        
    }

    // Ügyfél jogosultságának ellenőrzése
    private void checkCustomerOwnership(Ticket ticket, User customer) {
        if (!customer.getId().equals(ticket.getCustomer().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    // Foglalás részleteinek megtekintési jogosultsága
    private void checkDetailPermission(Ticket ticket, User user) {
        boolean isCustomer = user.getRole() == Role.CUSTOMER;
        boolean isMechanic = user.getRole() == Role.MECHANIC;
        boolean isAssignedToOtherMechanic = ticket.getMechanic() != null && !user.getId().equals(ticket.getMechanic().getId());

        if (isCustomer)
            checkCustomerOwnership(ticket, user);

        if (isMechanic && ticket.getStatus() != TicketStatus.PENDING && isAssignedToOtherMechanic)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    // Foglalás lekérdezése státusz alapján
    private List<Ticket> findTicketsByStatus(String status) {
        if (status == null)
            return tickets.findAllByOrderByCreatedAtDesc();

        TicketStatus ticketStatus = TicketStatus.valueOf(status);
        return tickets.findByStatusOrderByCreatedAtDesc(ticketStatus);
    }

    private List<Ticket> findVisibleTickets(String status, User user) {
        if (user.getRole() == Role.ADMIN)
            return findTicketsByStatus(status);

        if (status == null)
            return tickets.findByStatusOrMechanicIdOrderByCreatedAtDesc(TicketStatus.PENDING, user.getId());

        TicketStatus ticketStatus = TicketStatus.valueOf(status);
        if (ticketStatus == TicketStatus.PENDING)
            return tickets.findByStatusOrderByCreatedAtDesc(ticketStatus);
        return tickets.findByStatusAndMechanicIdOrderByCreatedAtDesc(ticketStatus, user.getId());
    }





    // Ticketek listája státusz és jog alapján
    public List<TicketDto> list(String status, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.MECHANIC, Role.ADMIN);

        return findVisibleTickets(status, user).stream()
                .map(ticketMapper::toDto)
                .toList();
    }

    // Ticket adatainak lekérdezése
    public TicketDto detail(Long id, HttpSession session) {
        User user = access.currentUser(session);
        Ticket ticket = tickets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        
        checkDetailPermission(ticket, user);
        
        return ticketMapper.toDto(ticket);
    }

    // Ticket státusz módosítés
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketDto status(Long id, TicketStatusRequest body, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.MECHANIC, Role.ADMIN);
        services.lockAllForBooking();

        Ticket ticket = tickets.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        TicketStatus nextStatus = body.status();
        if (nextStatus == TicketStatus.ACCEPTED)
            acceptTicket(ticket, user);
        else
            updateAssignedTicket(ticket, user, nextStatus);

        return ticketMapper.toDto(ticket);
    }


    @Transactional
    public TicketDto confirm(Long id, TicketConfirmationRequest body, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Ticket ticket = tickets.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        
        checkCustomerOwnership(ticket, user);
        if (ticket.getStatus() != TicketStatus.AWAITING_CUSTOMER)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ez a munka nem vár visszaigazolásra.");

        boolean approved = Boolean.TRUE.equals(body.approved());
        ticket.setStatus(approved ? TicketStatus.RESOLVED : TicketStatus.COMPLAINT);
        
        return ticketMapper.toDto(ticket);
    }
}
