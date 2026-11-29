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
        return Map.of(
            "vehicles", countCustomerVehicles(customer),
            "active", countActiveTickets(customer),
            "closed", countClosedTickets(customer),
            "recent", getRecentTickets(customer)
        );
    }

    private Map<String, Object> staffDashboard(User mechanic) {
        return Map.of(
            "incoming", countIncomingTickets(mechanic),
            "active", countActiveStaffTickets(mechanic),
            "waiting", countWaitingForCustomerTickets(mechanic),
            "recent", getRecentIncomingTickets(mechanic)
        );
    }


    private List<Ticket> getVisibleTickets(User user) {
        if (user.role == Role.ADMIN)
            return tickets.findAllByOrderByCreatedAtDesc();
        return tickets.findByStatusOrMechanicIdOrderByCreatedAtDesc(TicketStatus.PENDING, user.id);
    }

    private long countCustomerVehicles(User customer) {
        return vehicles.countByOwnerIdAndActiveTrue(customer.id);
    }

    private long countActiveTickets(User customer) {
        return tickets.countByCustomerIdAndStatusNotIn(customer.id, CLOSED_STATUSES);
    }

    private long countClosedTickets(User customer) {
        return tickets.countByCustomerIdAndStatus(customer.id, TicketStatus.RESOLVED);
    }

    private long countIncomingTickets(User user) {
        //return tickets.countByStatus(TicketStatus.PENDING);
        return tickets.countByStatusAndMechanicIsNull(TicketStatus.PENDING);

    }

    private long countActiveStaffTickets(User user) {
        //return tickets.countByStatusIn(ACTIVE_STATUSES);
        return tickets.countByMechanicIdAndStatusIn(user.id, ACTIVE_STATUSES);
    }

    private long countWaitingForCustomerTickets(User user) {
        //return tickets.countByStatus(TicketStatus.AWAITING_CUSTOMER);
        return tickets.countByMechanicIdAndStatus(user.id, TicketStatus.AWAITING_CUSTOMER);
    }

    // Legutóbbi foglalások lekérdezése (cutomer)
    private List<Map<String, Object>> getRecentTickets(User customer) {
        return tickets.findByCustomerIdOrderByCreatedAtDesc(customer.id).stream()
                .limit(CUSTOMER_RECENT_LIMIT)
                .map(ticketMapper::toView)
                .toList();
    }

    // Legutóbbi beérkező foglalások lekérdezése (mechanic)
    private List<Map<String, Object>> getRecentIncomingTickets(User customer) {
        return tickets.findByStatusAndMechanicIsNullOrderByCreatedAtDesc(TicketStatus.PENDING).stream()
                .limit(MECHANIC_RECENT_LIMIT)
                .map(ticketMapper::toView)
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
