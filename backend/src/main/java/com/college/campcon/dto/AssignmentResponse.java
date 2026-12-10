package com.college.campcon.dto;

import java.time.Instant;
import java.util.UUID;

public record AssignmentResponse(
        UUID id,
        String title,
        String description,
        String subject,
        Instant dueDate,
        Integer maxMarks,
        String attachmentUrl,
        UUID createdById,
        String createdByName,
        Instant createdAt
) {
}
