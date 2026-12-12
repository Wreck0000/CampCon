
package com.college.campcon.dto;

import java.time.Instant;
import java.util.UUID;

public record MessageResponse(
    UUID id,
    UUID roomId,
    UUID senderId,
    String senderName,
    String content,
    Instant createdAt,
    Instant editedAt
) { }
