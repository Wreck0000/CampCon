package com.college.campcon.dto;

import com.college.campcon.entity.RoomType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoomDetailResponse(
        UUID id,
        String name,
        String description,
        RoomType type,
        boolean isPublic,
        Instant createdAt,
        List<RoomMemberResponse> members
) {
}
