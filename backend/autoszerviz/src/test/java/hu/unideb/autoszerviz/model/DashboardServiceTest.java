package hu.unideb.autoszerviz.model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {
    AccessService access = mock(AccessService.class);
    TicketViewMapper ticketMapper = mock(TicketViewMapper.class);
    TicketRepository tickets = mock(TicketRepository.class);
    VehicleRepository vehicles = mock(VehicleRepository.class);
    DashboardService service = new DashboardService(access, ticketMapper, tickets, vehicles);
    HttpSession session = mock(HttpSession.class);

    private Ticket createTicket(Long id, TicketStatus status) {
        Ticket ticket = new Ticket();
        ticket.id = id;
        ticket.status = status;
        ticket.createdAt = LocalDateTime.of(2026, 11, 1, 10, 0);
        return ticket;
    }

    @Test
    void dashboardReturnsVehicleAndTicketSummaryForCustomer() {
        User customer = new User();
        customer.id = 1L;
        customer.role = Role.CUSTOMER;

        Ticket pending = createTicket(1L, TicketStatus.PENDING);
        Ticket resolved = createTicket(2L, TicketStatus.RESOLVED);
        Ticket cancelled = createTicket(3L, TicketStatus.CANCELLED);

        when(access.currentUser(session)).thenReturn(customer);
        when(vehicles.countByOwnerIdAndActiveTrue(1L)).thenReturn(2L);
        when(tickets.countByCustomerIdAndStatusNotIn(eq(1L), anyList())).thenReturn(1L);
        when(tickets.countByCustomerIdAndStatus(1L, TicketStatus.RESOLVED)).thenReturn(1L);
        when(tickets.findByCustomerIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(pending, resolved, cancelled));
        when(ticketMapper.toView(any())).thenReturn(Map.of("ok", true));

        Map<String, Object> result = service.dashboard(session);

        assertEquals(2L, result.get("vehicles"));
        assertEquals(1L, result.get("active"));
        assertEquals(1L, result.get("closed"));
        assertEquals(3, ((List<?>) result.get("recent")).size());
    }

    @Test
    void dashboardReturnsStaffSummaryForAdminAndMechanic() {
        User mechanic = new User();
        mechanic.id = 5L;
        mechanic.role = Role.MECHANIC;

        Ticket pending = createTicket(1L, TicketStatus.PENDING);

        when(access.currentUser(session)).thenReturn(mechanic);
        when(tickets.countByStatusAndMechanicIsNull(TicketStatus.PENDING)).thenReturn(2L);
        when(tickets.countByMechanicIdAndStatusIn(eq(5L), anyList())).thenReturn(3L);
        when(tickets.countByMechanicIdAndStatus(5L, TicketStatus.AWAITING_CUSTOMER)).thenReturn(1L);
        when(tickets.findByStatusAndMechanicIsNullOrderByCreatedAtDesc(TicketStatus.PENDING))
                .thenReturn(List.of(pending));
        when(ticketMapper.toView(pending)).thenReturn(Map.of("id", 1L));

        Map<String, Object> result = service.dashboard(session);

        verify(access).requireRole(mechanic, Role.MECHANIC, Role.ADMIN);
        assertEquals(2L, result.get("incoming"));
        assertEquals(3L, result.get("active"));
        assertEquals(1L, result.get("waiting"));
        assertEquals(1, ((List<?>) result.get("recent")).size());
    }
}