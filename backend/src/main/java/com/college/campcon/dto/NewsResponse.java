package com.college.campcon.dto;

import java.time.Instant;
import java.util.UUID;

public record NewsResponse(
        UUID id,
        String title,
        String summary,
        String content,
        String tag,
        UUID authorId,
        String authorName,
        Instant createdAt
) {
}
