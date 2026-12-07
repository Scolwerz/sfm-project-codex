package hu.unideb.autoszerviz.controller;

import hu.unideb.autoszerviz.dto.ApiDtos.TicketConfirmationRequest;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketDto;
import hu.unideb.autoszerviz.dto.ApiDtos.TicketStatusRequest;
import hu.unideb.autoszerviz.model.TicketService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @GetMapping("/tickets")
    public List<TicketDto> list(@RequestParam(required = false) String status, HttpSession session) {
        return service.list(status, session);
    }

    @GetMapping("/tickets/{id}")
    public TicketDto detail(@PathVariable Long id, HttpSession session) {
        return service.detail(id, session);
    }

    @PutMapping("/tickets/{id}/status")
    public TicketDto status(
        @PathVariable Long id, @RequestBody TicketStatusRequest body, HttpSession session) {
        return service.status(id, body, session);
    }

    @PutMapping("/tickets/{id}/confirm")
    public TicketDto confirm(
        @PathVariable Long id, @RequestBody TicketConfirmationRequest body, HttpSession session) {
        return service.confirm(id, body, session);
    }
}
