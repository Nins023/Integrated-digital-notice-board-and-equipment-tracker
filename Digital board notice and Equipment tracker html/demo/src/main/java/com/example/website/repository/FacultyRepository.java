package com.example.website.repository;

import com.example.website.model.faculty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FacultyRepository extends JpaRepository<faculty, Long> {
    Optional<faculty> findByUsername(String username);
}