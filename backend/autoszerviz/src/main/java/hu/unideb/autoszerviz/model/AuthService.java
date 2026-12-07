package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.dto.ApiDtos.*;
import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import jakarta.servlet.http.HttpSession;
import java.util.Objects;
import org.springframework.http.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder;
    private final AccessService access;
    private final EntityViewMapper entityMapper;

    public AuthService(UserRepository users, BCryptPasswordEncoder encoder, AccessService access, EntityViewMapper entityMapper) {
        this.users = users;
        this.encoder = encoder;
        this.access = access;
        this.entityMapper = entityMapper;
    }


    // Regisztrációs adatok ellenőrzése
    private void validateRegistrationData(String name, String email, String password) {
        validateName(name);
        validateEmail(email);
        validatePassword(password);
    }
    private void validateName(String name) {
        if (name.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adj meg egy nevet.");
    }
    private void validateEmail(String email) {
        if (!email.matches(EMAIL_REGEX))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adj meg egy érvényes e-mailt.");
    }
    private void validatePassword(String password) {
        if (password.length() < MIN_PASSWORD_LENGTH)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adj meg egy legalább 8 karakteres jelszót.");
    }
    private void checkEmailAvailability(String email) {
        if (users.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Az e-mail cím foglalt.");
    }





    public AccountDto register(RegisterRequest body, HttpSession session) {
        String name = Objects.toString(body.name(), "").trim();
        String email = Objects.toString(body.email(), "").trim().toLowerCase();
        String password = Objects.toString(body.password(), "");

        validateRegistrationData(name, email, password);
        checkEmailAvailability(email);

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(password));
        user.setRole(Role.CUSTOMER);
        users.save(user);
        session.setAttribute("uid", user.getId());
        return entityMapper.userToAccountDto(user);
    }

    public AccountDto login(LoginRequest body, HttpSession session) {
        String email = Objects.toString(body.email(), "");
        String password = Objects.toString(body.password(), "");
        User user = users
            .findByEmailIgnoreCase(email)
            .filter(account -> account.isActive())
            .filter(account -> encoder.matches(password, account.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Hibás e-mail cím vagy jelszó."));

        session.setAttribute("uid", user.getId());
        return entityMapper.userToAccountDto(user);
    }

    public AccountDto me(HttpSession session) {
        User user = access.currentUser(session);
        return entityMapper.userToAccountDto(user);
    }
    
    public MessageDto logout(HttpSession session) {
        session.invalidate();
        return new MessageDto("Sikeres kijelentkezés");
    }

    // Profiladatok módosítása
    public AccountDto profile(ProfileUpdateRequest body, HttpSession session) {
        User user = access.currentUser(session);
        String name = Objects.toString(body.name(), user.getFullName()).trim();
        String password = body.password();

        validateName(name);
        user.setFullName(name);

        if (password != null && !password.isBlank()) {
            validatePassword(password);
            user.setPasswordHash(encoder.encode(password));
        }

        users.save(user);
        return entityMapper.userToAccountDto(user);
    }
}
