package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private static final int CUSTOMER_RECENT_LIMIT = 5;
    private static final int MECHANIC_RECENT_LIMIT = 7;

    private static final List<TicketStatus> CLOSED_STATUSES = List.of(
            TicketStatus.RESOLVED,
            TicketStatus.CANCELLED
    );
    private static final List<TicketStatus> ACTIVE_STATUSES = List.of(
            TicketStatus.ACCEPTED,
            TicketStatus.IN_PROGRESS,
            TicketStatus.WAITING_FOR_PARTS
    );

    private final AccessService access;
    private final TicketViewMapper ticketMapper;
    private final TicketRepository tickets;
    private final VehicleRepository vehicles;

    public DashboardService(AccessService access, TicketViewMapper ticketMapper, TicketRepository tickets, VehicleRepository vehicles) {
        this.access = access;
        this.ticketMapper = ticketMapper;
        this.tickets = tickets;
        this.vehicles = vehicles;
    }


    public Map<String, Object> dashboard(HttpSession session) {
        User user = access.currentUser(session);
        if (user.role == Role.CUSTOMER)
            return customerDashboard(user);

        access.requireRole(user, Role.MECHANIC, Role.ADMIN);
        return staffDashboard(user);
    }



    private Map<String, Object> customerDashboard(User customer) {
        List<Ticket> myTickets = tickets.findByCustomerIdOrderByStartAtDesc(customer.id);
        return Map.of(
            "vehicles", countCustomerVehicles(customer),
            "active", countActiveTickets(myTickets),
            "closed", countClosedTickets(myTickets),
            "recent", getRecentTickets(myTickets)
        );
    }

    private Map<String, Object> staffDashboard(User mechanic) {
        List<Ticket> visibleTickets = getVisibleTickets(mechanic);

        return Map.of(
            "incoming", countIncomingTickets(visibleTickets),
            "active", countActiveStaffTickets(visibleTickets),
            "waiting", countWaitingForCustomerTickets(visibleTickets),
            "recent", getRecentIncomingTickets(visibleTickets)
        );
    }


    private List<Ticket> getVisibleTickets(User user) {
        List<Ticket> allTickets = tickets.findAllByOrderByCreatedAtDesc();
        if (user.role == Role.ADMIN)
            return allTickets;
        return allTickets.stream()
                .filter(ticket -> ticket.status == TicketStatus.PENDING
                    || (ticket.mechanic != null && user.id.equals(ticket.mechanic.id)))
                .toList();
    }

    private long countCustomerVehicles(User customer) {
        return vehicles.countByOwnerIdAndActiveTrue(customer.id);
    }

    private long countActiveTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> !CLOSED_STATUSES.contains(ticket.status))
                .count();
    }

    private long countClosedTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> ticket.status == TicketStatus.RESOLVED)
                .count();
    }

    private long countIncomingTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> ticket.status == TicketStatus.PENDING)
                .count();
    }

    private long countActiveStaffTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> ACTIVE_STATUSES.contains(ticket.status))
                .count();
    }

    private long countWaitingForCustomerTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> ticket.status == TicketStatus.AWAITING_CUSTOMER)
                .count();
    }

    // Legutóbbi foglalások lekérdezése (cutomer)
    private List<Map<String, Object>> getRecentTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .sorted(Comparator.comparing((Ticket ticket) -> ticket.createdAt)
                .reversed())
                .limit(CUSTOMER_RECENT_LIMIT)
                .map(ticketMapper::toView)
                .toList();
    }

    // Legutóbbi beérkező foglalások lekérdezése (mechanic)
    private List<Map<String, Object>> getRecentIncomingTickets(List<Ticket> ticketList) {
        return ticketList.stream()
                .filter(ticket -> ticket.status == TicketStatus.PENDING)
                .limit(MECHANIC_RECENT_LIMIT)
                .map(ticketMapper::toView)
                .toList();
    }

}
