package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.Ticket;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TicketViewMapper {
    private final EntityViewMapper entityMapper;

    public TicketViewMapper(EntityViewMapper entityMapper) {
        this.entityMapper = entityMapper;
    }

    public Map<String, Object> toView(Ticket ticket) {
        Map<String, Object> x = new LinkedHashMap<>();
        
        x.put("id", ticket.id);
        x.put("customer", entityMapper.userToTicketMap(ticket.customer));
        x.put("vehicle", entityMapper.vehicleToTicketMap(ticket.vehicle));
        x.put("service", entityMapper.serviceToMap(ticket.serviceType));
        x.put("mechanic", ticket.mechanic == null ? null : entityMapper.mechanicToTicketMap(ticket.mechanic));

        x.put("startAt", ticket.startAt.toString());
        x.put("endAt", ticket.endAt.toString());
        x.put("description", ticket.description == null ? "" : ticket.description);
        x.put("status", ticket.status.name());
        x.put("createdAt", ticket.createdAt.toString());

        return x;
    }


}
