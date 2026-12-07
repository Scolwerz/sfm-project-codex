package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.AccountDto;
import hu.unideb.autoszerviz.dto.ApiDtos.BrandDto;
import hu.unideb.autoszerviz.dto.ApiDtos.CustomerDto;
import hu.unideb.autoszerviz.dto.ApiDtos.MechanicDto;
import hu.unideb.autoszerviz.dto.ApiDtos.ServiceTypeDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleModelDto;
import hu.unideb.autoszerviz.entity.*;
import org.springframework.stereotype.Component;

@Component
public class EntityViewMapper {
    public BrandDto brandToDto(Brand brand) {
        return new BrandDto(
            brand.getId(),
            brand.getName(),
            valueOrEmpty(brand.getOriginRegion()));
    }

    public VehicleModelDto modelToDto(VehicleModel model) {
        return new VehicleModelDto(
            model.getId(),
            model.getBrand().getId(),
            model.getName(),
            valueOrEmpty(model.getFuelType()),
            valueOrEmpty(model.getEngineType()));
    }

    public ServiceTypeDto serviceToDto(ServiceType service) {
        return new ServiceTypeDto(
            service.getId(),
            service.getName(),
            valueOrEmpty(service.getDescription()),
            service.getDurationMinutes());
    }

    public VehicleDto vehicleToDto(Vehicle vehicle) {
        return new VehicleDto(
            vehicle.getId(),
            vehicle.getBrand().getId(),
            vehicle.getBrand().getName(),
            valueOrEmpty(vehicle.getBrand().getOriginRegion()),
            vehicle.getModel().getId(),
            vehicle.getModel().getName(),
            vehicle.getYear(),
            valueOrEmpty(vehicle.getFuel()),
            valueOrEmpty(vehicle.getEngine()),
            valueOrEmpty(vehicle.getLicensePlate()));
    }

    public AccountDto userToAccountDto(User user) {
        return new AccountDto(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name());
    }

    public CustomerDto userToTicketDto(User user) {
        return new CustomerDto(
            user.getId(),
            user.getFullName(),
            user.getEmail());
    }

    public MechanicDto mechanicToTicketDto(User mechanic) {
        return new MechanicDto(
            mechanic.getId(),
            mechanic.getFullName());
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
