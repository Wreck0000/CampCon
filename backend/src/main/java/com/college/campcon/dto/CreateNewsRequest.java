package com.college.campcon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateNewsRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
        String title,

        @Size(max = 300)
        String summary,

        @NotBlank(message = "Content is required")
        String content,

        @Size(max = 40)
        String tag
) {
}
