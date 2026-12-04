package com.college.campcon.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;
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
    @Column(nullable=false,unique=true)
    private String email;
    @Column(name="password_hash",nullable=false)
    private String passwordHash;
    @Column(name="display_name",nullable = false)
    private String displayName;
    @Column(name="created_at",nullable = false,updatable = false)
    private Instant createdAt;
    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
    }

}
