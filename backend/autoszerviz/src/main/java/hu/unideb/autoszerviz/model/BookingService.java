package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.BookingRequest;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketDto;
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
public class BookingService {
    private static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(17, 0);

    private static final int SLOT_INTERVAL_MINUTES = 30;
    private static final int MIN_BOOKING_ADVANCE_HOURS = 1;
    private static final int LAST_WORKDAY = 5;
    private static final int MAX_SERVICE_CAPACITY = 3;

    private static final List<TicketStatus> RESERVED_BOOKING_STATUSES = List.of(
                                    TicketStatus.PENDING,
                                    TicketStatus.ACCEPTED,
                                    TicketStatus.IN_PROGRESS,
                                    TicketStatus.WAITING_FOR_PARTS,
                                    TicketStatus.AWAITING_CUSTOMER);

    private final AccessService access;
    private final TicketViewMapper ticketMapper;
    private final UserRepository users;
    private final VehicleRepository vehicles;
    private final ServiceTypeRepository services;
    private final TicketRepository tickets;

    public BookingService(AccessService access, TicketViewMapper ticketMapper, UserRepository users, VehicleRepository vehicles, ServiceTypeRepository services, TicketRepository tickets) {
        this.access = access;
        this.ticketMapper = ticketMapper;
        this.users = users;
        this.vehicles = vehicles;
        this.services = services;
        this.tickets = tickets;
    }


    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek().getValue() > LAST_WORKDAY;
    }
    private boolean isOutsideWorkingHours(LocalDateTime start, ServiceType svc) {
        LocalTime end = start.toLocalTime().plusMinutes(svc.getDurationMinutes());
        return start.toLocalTime().isBefore(OPENING_TIME) || end.isAfter(CLOSING_TIME);
    }
    private boolean isTooSoon(LocalDateTime start) {
        return start.isBefore(LocalDateTime.now().plusHours(MIN_BOOKING_ADVANCE_HOURS));
    }
    private boolean isInvalidSlot(LocalDateTime start) {
        return start.getMinute() % SLOT_INTERVAL_MINUTES != 0;
    }
    private void validateBookingTime(LocalDateTime start, ServiceType svc) {
        boolean invalidDate = isWeekend(start.toLocalDate());
        boolean invalidTime = isOutsideWorkingHours(start, svc);
        boolean invalidAdvance = isTooSoon(start);
        boolean invalidSlot =  isInvalidSlot(start);
        if (invalidDate || invalidTime || invalidAdvance || invalidSlot)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Válassz legalább 1 órával korábbi, hétköznapi, nyitvatartási időn belüli időpontot.");
    }

    private boolean overlaps(Ticket ticket, LocalDateTime start, LocalDateTime end) {
        return ticket.getStartAt().isBefore(end) && ticket.getEndAt().isAfter(start);
    }
    private long countOverlappingBookings(LocalDateTime start, LocalDateTime end) {
        return tickets.countByStatusInAndStartAtBeforeAndEndAtAfter(RESERVED_BOOKING_STATUSES, end, start);
    }

    private long countActiveMechanics() {
        return users.countByActiveTrueAndRole(Role.MECHANIC);
    }





    // Saját foglalások
    public List<TicketDto> mine(HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);
        LocalDateTime now = LocalDateTime.now();
        return tickets.findByCustomerIdOrderByStartAtDesc(user.getId()).stream()
                .sorted(Comparator.comparingLong(ticket -> Math.abs(Duration.between(now, ticket.getStartAt()).toMinutes())))
                .map(ticketMapper::toDto)
                .toList();
    }

    // Szabad időpontok
    public List<String> availability(Long serviceId, String date, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);
        ServiceType svc = services.findById(serviceId).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A szolgáltatás nem található."));

        LocalDate selectedDate = LocalDate.parse(date);
        if (isWeekend(selectedDate))
            return List.of();

        long capacity = countActiveMechanics();
        if (capacity == 0)
            return List.of();

        LocalDateTime workdayStart = selectedDate.atTime(OPENING_TIME);
        LocalDateTime workdayEnd = selectedDate.atTime(CLOSING_TIME);
        List<Ticket> existingTickets = tickets.findByStatusInAndStartAtBeforeAndEndAtAfter(RESERVED_BOOKING_STATUSES, workdayEnd, workdayStart);
        
        List<String> availableSlots = new ArrayList<>();
        for (LocalTime startTime = OPENING_TIME; !startTime.plusMinutes(svc.getDurationMinutes()).isAfter(CLOSING_TIME); startTime = startTime.plusMinutes(SLOT_INTERVAL_MINUTES)) {
            LocalDateTime start = selectedDate.atTime(startTime);
            LocalDateTime end = start.plusMinutes(svc.getDurationMinutes());
            if (isTooSoon(start))
                continue;

            long reserved = existingTickets.stream()
                    .filter(ticket -> overlaps(ticket, start, end))
                    .count();
            if (capacity > reserved && MAX_SERVICE_CAPACITY > reserved)
                availableSlots.add(startTime.toString());
        }

        return availableSlots;
    }

    // Új foglalás
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketDto create(BookingRequest body, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Long vehicleId = body.vehicleId();
        Vehicle vehicle = vehicles
            .findByIdAndOwnerIdAndActiveTrue(vehicleId, user.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Válassz saját járművet."));

        Long serviceId = body.serviceId();
        ServiceType svc = services.lockAllForBooking().stream()
                .filter(s -> s.getId().equals(serviceId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A szolgáltatás nem található."));

        LocalDateTime start = body.startAt();
        LocalDateTime end = start.plusMinutes(svc.getDurationMinutes());
        validateBookingTime(start, svc);
        
        long capacity = countActiveMechanics();
        long reserved = countOverlappingBookings(start, end);
        if (capacity == 0 || reserved >= capacity || reserved >= MAX_SERVICE_CAPACITY)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Erre az időpontra nincs szabad szervizkapacitás.");
    
        Ticket ticket = new Ticket();
        ticket.setCustomer(user);
        ticket.setVehicle(vehicle);
        ticket.setServiceType(svc);
        ticket.setStartAt(start);
        ticket.setEndAt(end);
        ticket.setDescription(body.description() == null ? "" : body.description());
        tickets.save(ticket);
        return ticketMapper.toDto(ticket);
    }

    // Foglalás lemondás
    @Transactional
    public void cancel(Long id, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Ticket ticket = tickets.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!user.getId().equals(ticket.getCustomer().getId()) || ticket.getStatus() != TicketStatus.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Csak függőben lévő foglalás mondható le.");
        ticket.setStatus(TicketStatus.CANCELLED);
    }
}
