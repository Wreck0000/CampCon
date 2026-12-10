package com.college.campcon.dto;

import com.college.campcon.entity.MemberRole;
import com.college.campcon.entity.UserRole;

import java.time.Instant;
import java.util.UUID;

public record RoomMemberResponse(
        UUID userId,
        String displayName,
        String email,
        UserRole userRole,
        MemberRole role,
        Instant joinedAt
) {
}
