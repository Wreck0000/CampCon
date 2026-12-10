package com.college.campcon.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddMemberRequest(
        @NotNull(message = "userId is required")
        UUID userId
) {
}
