package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.DashboardDto;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketDto;
import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.util.List;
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


    public DashboardDto dashboard(HttpSession session) {
        User user = access.currentUser(session);
        if (user.getRole() == Role.CUSTOMER)
            return customerDashboard(user);

        access.requireRole(user, Role.MECHANIC, Role.ADMIN);
        return staffDashboard(user);
    }



    private DashboardDto customerDashboard(User customer) {
        return new DashboardDto(
            countCustomerVehicles(customer),
            countActiveTickets(customer),
            countClosedTickets(customer),
            null,
            null,
            getRecentTickets(customer)
        );
    }

    private DashboardDto staffDashboard(User mechanic) {
        return new DashboardDto(
            null,
            countActiveStaffTickets(mechanic),
            null,
            countIncomingTickets(mechanic),
            countWaitingForCustomerTickets(mechanic),
            getRecentIncomingTickets(mechanic)
        );
    }


    private List<Ticket> getVisibleTickets(User user) {
        if (user.getRole() == Role.ADMIN)
            return tickets.findAllByOrderByCreatedAtDesc();
        return tickets.findByStatusOrMechanicIdOrderByCreatedAtDesc(TicketStatus.PENDING, user.getRole());
    }

    private long countCustomerVehicles(User customer) {
        return vehicles.countByOwnerIdAndActiveTrue(customer.getId());
    }

    private long countActiveTickets(User customer) {
        return tickets.countByCustomerIdAndStatusNotIn(customer.getId(), CLOSED_STATUSES);
    }

    private long countClosedTickets(User customer) {
        return tickets.countByCustomerIdAndStatus(customer.getId(), TicketStatus.RESOLVED);
    }

    private long countIncomingTickets(User user) {
        //return tickets.countByStatus(TicketStatus.PENDING);
        return tickets.countByStatusAndMechanicIsNull(TicketStatus.PENDING);

    }

    private long countActiveStaffTickets(User user) {
        //return tickets.countByStatusIn(ACTIVE_STATUSES);
        return tickets.countByMechanicIdAndStatusIn(user.getId(), ACTIVE_STATUSES);
    }

    private long countWaitingForCustomerTickets(User user) {
        //return tickets.countByStatus(TicketStatus.AWAITING_CUSTOMER);
        return tickets.countByMechanicIdAndStatus(user.getId(), TicketStatus.AWAITING_CUSTOMER);
    }

    // Legutóbbi foglalások lekérdezése (cutomer)
    private List<TicketDto> getRecentTickets(User customer) {
        return tickets.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                .limit(CUSTOMER_RECENT_LIMIT)
                .map(ticketMapper::toDto)
                .toList();
    }

    // Legutóbbi beérkező foglalások lekérdezése (mechanic)
    private List<TicketDto> getRecentIncomingTickets(User customer) {
        return tickets.findByStatusAndMechanicIsNullOrderByCreatedAtDesc(TicketStatus.PENDING).stream()
                .limit(MECHANIC_RECENT_LIMIT)
                .map(ticketMapper::toDto)
                .toList();
        /*
        List<Ticket> recentTickets;
        
        if (user.role == Role.ADMIN)
            recentTickets = tickets.findTop7ByStatusOrderByCreatedAtDesc(TicketStatus.PENDING);
        else
            recentTickets = tickets.findTop7ByStatusAndMechanicIsNullOrderByCreatedAtDesc(TicketStatus.PENDING);
        return recentTickets.stream()
            .map(ticketMapper::toView)
            .toList();
        */
    }

}
