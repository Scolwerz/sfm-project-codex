package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.*;
import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {
    private final BrandRepository brands;
    private final VehicleModelRepository models;
    private final ServiceTypeRepository services;
    private final EntityViewMapper entityMapper;

    public CatalogService(BrandRepository brands, VehicleModelRepository models, ServiceTypeRepository services, EntityViewMapper entityMapper) {
        this.brands = brands;
        this.models = models;
        this.services = services;
        this.entityMapper = entityMapper;
    }

    public Map<String, Object> catalog() {
        return new CatalogDto(
            getActiveBrands(),
            getActiveModels(),
            getActiveServices()
        );
    }
        

    private List<Map<String, Object>> getActiveBrands() {
        return brands.findByActiveTrueOrderByName().stream()
                .map(entityMapper::brandToDto)
                .toList();
    }

    private List<Map<String, Object>> getActiveModels() {
        return models.findByActiveTrue().stream()
                .map(entityMapper::modelToDto)
                .toList();
    }

    private List<Map<String, Object>> getActiveServices() {
        return services.findByActiveTrueOrderByName().stream()
                .map(entityMapper::serviceToDto)
                .toList();
    }

}
