package hu.unideb.autoszerviz.controller;

import hu.unideb.autoszerviz.dto.ApiDtos.VehicleCreatedDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleDto;
import hu.unideb.autoszerviz.dto.ApiDtos.VehicleRequest;
import hu.unideb.autoszerviz.model.VehicleService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class VehicleController {
    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @GetMapping("/vehicles")
    public List<VehicleDto> myVehicles(HttpSession session) {
        return service.myVehicles(session);
    }

    @PostMapping("/vehicles")
    public VehicleCreatedDto addVehicle(@RequestBody VehicleRequest body, HttpSession session) {
        return service.addVehicle(body, session);
    }

    @DeleteMapping("/vehicles/{id}")
    public void deleteVehicle(@PathVariable Long id, HttpSession session) {
        service.deleteVehicle(id, session);
    }
}
