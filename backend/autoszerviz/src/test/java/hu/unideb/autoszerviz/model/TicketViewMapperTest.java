package hu.unideb.autoszerviz.model;

import static org.junit.jupiter.api.Assertions.*;

import hu.unideb.autoszerviz.entity.*;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TicketViewMapperTest {
    TicketViewMapper mapper = new TicketViewMapper(new EntityViewMapper());

    private Ticket buildBaseTicket() {
        User customer = new User();
        customer.id = 1L;
        customer.fullName = "Toth Daniel";
        customer.email = "dani@example.com";

        Brand brand = new Brand();
        brand.id = 2L;
        brand.name = "BMW";

        VehicleModel model = new VehicleModel();
        model.id = 3L;
        model.brand = brand;
        model.name = "118d";

        Vehicle vehicle = new Vehicle();
        vehicle.id = 4L;
        vehicle.brand = brand;
        vehicle.model = model;
        vehicle.year = 2010;

        ServiceType serviceType = new ServiceType();
        serviceType.id = 5L;
        serviceType.name = "Olajcsere";
        serviceType.durationMinutes = 60;

        Ticket ticket = new Ticket();
        ticket.id = 10L;
        ticket.customer = customer;
        ticket.vehicle = vehicle;
        ticket.serviceType = serviceType;
        ticket.startAt = LocalDateTime.of(2026, 12, 1, 9, 0);
        ticket.endAt = LocalDateTime.of(2026, 12, 1, 10, 0);
        ticket.status = TicketStatus.ACCEPTED;
        ticket.createdAt = LocalDateTime.of(2026, 11, 28, 12, 0);
        return ticket;
    }

    @Test
    void toViewMapsAllPopulatedFieldsIncludingAssignedMechanic() {
        Ticket ticket = buildBaseTicket();
        ticket.vehicle.brand.originRegion = "Germany";
        ticket.vehicle.fuel = "DIESEL";
        ticket.vehicle.engine = "2.0";
        ticket.vehicle.licensePlate = "ABC-123";
        ticket.description = "Kopog a futomu";

        User mechanic = new User();
        mechanic.id = 99L;
        mechanic.fullName = "Szerelo Bela";
        ticket.mechanic = mechanic;

        Map<String, Object> view = mapper.toView(ticket);

        assertEquals(10L, view.get("id"));
        assertEquals("Kopog a futomu", view.get("description"));
        assertEquals("ACCEPTED", view.get("status"));

        Map<?, ?> vehicleMap = (Map<?, ?>) view.get("vehicle");
        assertEquals("Germany", vehicleMap.get("origin"));
        assertEquals("DIESEL", vehicleMap.get("fuel"));
        assertEquals("2.0", vehicleMap.get("engine"));
        assertEquals("ABC-123", vehicleMap.get("licensePlate"));

        Map<?, ?> mechanicMap = (Map<?, ?>) view.get("mechanic");
        assertEquals(99L, mechanicMap.get("id"));
        assertEquals("Szerelo Bela", mechanicMap.get("name"));
    }

    @Test
    void toViewReplacesNullOptionalFieldsWithEmptyStringsAndNullMechanic() {
        Ticket ticket = buildBaseTicket();
        ticket.vehicle.brand.originRegion = null;
        ticket.vehicle.fuel = null;
        ticket.vehicle.engine = null;
        ticket.vehicle.licensePlate = null;
        ticket.description = null;
        ticket.mechanic = null;

        Map<String, Object> view = mapper.toView(ticket);

        assertEquals("", view.get("description"));
        assertNull(view.get("mechanic"));

        Map<?, ?> vehicleMap = (Map<?, ?>) view.get("vehicle");
        assertEquals("", vehicleMap.get("origin"));
        assertEquals("", vehicleMap.get("fuel"));
        assertEquals("", vehicleMap.get("engine"));
        assertEquals("", vehicleMap.get("licensePlate"));
    }
}