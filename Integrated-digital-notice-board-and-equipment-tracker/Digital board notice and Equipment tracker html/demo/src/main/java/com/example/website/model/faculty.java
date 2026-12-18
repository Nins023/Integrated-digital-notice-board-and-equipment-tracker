package com.example.website.model;

import jakarta.persistence.*;

/** Profile details for a user whose role is FACULTY. Linked to User by username. */
@Entity
@Table(name = "faculty")
public class faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    private String department;
    private String position;

    public faculty() {}

    public faculty(String username, String fullName, String email, String department, String position) {
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.position = position;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String v) { this.username = v; }
    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }
    public String getDepartment() { return department; }
    public void setDepartment(String v) { this.department = v; }
    public String getPosition() { return position; }
    public void setPosition(String v) { this.position = v; }
}