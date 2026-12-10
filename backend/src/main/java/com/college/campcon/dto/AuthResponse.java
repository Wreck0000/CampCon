package com.college.campcon.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {
}
