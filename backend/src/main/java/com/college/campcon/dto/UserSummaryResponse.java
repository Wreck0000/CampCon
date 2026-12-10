package com.college.campcon.dto;

import com.college.campcon.entity.UserRole;

import java.util.UUID;

public record UserSummaryResponse(
        UUID id,
        String email,
        String displayName,
        UserRole role,
        String branch,
        Integer semester
) {
}
