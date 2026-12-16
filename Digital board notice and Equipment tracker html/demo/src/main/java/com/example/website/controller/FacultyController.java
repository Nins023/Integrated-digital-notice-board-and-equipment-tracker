package com.example.website.controller;

import com.example.website.model.faculty;
import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import com.example.website.repository.FacultyRepository;
import com.example.website.repository.FacultyRequestRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private static final Set<String> TYPES =
            Set.of("Upcoming event", "Found item");

    private final FacultyRequestRepository requests;
    private final FacultyRepository faculty;

    public FacultyController(FacultyRequestRepository requests, FacultyRepository faculty) {
        this.requests = requests;
        this.faculty = faculty;
    }

    /** GET /api/faculty/profile */
    @GetMapping("/profile")
    public Map<String, Object> profile(HttpSession session) {
        String username = requireFaculty(session);
        faculty f = faculty.findByUsername(username).orElse(null);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("username", username);
        out.put("fullName", f != null ? f.getFullName() : username);
        out.put("email", f != null ? f.getEmail() : "");
        out.put("department", f != null ? f.getDepartment() : "");
        out.put("position", f != null ? f.getPosition() : "");
        return out;
    }

    /** GET /api/faculty/requests?status=PENDING  (omit status for all of my requests) */
    @GetMapping("/requests")
    public List<FacultyRequest> myRequests(@RequestParam(required = false) Status status,
                                           HttpSession session) {
        String username = requireFaculty(session);
        return status == null
                ? requests.findBySubmittedByOrderBySubmittedAtDesc(username)
                : requests.findBySubmittedByAndStatusOrderBySubmittedAtDesc(username, status);
    }

    /** GET /api/faculty/stats */
    @GetMapping("/stats")
    public Map<String, Long> stats(HttpSession session) {
        String u = requireFaculty(session);
        return Map.of(
                "pending", requests.countBySubmittedByAndStatus(u, Status.PENDING),
                "approved", requests.countBySubmittedByAndStatus(u, Status.APPROVED),
                "rejected", requests.countBySubmittedByAndStatus(u, Status.REJECTED));
    }

    /** POST /api/faculty/requests   body: { requestType, title, eventDate, location, details } */
    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public FacultyRequest create(@RequestBody Map<String, String> body, HttpSession session) {
        String username = requireFaculty(session);

        String type = clean(body.get("requestType"));
        String title = clean(body.get("title"));
        String location = clean(body.get("location"));
        String details = clean(body.get("details"));

        if (!TYPES.contains(type)) bad("Choose Upcoming event or Found item.");
        if (title.length() < 3 || title.length() > 120) bad("Title must be 3 to 120 characters.");
        if (location.length() < 3 || location.length() > 100) bad("Location must be 3 to 100 characters.");
        if (details.length() < 10 || details.length() > 1000) bad("Description must be 10 to 1000 characters.");

        LocalDate date;
        try {
            date = LocalDate.parse(clean(body.get("eventDate")));
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid date.");
        }
        if (type.equals("Upcoming event") && date.isBefore(LocalDate.now())) {
            bad("The event date can't be in the past.");
        }
        if (type.equals("Found item") && date.isAfter(LocalDate.now())) {
            bad("The date found can't be in the future.");
        }

        faculty f = faculty.findByUsername(username).orElse(null);
        FacultyRequest r = new FacultyRequest(
                f != null ? f.getFullName() : username,
                f != null ? f.getEmail() : "",
                f != null ? f.getDepartment() : "",
                type, title, details);
        r.setSubmittedBy(username);
        r.setEventDate(date);
        r.setLocation(location);
        return requests.save(r);
    }

    /** DELETE /api/faculty/requests/{id}   (withdraw a pending request) */
    @DeleteMapping("/requests/{id}")
    public Map<String, Object> withdraw(@PathVariable Long id, HttpSession session) {
        String username = requireFaculty(session);

        FacultyRequest r = requests.findById(id)
                .filter(x -> username.equals(x.getSubmittedBy()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found."));

        if (r.getStatus() != Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only pending requests can be withdrawn. This one was already "
                            + r.getStatus().name().toLowerCase() + ".");
        }
        requests.delete(r);
        return Map.of("success", true);
    }

    private String requireFaculty(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        if (!"FACULTY".equalsIgnoreCase(String.valueOf(role))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Faculty accounts only.");
        }
        return username.toString();
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static void bad(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}