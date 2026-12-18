package com.example.website.repository;

import com.example.website.model.AccountStatus;
import com.example.website.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    // Accounts created before approval existed have no status yet
    List<User> findByStatusIsNull();

    // New sign-ups that were saved without a status count as pending
    List<User> findByStatusIsNullAndRoleNot(String role);

    long countByStatusIsNullAndRoleNot(String role);

    // Used by the admin dashboard (student and faculty accounts only)
    List<User> findByStatusAndRoleNotOrderByCreatedAtDesc(AccountStatus status, String role);

    long countByStatusAndRoleNot(AccountStatus status, String role);
}