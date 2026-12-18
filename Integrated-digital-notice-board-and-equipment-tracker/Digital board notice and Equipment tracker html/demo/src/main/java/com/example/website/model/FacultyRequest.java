package com.example.website.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "faculty_requests")
public class FacultyRequest {

    public enum Status { PENDING, APPROVED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String facultyName;
    private String facultyEmail;
    private String department;
    private String requestType;   // e.g. "Room booking", "Leave", "Equipment"
    private String title;

    @Column(length = 1000)
    private String details;

    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;

    private LocalDateTime submittedAt = LocalDateTime.now();
    private LocalDateTime reviewedAt;
    private String reviewedBy;
    private String rejectionReason;

    // username of the faculty user who submitted it
    private String submittedBy;

    // Event date (for events) or the date the item was found (for found items)
    private LocalDate eventDate;

    // Venue (events) or where the item can be claimed (found items)
    private String location;

    public FacultyRequest() {}

    public FacultyRequest(String facultyName, String facultyEmail, String department,
                          String requestType, String title, String details) {
        this.facultyName = facultyName;
        this.facultyEmail = facultyEmail;
        this.department = department;
        this.requestType = requestType;
        this.title = title;
        this.details = details;
    }

    public Long getId() { return id; }
    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String v) { this.facultyName = v; }
    public String getFacultyEmail() { return facultyEmail; }
    public void setFacultyEmail(String v) { this.facultyEmail = v; }
    public String getDepartment() { return department; }
    public void setDepartment(String v) { this.department = v; }
    public String getRequestType() { return requestType; }
    public void setRequestType(String v) { this.requestType = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getDetails() { return details; }
    public void setDetails(String v) { this.details = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { this.status = v; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime v) { this.submittedAt = v; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime v) { this.reviewedAt = v; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String v) { this.reviewedBy = v; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String v) { this.rejectionReason = v; }
    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String v) { this.submittedBy = v; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate v) { this.eventDate = v; }
    public String getLocation() { return location; }
    public void setLocation(String v) { this.location = v; }
}