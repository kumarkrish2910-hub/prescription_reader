package com.intake.api;

import com.intake.db.User;
import com.intake.db.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository users) {
        this.users = users;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        return users.findByUsername(req.username())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(new LoginResponse(
                        u.getId(), u.getUsername(), u.getRole().name())))
                .orElseGet(() -> ResponseEntity.status(401)
                        .body(new ErrorBody("invalid username or password")));
    }

    public record LoginRequest(String username, String password) {}
    public record LoginResponse(Long id, String username, String role) {}
    public record ErrorBody(String error) {}
}
