package hu.unideb.autoszerviz.model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TicketServiceTest {
    AccessService access = mock(AccessService.class);
    TicketViewMapper ticketMapper = mock(TicketViewMapper.class);
    UserRepository users = mock(UserRepository.class);
    ServiceTypeRepository services = mock(ServiceTypeRepository.class);
    TicketRepository tickets = mock(TicketRepository.class);
    TicketService service = new TicketService(access, ticketMapper, users, services, tickets);
    HttpSession session = mock(HttpSession.class);

    User customer;
    User otherCustomer;
    User mechanic;
    User otherMechanic;
    User admin;

    @BeforeEach
    void setupUsers() {
        customer = new User();
        customer.id = 1L;
        customer.role = Role.CUSTOMER;

        otherCustomer = new User();
        otherCustomer.id = 2L;
        otherCustomer.role = Role.CUSTOMER;

        mechanic = new User();
        mechanic.id = 10L;
        mechanic.role = Role.MECHANIC;

        otherMechanic = new User();
        otherMechanic.id = 11L;
        otherMechanic.role = Role.MECHANIC;

        admin = new User();
        admin.id = 99L;
        admin.role = Role.ADMIN;

        when(ticketMapper.toView(any())).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            return Map.of("id", t.id == null ? 0L : t.id, "status", t.status.name());
        });
    }

    private Ticket createTicket(Long id, TicketStatus status, User owner, User assignedMechanic) {
        Ticket ticket = new Ticket();
        ticket.id = id;
        ticket.status = status;
        ticket.customer = owner;
        ticket.mechanic = assignedMechanic;
        ticket.startAt = LocalDateTime.of(2030, 1, 7, 9, 0);
        ticket.endAt = LocalDateTime.of(2030, 1, 7, 10, 0);
        return ticket;
    }

    @Test
    void listReturnsAllTicketsForAdminWhenStatusIsNull() {
        when(access.currentUser(session)).thenReturn(admin);
        Ticket t1 = createTicket(1L, TicketStatus.PENDING, customer, null);
        Ticket t2 = createTicket(2L, TicketStatus.ACCEPTED, customer, otherMechanic);
        when(tickets.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(t1, t2));

        var result = service.list(null, session);

        verify(access).requireRole(admin, Role.MECHANIC, Role.ADMIN);
        assertEquals(2, result.size());
    }

    @Test
    void listFiltersByStatusAndAssignedMechanicForMechanicRole() {
        when(access.currentUser(session)).thenReturn(mechanic);
        Ticket pending = createTicket(1L, TicketStatus.PENDING, customer, null);
        Ticket ownAccepted = createTicket(2L, TicketStatus.ACCEPTED, customer, mechanic);

        when(tickets.findByStatusOrMechanicIdOrderByCreatedAtDesc(TicketStatus.PENDING, 10L))
                .thenReturn(List.of(pending, ownAccepted));
        when(tickets.findByStatusOrderByCreatedAtDesc(TicketStatus.PENDING))
                .thenReturn(List.of(pending));
        when(tickets.findByStatusAndMechanicIdOrderByCreatedAtDesc(TicketStatus.ACCEPTED, 10L))
                .thenReturn(List.of(ownAccepted));

        assertEquals(2, service.list(null, session).size());
        assertEquals(1, service.list("PENDING", session).size());
        assertEquals(1, service.list("ACCEPTED", session).size());
    }

    @Test
    void detailThrowsNotFoundWhenTicketDoesNotExist() {
        when(access.currentUser(session)).thenReturn(admin);
        when(tickets.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.detail(404L, session));
    }

    @Test
    void detailEnforcesPermissionsForCustomerMechanicAndAdmin() {
        Ticket ownTicket = createTicket(1L, TicketStatus.ACCEPTED, customer, mechanic);
        Ticket pendingTicket = createTicket(2L, TicketStatus.PENDING, customer, null);
        Ticket unassignedTicket = createTicket(3L, TicketStatus.RESOLVED, customer, null);
        Ticket otherMechanicTicket = createTicket(4L, TicketStatus.IN_PROGRESS, customer, otherMechanic);

        when(tickets.findById(1L)).thenReturn(Optional.of(ownTicket));
        when(tickets.findById(2L)).thenReturn(Optional.of(pendingTicket));
        when(tickets.findById(3L)).thenReturn(Optional.of(unassignedTicket));
        when(tickets.findById(4L)).thenReturn(Optional.of(otherMechanicTicket));

        // Admin mindenhez hozzáfér
        when(access.currentUser(session)).thenReturn(admin);
        assertEquals(4L, service.detail(4L, session).get("id"));

        // Ügyfél: saját OK, másé FORBIDDEN
        when(access.currentUser(session)).thenReturn(customer);
        assertEquals(1L, service.detail(1L, session).get("id"));
        when(access.currentUser(session)).thenReturn(otherCustomer);
        assertThrows(ResponseStatusException.class, () -> service.detail(1L, session));

        // Szerelő: PENDING OK, unassigned OK, saját OK, más szerelőé FORBIDDEN
        when(access.currentUser(session)).thenReturn(mechanic);
        assertEquals(2L, service.detail(2L, session).get("id"));
        assertEquals(3L, service.detail(3L, session).get("id"));
        assertEquals(1L, service.detail(1L, session).get("id"));
        assertThrows(ResponseStatusException.class, () -> service.detail(4L, session));
    }

    @Test
    void statusThrowsNotFoundWhenTicketDoesNotExist() {
        when(access.currentUser(session)).thenReturn(mechanic);
        when(tickets.lockById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.status(99L, Map.of("status", "ACCEPTED"), session));
    }

    @Test
    void statusAcceptsPendingTicketWhenNoScheduleConflictExists() {
        when(access.currentUser(session)).thenReturn(mechanic);
        Ticket pending = createTicket(1L, TicketStatus.PENDING, customer, null);
        when(tickets.lockById(1L)).thenReturn(Optional.of(pending));
        when(tickets.mechanicOverlap(eq(10L), any(), eq(pending.startAt), eq(pending.endAt))).thenReturn(false);

        var result = service.status(1L, Map.of("status", "ACCEPTED"), session);

        assertEquals("ACCEPTED", result.get("status"));
        assertSame(mechanic, pending.mechanic);
    }

    @Test
    void statusRejectsAcceptingAlreadyAcceptedOrOverlappingTicket() {
        when(access.currentUser(session)).thenReturn(mechanic);

        Ticket alreadyAccepted = createTicket(1L, TicketStatus.ACCEPTED, customer, otherMechanic);
        when(tickets.lockById(1L)).thenReturn(Optional.of(alreadyAccepted));
        when(tickets.mechanicOverlap(eq(10L), any(), any(), any())).thenReturn(false);
        assertThrows(ResponseStatusException.class, () -> service.status(1L, Map.of("status", "ACCEPTED"), session));

        Ticket conflicting = createTicket(2L, TicketStatus.PENDING, customer, null);
        when(tickets.lockById(2L)).thenReturn(Optional.of(conflicting));
        when(tickets.mechanicOverlap(eq(10L), any(), any(), any())).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> service.status(2L, Map.of("status", "ACCEPTED"), session));
    }

    @Test
    void statusRejectsUpdateWhenTicketIsUnassignedOrAssignedToAnotherMechanic() {
        when(access.currentUser(session)).thenReturn(mechanic);

        Ticket unassigned = createTicket(1L, TicketStatus.ACCEPTED, customer, null);
        when(tickets.lockById(1L)).thenReturn(Optional.of(unassigned));
        assertThrows(ResponseStatusException.class, () -> service.status(1L, Map.of("status", "IN_PROGRESS"), session));

        Ticket assignedToOther = createTicket(2L, TicketStatus.ACCEPTED, customer, otherMechanic);
        when(tickets.lockById(2L)).thenReturn(Optional.of(assignedToOther));
        assertThrows(ResponseStatusException.class, () -> service.status(2L, Map.of("status", "IN_PROGRESS"), session));
    }

    @Test
    void statusHandlesAllValidTransitionsAndSideEffects() {
        when(access.currentUser(session)).thenReturn(mechanic);

        // ACCEPTED -> PENDING (törli a hozzárendelt szerelőt)
        Ticket t1 = createTicket(1L, TicketStatus.ACCEPTED, customer, mechanic);
        when(tickets.lockById(1L)).thenReturn(Optional.of(t1));
        service.status(1L, Map.of("status", "PENDING"), session);
        assertEquals(TicketStatus.PENDING, t1.status);
        assertNull(t1.mechanic);

        // ACCEPTED -> IN_PROGRESS -> WAITING_FOR_PARTS -> IN_PROGRESS -> AWAITING_CUSTOMER (beállítja closedAt-et)
        Ticket t2 = createTicket(2L, TicketStatus.ACCEPTED, customer, mechanic);
        when(tickets.lockById(2L)).thenReturn(Optional.of(t2));
        service.status(2L, Map.of("status", "IN_PROGRESS"), session);
        assertEquals(TicketStatus.IN_PROGRESS, t2.status);

        service.status(2L, Map.of("status", "WAITING_FOR_PARTS"), session);
        assertEquals(TicketStatus.WAITING_FOR_PARTS, t2.status);

        service.status(2L, Map.of("status", "IN_PROGRESS"), session);
        assertEquals(TicketStatus.IN_PROGRESS, t2.status);

        service.status(2L, Map.of("status", "AWAITING_CUSTOMER"), session);
        assertEquals(TicketStatus.AWAITING_CUSTOMER, t2.status);
        assertNotNull(t2.closedAt);

        // COMPLAINT -> IN PROGRESS
        Ticket t3 = createTicket(3L, TicketStatus.COMPLAINT, customer, mechanic);
        when(tickets.lockById(3L)).thenReturn(Optional.of(t3));
        service.status(3L, Map.of("status", "IN_PROGRESS"), session);
        assertEquals(TicketStatus.IN_PROGRESS, t3.status);
    }

    @Test
    void statusRejectsInvalidTransitionsForEveryStatusCase() {
        when(access.currentUser(session)).thenReturn(mechanic);

        Ticket accepted = createTicket(1L, TicketStatus.ACCEPTED, customer, mechanic);
        Ticket inProgress = createTicket(2L, TicketStatus.IN_PROGRESS, customer, mechanic);
        Ticket waitingForParts = createTicket(3L, TicketStatus.WAITING_FOR_PARTS, customer, mechanic);
        Ticket complaint = createTicket(4L, TicketStatus.COMPLAINT, customer, mechanic);
        Ticket resolved = createTicket(5L, TicketStatus.RESOLVED, customer, mechanic);

        when(tickets.lockById(1L)).thenReturn(Optional.of(accepted));
        when(tickets.lockById(2L)).thenReturn(Optional.of(inProgress));
        when(tickets.lockById(3L)).thenReturn(Optional.of(waitingForParts));
        when(tickets.lockById(4L)).thenReturn(Optional.of(complaint));
        when(tickets.lockById(5L)).thenReturn(Optional.of(resolved));

        assertThrows(ResponseStatusException.class, () -> service.status(1L, Map.of("status", "RESOLVED"), session));
        assertThrows(ResponseStatusException.class, () -> service.status(2L, Map.of("status", "PENDING"), session));
        assertThrows(ResponseStatusException.class, () -> service.status(3L, Map.of("status", "RESOLVED"), session));
        assertThrows(ResponseStatusException.class, () -> service.status(4L, Map.of("status", "RESOLVED"), session));
        assertThrows(ResponseStatusException.class, () -> service.status(5L, Map.of("status", "IN_PROGRESS"), session));
    }

    @Test
    void confirmThrowsNotFoundForbiddenOrConflictWhenPreconditionsFail() {
        when(access.currentUser(session)).thenReturn(customer);

        when(tickets.lockById(1L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.confirm(1L, Map.of("approved", true), session));

        Ticket otherOwned = createTicket(2L, TicketStatus.AWAITING_CUSTOMER, otherCustomer, mechanic);
        when(tickets.lockById(2L)).thenReturn(Optional.of(otherOwned));
        assertThrows(ResponseStatusException.class, () -> service.confirm(2L, Map.of("approved", true), session));

        Ticket wrongStatus = createTicket(3L, TicketStatus.IN_PROGRESS, customer, mechanic);
        when(tickets.lockById(3L)).thenReturn(Optional.of(wrongStatus));
        assertThrows(ResponseStatusException.class, () -> service.confirm(3L, Map.of("approved", true), session));
    }

    @Test
    void confirmResolvesOrMarksComplaintBasedOnCustomerApproval() {
        when(access.currentUser(session)).thenReturn(customer);

        Ticket approvedTicket = createTicket(1L, TicketStatus.AWAITING_CUSTOMER, customer, mechanic);
        when(tickets.lockById(1L)).thenReturn(Optional.of(approvedTicket));
        var resolvedResult = service.confirm(1L, Map.of("approved", true), session);
        assertEquals("RESOLVED", resolvedResult.get("status"));

        Ticket rejectedTicket = createTicket(2L, TicketStatus.AWAITING_CUSTOMER, customer, mechanic);
        when(tickets.lockById(2L)).thenReturn(Optional.of(rejectedTicket));
        var complaintResult = service.confirm(2L, Map.of("approved", false), session);
        assertEquals("COMPLAINT", complaintResult.get("status"));
    }
}