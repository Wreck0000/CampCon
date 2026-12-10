package com.college.campcon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateGroupRoomRequest(
        @NotBlank(message = "Group name is required")
        @Size(min = 2, max = 80, message = "Group name must be between 2 and 80 characters")
        String name,

        @Size(max = 250, message = "Description must be at most 250 characters")
        String description,

        Boolean isPublic,

        List<UUID> memberIds
) {
}
