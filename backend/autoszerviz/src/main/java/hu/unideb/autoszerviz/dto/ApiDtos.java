package hu.unideb.autoszerviz.dto;

import hu.unideb.autoszerviz.entity.TicketStatus;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record RegisterRequest(
        String name,
        String email,
        String password
    ) {}

    public record LoginRequest(
        String email,
        String password
    ) {}

    public record AccountDto(
        Long id,
        String name,
        String email,
        String role
    
    ) {}

    public record ProfileUpdateRequest(
        String name,
        String password
    ) {}

    public record BrandDto(
        Long id,
        String name,
        String origin
    ) {}

    public record VehicleModelDto(
        Long id,
        Long brandId,
        String name,
        String fuel,
        String engine
    ) {}

    public record ServiceTypeDto(
        Long id,
        String name,
        String description,
        int durationMinutes
    ) {}

    public record CatalogDto(
        List<BrandDto> brands,
        List<VehicleModelDto> models,
        List<ServiceTypeDto> services
    ) {}

    public record VehicleDto(
        Long id,
        Long brandId,
        String brand,
        String origin,
        Long modelId,
        String model,
        int year,
        String fuel,
        String engine,
        String licensePlate
    ) {}

    public record VehicleRequest(
        Long brandId,
        Long modelId,
        Integer year,
        String fuel,
        String engine,
        String licensePlate
    ) {}

    public record VehicleCreatedDto(
        Long id
    ) {}

    public record CustomerDto(
        Long id,
        String name,
        String email
    ) {}

    public record MechanicDto(
        Long id,
        String name
    ) {}

    public record TicketDto(
        Long id,
        CustomerDto customer,
        VehicleDto vehicle,
        ServiceTypeDto service,
        MechanicDto mechanic,
        String startAt,
        String endAt,
        String description,
        String status,
        String createdAt
    ) {}

    public record BookingRequest(
        Long vehicleId,
        Long serviceId,
        LocalDateTime startAt,
        String description
    ) {}

    public record TicketStatusRequest(
        TicketStatus status
    ) {}

    public record TicketConfirmationRequest(
        Boolean approved
    ) {}

    public record DashboardDto(
        Long vehicles,
        Long active,
        Long closed,
        Long incoming,
        Long waiting,
        List<TicketDto> recent
    ) {}

    public record MessageDto(
        String message
    ) {}
}
