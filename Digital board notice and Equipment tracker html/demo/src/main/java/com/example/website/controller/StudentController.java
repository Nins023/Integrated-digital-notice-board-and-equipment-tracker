package com.example.website.controller;

import com.example.website.model.Equipment;
import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import com.example.website.repository.EquipmentRepository;
import com.example.website.repository.FacultyRequestRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private static final String EVENT = "Upcoming event";
    private static final String FOUND = "Found item";

    /** Found items older than this are hidden so the list doesn't fill up with old posts. */
    private static final int FOUND_WINDOW_DAYS = 60;

    private final EquipmentRepository equipment;
    private final FacultyRequestRepository posts;

    public StudentController(EquipmentRepository equipment, FacultyRequestRepository posts) {
        this.equipment = equipment;
        this.posts = posts;
    }

    // What students are allowed to see (no emails, usernames or review details)
    public record EquipmentView(Long id, String name, String category, String location,
                                int total, int available, String status, String notes) {}

    public record EventView(Long id, String title, String details, LocalDate date,
                            String location, String postedBy) {}

    public record FoundItemView(Long id, String title, String details,
                                LocalDate dateFound, String claimAt) {}

    /** GET /api/student/profile */
    @GetMapping("/profile")
    public Map<String, Object> profile(HttpSession session) {
        return Map.of("username", requireStudent(session));
    }

    /** GET /api/student/equipment */
    @GetMapping("/equipment")
    public List<EquipmentView> equipment(HttpSession session) {
        requireStudent(session);
        return equipment.findAllByOrderByNameAsc().stream()
                .map(e -> new EquipmentView(e.getId(), e.getName(), e.getCategory(), e.getLocation(),
                        e.getTotalQuantity(), e.getAvailableQuantity(), statusOf(e), e.getNotes()))
                .toList();
    }

    /** GET /api/student/events   approved events happening today or later */
    @GetMapping("/events")
    public List<EventView> events(HttpSession session) {
        requireStudent(session);
        return posts.findByStatusAndRequestTypeAndEventDateGreaterThanEqualOrderByEventDateAsc(
                        Status.APPROVED, EVENT, LocalDate.now()).stream()
                .map(r -> new EventView(r.getId(), r.getTitle(), r.getDetails(), r.getEventDate(),
                        r.getLocation(), postedBy(r)))
                .toList();
    }

    /** GET /api/student/found-items   approved found items, newest first */
    @GetMapping("/found-items")
    public List<FoundItemView> foundItems(HttpSession session) {
        requireStudent(session);
        return posts.findByStatusAndRequestTypeAndEventDateGreaterThanEqualOrderByEventDateDesc(
                        Status.APPROVED, FOUND, LocalDate.now().minusDays(FOUND_WINDOW_DAYS)).stream()
                .map(r -> new FoundItemView(r.getId(), r.getTitle(), r.getDetails(),
                        r.getEventDate(), r.getLocation()))
                .toList();
    }

    private static String statusOf(Equipment e) {
        if (e.isMaintenance()) return "Under maintenance";
        return e.getAvailableQuantity() > 0 ? "Available" : "Unavailable";
    }

    private static String postedBy(FacultyRequest r) {
        String dept = r.getDepartment();
        return dept == null || dept.isBlank() ? r.getFacultyName() : r.getFacultyName() + ", " + dept;
    }

    private String requireStudent(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        if (!"STUDENT".equalsIgnoreCase(String.valueOf(role))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student accounts only.");
        }
        return username.toString();
    }
}