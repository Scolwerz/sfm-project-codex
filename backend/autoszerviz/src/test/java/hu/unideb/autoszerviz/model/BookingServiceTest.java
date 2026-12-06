package hu.unideb.autoszerviz.model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class BookingServiceTest {
    AccessService access = mock(AccessService.class);
    TicketViewMapper ticketMapper = mock(TicketViewMapper.class);
    UserRepository users = mock(UserRepository.class);
    VehicleRepository vehicles = mock(VehicleRepository.class);
    ServiceTypeRepository services = mock(ServiceTypeRepository.class);
    TicketRepository tickets = mock(TicketRepository.class);
    BookingService service = new BookingService(access, ticketMapper, users, vehicles, services, tickets);
    HttpSession session = mock(HttpSession.class);

    User customer;
    Vehicle vehicle;
    ServiceType serviceType;

    final LocalDate FUTURE_WEEKDAY = LocalDate.of(2030, 1, 7);
    final LocalDate FUTURE_WEEKEND = LocalDate.of(2030, 1, 5);
    final LocalDate PAST_WEEKDAY = LocalDate.of(2020, 1, 6);

    @BeforeEach
    void setupFixtures() {
        customer = new User();
        customer.id = 1L;
        customer.role = Role.CUSTOMER;
        customer.active = true;

        vehicle = new Vehicle();
        vehicle.id = 10L;
        vehicle.owner = customer;
        vehicle.active = true;

        serviceType = new ServiceType();
        serviceType.id = 20L;
        serviceType.name = "Olajcsere";
        serviceType.durationMinutes = 60;

        when(access.currentUser(session)).thenReturn(customer);
    }

    @Test
    void mineReturnsCustomerTicketsSortedByProximityToNow() {
        Ticket farTicket = new Ticket();
        farTicket.id = 1L;
        farTicket.startAt = LocalDateTime.now().plusDays(10);

        Ticket nearTicket = new Ticket();
        nearTicket.id = 2L;
        nearTicket.startAt = LocalDateTime.now().plusHours(2);

        when(tickets.findByCustomerIdOrderByStartAtDesc(1L)).thenReturn(List.of(farTicket, nearTicket));
        when(ticketMapper.toView(nearTicket)).thenReturn(Map.of("id", 2L));
        when(ticketMapper.toView(farTicket)).thenReturn(Map.of("id", 1L));

        var result = service.mine(session);

        verify(access).requireRole(customer, Role.CUSTOMER);
        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).get("id"));
        assertEquals(1L, result.get(1).get("id"));
    }

    @Test
    void availabilityThrowsBadRequestWhenServiceDoesNotExist() {
        when(services.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.availability(99L, FUTURE_WEEKDAY.toString(), session));
    }

    @Test
    void availabilityReturnsEmptyListOnWeekend() {
        when(services.findById(20L)).thenReturn(Optional.of(serviceType));
        assertTrue(service.availability(20L, FUTURE_WEEKEND.toString(), session).isEmpty());
    }

    @Test
    void availabilityReturnsEmptyListWhenNoActiveMechanicsExist() {
        when(services.findById(20L)).thenReturn(Optional.of(serviceType));
        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(0L);
        assertTrue(service.availability(20L, FUTURE_WEEKDAY.toString(), session).isEmpty());
    }

    @Test
    void availabilitySkipsPastSlotsAndReturnsEmptyListForPastWeekday() {
        when(services.findById(20L)).thenReturn(Optional.of(serviceType));
        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(1L);
        when(tickets.findByStatusInAndStartAtBeforeAndEndAtAfter(anyList(), any(), any())).thenReturn(List.of());

        var slots = service.availability(20L, PAST_WEEKDAY.toString(), session);
        assertTrue(slots.isEmpty());
    }

    @Test
    void availabilityFiltersOutOverlappingReservedSlotsAndEnforcesMaxCapacity() {
        when(services.findById(20L)).thenReturn(Optional.of(serviceType));
        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(1L);

        Ticket blockingTicket = new Ticket();
        blockingTicket.status = TicketStatus.ACCEPTED;
        blockingTicket.startAt = FUTURE_WEEKDAY.atTime(9, 0);
        blockingTicket.endAt = FUTURE_WEEKDAY.atTime(10, 0);

        Ticket nonOverlappingAfter = new Ticket();
        nonOverlappingAfter.status = TicketStatus.PENDING;
        nonOverlappingAfter.startAt = FUTURE_WEEKDAY.atTime(15, 0);
        nonOverlappingAfter.endAt = FUTURE_WEEKDAY.atTime(16, 0);

        when(tickets.findByStatusInAndStartAtBeforeAndEndAtAfter(anyList(), any(), any()))
                .thenReturn(List.of(blockingTicket, nonOverlappingAfter));

        var slots = service.availability(20L, FUTURE_WEEKDAY.toString(), session);

        assertTrue(slots.contains("08:00"));
        assertFalse(slots.contains("09:00"));
        assertTrue(slots.contains("10:00"));
        assertFalse(slots.contains("15:00"));
    }

    @Test
    void createThrowsBadRequestWhenVehicleIsNotOwnedOrInactive() {
        when(vehicles.findByIdAndOwnerIdAndActiveTrue(10L, 1L)).thenReturn(Optional.empty());
        Map<String, Object> body = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(9, 0).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(body, session));
    }

    @Test
    void createThrowsBadRequestWhenServiceIsNotFoundInLockedList() {
        ServiceType otherService = new ServiceType();
        otherService.id = 99L;
        when(vehicles.findByIdAndOwnerIdAndActiveTrue(10L, 1L)).thenReturn(Optional.of(vehicle));
        when(services.lockAllForBooking()).thenReturn(List.of(otherService));

        Map<String, Object> body = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(9, 0).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(body, session));
    }

    @Test
    void createRejectsWeekendBeforeOpeningAfterClosingTooSoonAndInvalidSlotMinutes() {
        when(vehicles.findByIdAndOwnerIdAndActiveTrue(10L, 1L)).thenReturn(Optional.of(vehicle));
        when(services.lockAllForBooking()).thenReturn(List.of(serviceType));

        Map<String, Object> weekendBody = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKEND.atTime(10, 0).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(weekendBody, session));

        Map<String, Object> beforeOpenBody = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(7, 30).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(beforeOpenBody, session));

        Map<String, Object> afterCloseBody = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(16, 30).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(afterCloseBody, session));

        Map<String, Object> tooSoonBody = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", PAST_WEEKDAY.atTime(10, 0).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(tooSoonBody, session));

        Map<String, Object> invalidSlotBody = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(10, 15).toString());
        assertThrows(ResponseStatusException.class, () -> service.create(invalidSlotBody, session));
    }

    @Test
    void createThrowsConflictWhenNoActiveMechanicsOrCapacityIsFull() {
        when(vehicles.findByIdAndOwnerIdAndActiveTrue(10L, 1L)).thenReturn(Optional.of(vehicle));
        when(services.lockAllForBooking()).thenReturn(List.of(serviceType));

        Map<String, Object> body = Map.of("vehicleId", 10L, "serviceId", 20L, "startAt", FUTURE_WEEKDAY.atTime(10, 0).toString());

        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(0L);
        assertThrows(ResponseStatusException.class, () -> service.create(body, session));

        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(1L);
        when(tickets.countByStatusInAndStartAtBeforeAndEndAtAfter(anyList(), any(), any())).thenReturn(1L);
        assertThrows(ResponseStatusException.class, () -> service.create(body, session));

        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(5L);
        when(tickets.countByStatusInAndStartAtBeforeAndEndAtAfter(anyList(), any(), any())).thenReturn(3L);
        assertThrows(ResponseStatusException.class, () -> service.create(body, session));
    }

    @Test
    void createSavesNewTicketWhenSlotIsValidAndCapacityIsAvailable() {
        when(vehicles.findByIdAndOwnerIdAndActiveTrue(10L, 1L)).thenReturn(Optional.of(vehicle));
        when(services.lockAllForBooking()).thenReturn(List.of(serviceType));
        when(users.countByActiveTrueAndRole(Role.MECHANIC)).thenReturn(2L);
        when(tickets.countByStatusInAndStartAtBeforeAndEndAtAfter(anyList(), any(), any())).thenReturn(0L);
        when(ticketMapper.toView(any())).thenReturn(Map.of("status", "PENDING"));

        Map<String, Object> body = Map.of(
                "vehicleId", 10L,
                "serviceId", 20L,
                "startAt", FUTURE_WEEKDAY.atTime(10, 0).toString(),
                "description", "Idoszakos szerviz");

        Map<String, Object> result = service.create(body, session);

        assertEquals("PENDING", result.get("status"));
        verify(tickets).save(any(Ticket.class));
    }

    @Test
    void cancelThrowsNotFoundWhenTicketDoesNotExist() {
        when(tickets.lockById(50L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.cancel(50L, session));
    }

    @Test
    void cancelThrowsConflictWhenTicketBelongsToAnotherCustomerOrIsNotPending() {
        User otherCustomer = new User();
        otherCustomer.id = 999L;

        Ticket otherCustomerTicket = new Ticket();
        otherCustomerTicket.customer = otherCustomer;
        otherCustomerTicket.status = TicketStatus.PENDING;
        when(tickets.lockById(51L)).thenReturn(Optional.of(otherCustomerTicket));
        assertThrows(ResponseStatusException.class, () -> service.cancel(51L, session));

        Ticket acceptedTicket = new Ticket();
        acceptedTicket.customer = customer;
        acceptedTicket.status = TicketStatus.ACCEPTED;
        when(tickets.lockById(52L)).thenReturn(Optional.of(acceptedTicket));
        assertThrows(ResponseStatusException.class, () -> service.cancel(52L, session));
    }

    @Test
    void cancelSetsStatusToCancelledForOwnPendingTicket() {
        Ticket pendingTicket = new Ticket();
        pendingTicket.customer = customer;
        pendingTicket.status = TicketStatus.PENDING;
        when(tickets.lockById(53L)).thenReturn(Optional.of(pendingTicket));

        service.cancel(53L, session);

        verify(access).requireRole(customer, Role.CUSTOMER);
        assertEquals(TicketStatus.CANCELLED, pendingTicket.status);
    }
}