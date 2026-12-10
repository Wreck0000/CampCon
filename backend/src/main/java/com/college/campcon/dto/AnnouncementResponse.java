package com.college.campcon.dto;

import com.college.campcon.entity.UserRole;

import java.time.Instant;
import java.util.UUID;

public record AnnouncementResponse(
        UUID id,
        String title,
        String content,
        String category,
        boolean pinned,
        UUID authorId,
        String authorName,
        UserRole authorRole,
        Instant createdAt
) {
}
