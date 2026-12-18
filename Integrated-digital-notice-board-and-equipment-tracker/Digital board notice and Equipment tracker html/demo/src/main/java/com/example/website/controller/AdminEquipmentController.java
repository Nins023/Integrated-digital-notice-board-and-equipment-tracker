package com.example.website.controller;

import com.example.website.model.Equipment;
import com.example.website.repository.EquipmentRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/equipment")
public class AdminEquipmentController {

    public record EquipmentForm(String name, String category, String location,
                                Integer totalQuantity, Integer availableQuantity,
                                String notes, Boolean maintenance) {}

    private final EquipmentRepository equipment;

    public AdminEquipmentController(EquipmentRepository equipment) {
        this.equipment = equipment;
    }

    /** GET /api/admin/equipment */
    @GetMapping
    public List<Equipment> list(HttpSession session) {
        requireAdmin(session);
        return equipment.findAllByOrderByNameAsc();
    }

    /** POST /api/admin/equipment */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Equipment create(@RequestBody EquipmentForm form, HttpSession session) {
        requireAdmin(session);
        Equipment e = new Equipment();
        apply(e, form);
        return equipment.save(e);
    }

    /** PUT /api/admin/equipment/{id} */
    @PutMapping("/{id}")
    public Equipment update(@PathVariable Long id, @RequestBody EquipmentForm form, HttpSession session) {
        requireAdmin(session);
        Equipment e = find(id);
        apply(e, form);
        return equipment.save(e);
    }

    /** DELETE /api/admin/equipment/{id} */
    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(@PathVariable Long id, HttpSession session) {
        requireAdmin(session);
        equipment.delete(find(id));
        return Map.of("deleted", true);
    }

    private Equipment find(Long id) {
        return equipment.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found."));
    }

    private void apply(Equipment e, EquipmentForm f) {
        if (f.name() == null || f.name().isBlank()) {
            throw bad("Enter a name for the equipment.");
        }
        if (f.totalQuantity() == null || f.totalQuantity() < 0) {
            throw bad("Total quantity must be 0 or more.");
        }
        int total = f.totalQuantity();
        int available = f.availableQuantity() == null ? total : f.availableQuantity();
        if (available < 0 || available > total) {
            throw bad("Available quantity must be between 0 and the total.");
        }
        e.setName(f.name().trim());
        e.setCategory(blankToNull(f.category()));
        e.setLocation(blankToNull(f.location()));
        e.setTotalQuantity(total);
        e.setAvailableQuantity(available);
        e.setNotes(blankToNull(f.notes()));
        e.setMaintenance(Boolean.TRUE.equals(f.maintenance()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private void requireAdmin(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in.");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(role))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrators only.");
        }
    }
}