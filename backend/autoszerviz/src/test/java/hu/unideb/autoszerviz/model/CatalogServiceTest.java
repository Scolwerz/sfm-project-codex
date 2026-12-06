package hu.unideb.autoszerviz.model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CatalogServiceTest {
    BrandRepository brands = mock(BrandRepository.class);
    VehicleModelRepository models = mock(VehicleModelRepository.class);
    ServiceTypeRepository services = mock(ServiceTypeRepository.class);
    CatalogService service = new CatalogService(brands, models, services, new EntityViewMapper());

    @Test
    void catalogMapsActiveBrandsModelsAndServicesIncludingNullOptionalFields() {
        Brand brandWithOrigin = new Brand();
        brandWithOrigin.id = 1L;
        brandWithOrigin.name = "BMW";
        brandWithOrigin.originRegion = "Germany";

        Brand brandWithoutOrigin = new Brand();
        brandWithoutOrigin.id = 2L;
        brandWithoutOrigin.name = "Suzuki";
        brandWithoutOrigin.originRegion = null;

        VehicleModel activeModelWithDetails = new VehicleModel();
        activeModelWithDetails.id = 10L;
        activeModelWithDetails.brand = brandWithOrigin;
        activeModelWithDetails.name = "118d";
        activeModelWithDetails.fuelType = "DIESEL";
        activeModelWithDetails.engineType = "2.0";
        activeModelWithDetails.active = true;

        VehicleModel activeModelWithNulls = new VehicleModel();
        activeModelWithNulls.id = 11L;
        activeModelWithNulls.brand = brandWithoutOrigin;
        activeModelWithNulls.name = "Swift";
        activeModelWithNulls.fuelType = null;
        activeModelWithNulls.engineType = null;
        activeModelWithNulls.active = true;

        VehicleModel inactiveModel = new VehicleModel();
        inactiveModel.id = 12L;
        inactiveModel.brand = brandWithoutOrigin;
        inactiveModel.name = "OldModel";
        inactiveModel.active = false;

        ServiceType serviceWithDescription = new ServiceType();
        serviceWithDescription.id = 100L;
        serviceWithDescription.name = "Olajcsere";
        serviceWithDescription.description = "Teljes olaj es szuro csere";
        serviceWithDescription.durationMinutes = 60;

        ServiceType serviceWithoutDescription = new ServiceType();
        serviceWithoutDescription.id = 101L;
        serviceWithoutDescription.name = "Atvizsgalas";
        serviceWithoutDescription.description = null;
        serviceWithoutDescription.durationMinutes = 30;

        when(brands.findByActiveTrueOrderByName()).thenReturn(List.of(brandWithOrigin, brandWithoutOrigin));
        when(models.findByActiveTrue()).thenReturn(List.of(activeModelWithDetails, activeModelWithNulls));
        when(services.findByActiveTrueOrderByName()).thenReturn(List.of(serviceWithDescription, serviceWithoutDescription));

        Map<String, Object> result = service.catalog();

        List<?> resultBrands = (List<?>) result.get("brands");
        List<?> resultModels = (List<?>) result.get("models");
        List<?> resultServices = (List<?>) result.get("services");

        assertEquals(2, resultBrands.size());
        assertEquals(2, resultModels.size());
        assertEquals(2, resultServices.size());

        Map<?, ?> firstBrand = (Map<?, ?>) resultBrands.get(0);
        Map<?, ?> secondBrand = (Map<?, ?>) resultBrands.get(1);
        assertEquals("Germany", firstBrand.get("origin"));
        assertEquals("", secondBrand.get("origin"));

        Map<?, ?> secondModel = (Map<?, ?>) resultModels.get(1);
        assertEquals("", secondModel.get("fuel"));
        assertEquals("", secondModel.get("engine"));

        Map<?, ?> secondService = (Map<?, ?>) resultServices.get(1);
        assertEquals("", secondService.get("description"));
    }
}