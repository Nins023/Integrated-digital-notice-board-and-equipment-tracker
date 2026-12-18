package com.example.website.controller;

import com.example.website.model.AccountStatus;
import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import com.example.website.model.User;
import com.example.website.repository.FacultyRequestRepository;
import com.example.website.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final String ADMIN_ROLE = "ADMIN";

    private final FacultyRequestRepository requests;
    private final UserRepository users;

    public AdminController(FacultyRequestRepository requests, UserRepository users) {
        this.requests = requests;
        this.users = users;
    }

    // ---------------------------------------------------------------- Posts

    /** GET /api/admin/requests?status=PENDING  (omit status for all) */
    @GetMapping("/requests")
    public List<FacultyRequest> list(@RequestParam(required = false) Status status, HttpSession session) {
        requireAdmin(session);
        return status == null
                ? requests.findAllByOrderBySubmittedAtDesc()
                : requests.findByStatusOrderBySubmittedAtDesc(status);
    }

    /** GET /api/admin/stats */
    @GetMapping("/stats")
    public Map<String, Long> stats(HttpSession session) {
        requireAdmin(session);
        return Map.of(
                "pending", requests.countByStatus(Status.PENDING),
                "approved", requests.countByStatus(Status.APPROVED),
                "rejected", requests.countByStatus(Status.REJECTED),
                "pendingAccounts", users.countByStatusAndRoleNot(AccountStatus.PENDING, ADMIN_ROLE)
                        + users.countByStatusIsNullAndRoleNot(ADMIN_ROLE));
    }

    /** POST /api/admin/requests/{id}/approve */
    @PostMapping("/requests/{id}/approve")
    public FacultyRequest approve(@PathVariable Long id, HttpSession session) {
        String admin = requireAdmin(session);
        FacultyRequest r = findPending(id);
        r.setStatus(Status.APPROVED);
        stamp(r, admin);
        return requests.save(r);
    }

    /** POST /api/admin/requests/{id}/reject   body: { "reason": "..." } */
    @PostMapping("/requests/{id}/reject")
    public FacultyRequest reject(@PathVariable Long id,
                                 @RequestBody(required = false) Map<String, String> body,
                                 HttpSession session) {
        String admin = requireAdmin(session);
        FacultyRequest r = findPending(id);
        r.setStatus(Status.REJECTED);
        r.setRejectionReason(body == null ? null : body.get("reason"));
        stamp(r, admin);
        return requests.save(r);
    }

    // ------------------------------------------------------------- Accounts

    /** Safe view of an account. Never expose the User entity: it holds the password hash. */
    public record AccountView(Long id, String username, String role, AccountStatus status,
                              LocalDateTime createdAt, LocalDateTime reviewedAt,
                              String reviewedBy, String rejectionReason) {
        static AccountView of(User u) {
            AccountStatus status = u.getStatus() == null ? AccountStatus.PENDING : u.getStatus();
            return new AccountView(u.getId(), u.getUsername(), u.getRole(), status,
                    u.getCreatedAt(), u.getReviewedAt(), u.getReviewedBy(), u.getRejectionReason());
        }
    }

    /** GET /api/admin/accounts?status=PENDING  (student and faculty accounts only) */
    @GetMapping("/accounts")
    public List<AccountView> listAccounts(@RequestParam(defaultValue = "PENDING") AccountStatus status,
                                          HttpSession session) {
        requireAdmin(session);
        List<User> found = new ArrayList<>(users.findByStatusAndRoleNotOrderByCreatedAtDesc(status, ADMIN_ROLE));
        if (status == AccountStatus.PENDING) {
            found.addAll(users.findByStatusIsNullAndRoleNot(ADMIN_ROLE)); // saved without a status
        }
        found.sort(Comparator.comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return found.stream().map(AccountView::of).toList();
    }

    /** POST /api/admin/accounts/{id}/approve */
    @PostMapping("/accounts/{id}/approve")
    public AccountView approveAccount(@PathVariable Long id, HttpSession session) {
        String admin = requireAdmin(session);
        User u = findPendingAccount(id);
        u.setStatus(AccountStatus.APPROVED);
        u.setRejectionReason(null);
        stampAccount(u, admin);
        return AccountView.of(users.save(u));
    }

    /** POST /api/admin/accounts/{id}/reject   body: { "reason": "..." } */
    @PostMapping("/accounts/{id}/reject")
    public AccountView rejectAccount(@PathVariable Long id,
                                     @RequestBody(required = false) Map<String, String> body,
                                     HttpSession session) {
        String admin = requireAdmin(session);
        User u = findPendingAccount(id);
        u.setStatus(AccountStatus.REJECTED);
        u.setRejectionReason(body == null ? null : body.get("reason"));
        stampAccount(u, admin);
        return AccountView.of(users.save(u));
    }

    // -------------------------------------------------------------- Helpers

    /** Returns the admin's username, or throws 401/403. */
    private String requireAdmin(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        if (!ADMIN_ROLE.equalsIgnoreCase(String.valueOf(role))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrators only.");
        }
        return username.toString();
    }

    private FacultyRequest findPending(Long id) {
        FacultyRequest r = requests.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found."));
        if (r.getStatus() != Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request was already " + r.getStatus().name().toLowerCase() + ".");
        }
        return r;
    }

    private User findPendingAccount(Long id) {
        User u = users.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        if (ADMIN_ROLE.equalsIgnoreCase(u.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin accounts can't be reviewed.");
        }
        if (u.getStatus() != null && u.getStatus() != AccountStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account was already " + u.getStatus().name().toLowerCase() + ".");
        }
        return u;
    }

    private void stamp(FacultyRequest r, String admin) {
        r.setReviewedAt(LocalDateTime.now());
        r.setReviewedBy(admin);
    }

    private void stampAccount(User u, String admin) {
        u.setReviewedAt(LocalDateTime.now());
        u.setReviewedBy(admin);
    }
}