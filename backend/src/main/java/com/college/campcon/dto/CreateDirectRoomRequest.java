package com.college.campcon.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateDirectRoomRequest(
        @NotNull(message = "targetUserId is required")
        UUID targetUserId
) {
}
