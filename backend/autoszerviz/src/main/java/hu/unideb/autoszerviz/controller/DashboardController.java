package hu.unideb.autoszerviz.controller;

import hu.unideb.autoszerviz.dto.ApiDtos.DashboardDto;
import hu.unideb.autoszerviz.model.DashboardService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public DashboardDto dashboard(HttpSession session) {
        return service.dashboard(session);
    }
}
