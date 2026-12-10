package com.college.campcon.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) default 'STUDENT'")
    @Builder.Default
    private UserRole role = UserRole.STUDENT;

    @Column(length = 40)
    private String branch;

    private Integer semester;

    @Column(length = 20)
    private String division;

    @Column(name = "roll_no", length = 30)
    private String rollNo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (this.role == null) {
            this.role = UserRole.STUDENT;
        }
        this.createdAt = Instant.now();
    }
}
