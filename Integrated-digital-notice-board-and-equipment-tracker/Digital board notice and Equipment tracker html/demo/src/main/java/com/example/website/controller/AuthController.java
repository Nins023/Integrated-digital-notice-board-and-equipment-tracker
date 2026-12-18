package com.example.website.controller;

import com.example.website.Service.AuthService;
import com.example.website.model.User;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Replace your existing login controller with this one (two controllers can't share /api/auth/login). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record RegisterRequest(String username, String password, String role) {}
    // "role" is the account type picked on the login page; the aliases cover other common names
    public record LoginRequest(String username, String password,
                               @JsonAlias({"accountType", "userType", "type", "account_type", "user_type"})
                               String role) {}

    // Where each role lands after signing in. Change these to match your page file names.
    private static final Map<String, String> DASHBOARDS = Map.of(
            "ADMIN", "/admin-dashboard.html",
            "FACULTY", "/faculty-dashboard.html",
            "STUDENT", "/student-dashboard.html");

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /** POST /api/auth/register   body: { username, password, role: "STUDENT" | "FACULTY" } */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@RequestBody RegisterRequest body) {
        User user = auth.register(body.username(), body.password(), body.role());
        return Map.of(
                "username", user.getUsername(),
                "role", user.getRole(),
                "status", user.getStatus().name());
    }

    /** POST /api/auth/login   body: { username, password } */
    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        User user = auth.login(body.username(), body.password(), body.role());
        HttpSession session = request.getSession(true);
        request.changeSessionId(); // prevents session fixation
        session.setAttribute("username", user.getUsername());
        session.setAttribute("role", user.getRole());
        String dashboard = DASHBOARDS.getOrDefault(user.getRole().toUpperCase(), "/");
        // The same URL under several names, so it matches whichever one login.js reads.
        return Map.of(
                "username", user.getUsername(),
                "role", user.getRole(),
                "redirect", dashboard,
                "redirectUrl", dashboard,
                "dashboard", dashboard,
                "dashboardUrl", dashboard,
                "destination", dashboard,
                "url", dashboard);
    }

    /** POST /api/auth/logout */
    @PostMapping("/logout")
    public Map<String, Boolean> logout(HttpSession session) {
        session.invalidate();
        return Map.of("loggedOut", true);
    }

    /** GET /api/auth/me */
    @GetMapping("/me")
    public Map<String, String> me(HttpSession session) {
        Object username = session.getAttribute("username");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        return Map.of("username", username.toString(), "role", String.valueOf(session.getAttribute("role")));
    }
}