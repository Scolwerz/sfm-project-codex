package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.TicketDto;
import hu.unideb.autoszerviz.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class TicketViewMapper {
  private final EntityViewMapper entityMapper;

  public TicketViewMapper(EntityViewMapper entityMapper) {
    this.entityMapper = entityMapper;
  }

  public TicketDto toDto(Ticket ticket) {
    return new TicketDto(
        ticket.getId(),
        entityMapper.userToTicketDto(ticket.getCustomer()),
        entityMapper.vehicleToDto(ticket.getVehicle()),
        entityMapper.serviceToDto(ticket.getServiceType()),
        ticket.getMechanic() == null ? null : entityMapper.mechanicToTicketDto(ticket.getMechanic()),
        ticket.getStartAt().toString(),
        ticket.getEndAt().toString(),
        ticket.getDescription() == null ? "" : ticket.getDescription(),
        ticket.getStatus().name(),
        ticket.getCreatedAt().toString());
  }
}
