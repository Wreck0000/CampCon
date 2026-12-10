package com.college.campcon.dto;

import com.college.campcon.entity.RoomType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

public record RoomResponse(
        UUID id,
        String name,
        String description,
        RoomType type,
        boolean isPublic,
        int memberCount,
        MessageResponse lastMessage,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        UserSummaryResponse otherUser,
        Instant createdAt
) {
}
