package com.college.campcon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SendMessageRequest(
        @NotNull(message = "roomId is required")
        UUID roomId,

        @NotBlank(message = "Message content cannot be empty")
        String content
) {
}
