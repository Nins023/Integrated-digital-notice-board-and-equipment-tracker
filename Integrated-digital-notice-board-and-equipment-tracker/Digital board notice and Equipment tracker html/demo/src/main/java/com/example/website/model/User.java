
package com.example.website.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = "username")
    }
)
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 20)
    private String role;

    @Enumerated(EnumType.STRING)
private AccountStatus status = AccountStatus.PENDING;
private LocalDateTime createdAt = LocalDateTime.now();
private LocalDateTime reviewedAt;
private String reviewedBy;
private String rejectionReason;
}
