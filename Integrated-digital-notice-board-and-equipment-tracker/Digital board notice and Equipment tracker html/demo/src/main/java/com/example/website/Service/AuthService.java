package com.example.website.Service;

import com.example.website.model.AccountStatus;
import com.example.website.model.User;
import com.example.website.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class AuthService {

    private static final Set<String> SELF_SERVICE_ROLES = Set.of("STUDENT", "FACULTY");

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository users) {
        this.users = users;
    }

    /** Creates a new account that waits for admin approval. Admins can't be created here. */
    public User register(String username, String password, String role) {
        if (username == null || username.isBlank() || password == null || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a username and a password of at least 8 characters.");
        }
        String cleanRole = role == null ? "" : role.trim().toUpperCase();
        if (!SELF_SERVICE_ROLES.contains(cleanRole)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose Student or Faculty.");
        }
        if (users.existsByUsername(username.trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already taken.");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(encoder.encode(password));
        user.setRole(cleanRole);
        user.setStatus(AccountStatus.PENDING);
        user.setCreatedAt(LocalDateTime.now());
        return users.save(user);
    }

    /**
     * Returns the user if the password is right, the account type matches what was
     * selected on the login page, and the account is approved.
     * If selectedRole is null or blank, the account type check is skipped.
     */
    public User login(String username, String password, String selectedRole) {
        User user = users.findByUsername(username == null ? "" : username.trim())
                .filter(u -> password != null && encoder.matches(password, u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Wrong username or password."));

        // Checked after the password so wrong guesses can't reveal which usernames exist.
        if (selectedRole != null && !selectedRole.isBlank()
                && !selectedRole.trim().equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This is not a " + selectedRole.trim().toLowerCase()
                            + " account. Choose the account type you registered with.");
        }
        if (user.getStatus() == AccountStatus.REJECTED) {
            String why = user.getRejectionReason();
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account request was rejected." + (why == null || why.isBlank() ? "" : " Reason: " + why));
        }
        if (user.getStatus() != AccountStatus.APPROVED) { // PENDING, or no status set
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account is waiting for admin approval.");
        }
        return user;
    }
}