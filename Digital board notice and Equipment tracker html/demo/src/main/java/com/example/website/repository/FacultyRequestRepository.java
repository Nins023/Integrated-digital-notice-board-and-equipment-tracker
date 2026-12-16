package com.example.website.repository;

import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FacultyRequestRepository extends JpaRepository<FacultyRequest, Long> {
    // admin
    List<FacultyRequest> findByStatusOrderBySubmittedAtDesc(Status status);
    List<FacultyRequest> findAllByOrderBySubmittedAtDesc();
    long countByStatus(Status status);

    // faculty (own posts only)
    List<FacultyRequest> findBySubmittedByOrderBySubmittedAtDesc(String submittedBy);
    List<FacultyRequest> findBySubmittedByAndStatusOrderBySubmittedAtDesc(String submittedBy, Status status);
    long countBySubmittedByAndStatus(String submittedBy, Status status);

    // student board (approved posts only)
    List<FacultyRequest> findByStatusAndRequestTypeAndEventDateGreaterThanEqualOrderByEventDateAsc(
            Status status, String requestType, LocalDate from);
    List<FacultyRequest> findByStatusAndRequestTypeAndEventDateGreaterThanEqualOrderByEventDateDesc(
            Status status, String requestType, LocalDate from);

    // seeder helper
    boolean existsByTitle(String title);
}