package com.example.website.model;

import jakarta.persistence.*;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String category;
    private String location;      // where students borrow it
    private int totalQuantity;
    private int availableQuantity;
    private boolean maintenance;  // true = not lendable right now
    private String notes;

    public Equipment() {}

    public Equipment(String name, String category, String location,
                     int totalQuantity, int availableQuantity, String notes) {
        this.name = name;
        this.category = category;
        this.location = location;
        this.totalQuantity = totalQuantity;
        this.availableQuantity = availableQuantity;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public String getLocation() { return location; }
    public void setLocation(String v) { this.location = v; }
    public int getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(int v) { this.totalQuantity = v; }
    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int v) { this.availableQuantity = v; }
    public boolean isMaintenance() { return maintenance; }
    public void setMaintenance(boolean v) { this.maintenance = v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { this.notes = v; }
}