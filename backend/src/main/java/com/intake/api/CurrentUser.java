package com.intake.api;

import com.intake.db.User;
import com.intake.db.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

/**
 * Super-simple identity: the browser sends the user id in the X-User-Id header
 * after login. In a real app this would be a JWT or session cookie. For a local
 * demo this is clean and transparent.
 */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User require(HttpServletRequest req) {
        String header = req.getHeader("X-User-Id");
        if (header == null) throw new ResponseStatusException(UNAUTHORIZED, "login required");
        try {
            Long id = Long.parseLong(header);
            return users.findById(id).orElseThrow(
                    () -> new ResponseStatusException(UNAUTHORIZED, "unknown user"));
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(UNAUTHORIZED, "bad X-User-Id");
        }
    }

    public User requireRole(HttpServletRequest req, User.Role role) {
        User u = require(req);
        if (u.getRole() != role) {
            throw new ResponseStatusException(FORBIDDEN, role.name().toLowerCase() + "s only");
        }
        return u;
    }
}
