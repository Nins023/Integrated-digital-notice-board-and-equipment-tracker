package com.example.website.controller;

import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import com.example.website.repository.FacultyRequestRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final FacultyRequestRepository requests;

    public AdminController(FacultyRequestRepository requests) {
        this.requests = requests;
    }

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
                "rejected", requests.countByStatus(Status.REJECTED));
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

    /** Returns the admin's username, or throws 401/403. */
    private String requireAdmin(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(role))) {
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

    private void stamp(FacultyRequest r, String admin) {
        r.setReviewedAt(LocalDateTime.now());
        r.setReviewedBy(admin);
    }
}