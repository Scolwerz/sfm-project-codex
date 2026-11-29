
package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.*;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class EntityViewMapper {
    public Map<String, Object> brandToMap(Brand brand) {
        return Map.of(
            "id", brand.id,
            "name", brand.name,
            "origin", brand.originRegion == null ? "" : brand.originRegion
        );
    }

    public Map<String, Object> modelToMap(VehicleModel model) {
        return Map.of(
            "id", model.id,
            "brandId", model.brand.id,
            "name", model.name,
            "fuel", model.fuelType == null ? "" : model.fuelType,
            "engine", model.engineType == null ? "" : model.engineType
        );
    }

    public Map<String, Object> serviceToMap(ServiceType service) {
        return Map.of(
            "id", service.id,
            "name", service.name,
            "description", service.description == null ? "" : service.description,
            "durationMinutes", service.durationMinutes
        );
    }

    public Map<String, Object> vehicleToMap(Vehicle vehicle) {
        return Map.of(
            "id", vehicle.id,
            "brandId", vehicle.brand.id,
            "brand", vehicle.brand.name,
            "origin", vehicle.brand.originRegion == null ? "" : vehicle.brand.originRegion,
            "modelId", vehicle.model.id,
            "model", vehicle.model.name,
            "year", vehicle.year,
            "fuel", vehicle.fuel == null ? "" : vehicle.fuel,
            "engine", vehicle.engine == null ? "" : vehicle.engine,
            "licensePlate", vehicle.licensePlate == null ? "" : vehicle.licensePlate
        );
    }

    // Auth account megjelenítés
    public Map<String, Object> userToAccountMap(User user) {
        return Map.of(
            "id", user.id,
            "name", user.fullName,
            "email", user.email,
            "role", user.role.name()
        );
    }

    // ticketen belüli megjelenítés
    public Map<String, Object> vehicleToTicketMap(Vehicle vehicle) {
        return Map.of(
            "id", vehicle.id,
            "brand", vehicle.brand.name,
            "origin", vehicle.brand.originRegion == null ? "" : vehicle.brand.originRegion,
            "model", vehicle.model.name,
            "year", vehicle.year,
            "fuel", vehicle.fuel == null ? "" : vehicle.fuel,
            "engine", vehicle.engine == null ? "" : vehicle.engine,
            "licensePlate", vehicle.licensePlate == null ? "" : vehicle.licensePlate
        );
    }
    public Map<String, Object> userToTicketMap(User user) {
        return Map.of(
            "id", user.id,
            "name", user.fullName,
            "email", user.email
        );
    }
    public Map<String, Object> mechanicToTicketMap(User mechanic) {
        return Map.of(
            "id", mechanic.id,
            "name", mechanic.fullName
        );
    }

}
