package com.example.website.controller;

import com.example.website.model.User;
import com.example.website.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository users) {
        this.users = users;
    }

    /** POST /api/auth/login   body: { "role": "FACULTY", "username": "...", "password": "..." } */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body,
                                                     HttpServletRequest request) {
        String role = body.getOrDefault("role", "").trim();
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "");

        User user = users.findByUsername(username).orElse(null);

        if (user == null
                || !encoder.matches(password, user.getPassword())
                || !user.getRole().equalsIgnoreCase(role)) {
            return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "message", "Invalid username, password or account type."));
        }

        // New session id on every login (prevents session fixation)
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        HttpSession session = request.getSession(true);

        session.setAttribute("username", user.getUsername());
        session.setAttribute("role", user.getRole().toUpperCase());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Login successful.",
                "role", user.getRole().toUpperCase(),
                "redirectUrl", redirectFor(user.getRole())));
    }

    /** GET /api/auth/me   who is signed in right now? */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(HttpSession session) {
        Object username = session.getAttribute("username");
        if (username == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Not signed in."));
        }
        String role = String.valueOf(session.getAttribute("role"));
        return ResponseEntity.ok(Map.of(
                "success", true,
                "username", username,
                "role", role,
                "redirectUrl", redirectFor(role)));
    }

    /** POST /api/auth/logout */
    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();
        return Map.of("success", true);
    }

    private static String redirectFor(String role) {
        return switch (role.toUpperCase()) {
            case "ADMIN" -> "/admin-dashboard.html";
            case "FACULTY" -> "/faculty-dashboard.html";
            default -> "/student-dashboard.html";
        };
    }
}