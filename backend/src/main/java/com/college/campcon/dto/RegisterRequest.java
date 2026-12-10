package com.college.campcon.dto;

import com.college.campcon.entity.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,

        @NotBlank(message = "Display name is required")
        @Size(min = 2, max = 60, message = "Display name must be between 2 and 60 characters")
        String displayName,

        UserRole role,

        @Size(max = 40)
        String branch,

        @Min(1)
        @Max(12)
        Integer semester,

        @Size(max = 20)
        String division,

        @Size(max = 30)
        String rollNo
) {
}
