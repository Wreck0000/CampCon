package com.college.campcon.dto;

import com.college.campcon.entity.UserRole;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String displayName,
        UserRole role,
        String branch,
        Integer semester,
        String division,
        String rollNo,
        Instant createdAt
) {
}
