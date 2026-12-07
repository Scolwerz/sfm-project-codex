package hu.unideb.autoszerviz.controller;

import hu.unideb.autoszerviz.dto.ApiDtos.AccountDto;
import hu.unideb.autoszerviz.dto.ApiDtos.MessageDto;
import hu.unideb.autoszerviz.dto.ApiDtos.RegisterRequest;
import hu.unideb.autoszerviz.dto.ApiDtos.LoginRequest;
import hu.unideb.autoszerviz.dto.ApiDtos.ProfileUpdateRequest;
import hu.unideb.autoszerviz.model.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/auth/register")
    public AccountDto register(@RequestBody RegisterRequest body, HttpSession session) {
        return service.register(body, session);
    }

    @PostMapping("/auth/login")
    public AccountDto login(@RequestBody LoginRequest body, HttpSession session) {
        return service.login(body, session);
    }

    @PostMapping("/auth/logout")
    public MessageDto logout(HttpSession session) {
        return service.logout(session);
    }

    @GetMapping("/auth/me")
    public AccountDto me(HttpSession session) {
        return service.me(session);
    }

    @PutMapping("/profile")
    public AccountDto profile(@RequestBody ProfileUpdateRequest body, HttpSession session) {
        return service.profile(body, session);
    }
}
