package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.time.*;
import java.util.*;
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

    public List<Map<String, Object>> myVehicles(HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        return vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(user.id).stream()
            .map(entityMapper::vehicleToMap)
            .toList();
    }

    public Map<String, Object> addVehicle(Map<String, Object> body, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Long brandId = Long.valueOf(body.get("brandId").toString());
        Long modelId = Long.valueOf(body.get("modelId").toString());

        Vehicle vehicle = new Vehicle();
        vehicle.owner = user;
        vehicle.brand = brands
                .findById(brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A kiválasztott márka nem található."));
        vehicle.model = models
                .findById(modelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "A kiválasztott modell nem található."));
        if (!vehicle.model.brand.id.equals(vehicle.brand.id))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A modell nem ehhez a márkához tartozik.");
        vehicle.year = Integer.parseInt(body.get("year").toString());
        vehicle.fuel = (String) body.get("fuel");
        vehicle.engine = (String) body.getOrDefault("engine", "");
        vehicle.licensePlate = (String) body.getOrDefault("licensePlate", "");
        vehicles.save(vehicle);
        return Map.of("id", vehicle.id);
    }

    public void deleteVehicle(Long id, HttpSession session) {
        User user = access.currentUser(session);
        access.requireRole(user, Role.CUSTOMER);

        Vehicle vehicle = vehicles
                .findByIdAndOwnerIdAndActiveTrue(id, user.id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        vehicle.active = false;
        vehicles.save(vehicle);
    }
}
