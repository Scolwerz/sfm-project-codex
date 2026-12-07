package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.VehicleCreatedDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleRequest;
import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VehicleService {
    private final AccessService access;
    private final BrandRepository brands;
    private final VehicleModelRepository models;
    private final VehicleRepository vehicles;
    private final EntityViewMapper entityMapper;

    public VehicleService(AccessService access, BrandRepository brands, VehicleModelRepository models, VehicleRepository vehicles, EntityViewMapper entityMapper) {
        this.access = access;
        this.brands = brands;
        this.models = models;
        this.vehicles = vehicles;
        this.entityMapper = entityMapper;
    }

    public List<VehicleDto> myVehicles(HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        return vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(user.getId()).stream()
            .map(entityMapper::vehicleToDto)
            .toList();
    }

    public VehicleCreatedDto addVehicle(VehicleRequest body, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Long brandId = body.brandId();
        Long modelId = body.modelId();

        Vehicle vehicle = new Vehicle();
        vehicle.setOwner(user);
        vehicle.setBrand(brands
                .findById(brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A kiválasztott márka nem található.")));
        vehicle.setModel(models
                .findById(modelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A kiválasztott modell nem található.")));
        if (!vehicle.getModel().getBrand().getId().equals(vehicle.getBrand().getId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A modell nem ehhez a márkához tartozik.");
        
        vehicle.setYear(body.year());
        vehicle.setFuel(body.fuel());
        vehicle.setEngine(body.engine() == null ? "" : body.engine());
        vehicle.setLicensePlate(body.licensePlate() == null ? "" : body.licensePlate());
        vehicles.save(vehicle);
        return new VehicleCreatedDto(vehicle.getId());
    }

    public void deleteVehicle(Long id, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Vehicle vehicle = vehicles
                .findByIdAndOwnerIdAndActiveTrue(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        vehicle.setActive(false);
        vehicles.save(vehicle);
    }
}
