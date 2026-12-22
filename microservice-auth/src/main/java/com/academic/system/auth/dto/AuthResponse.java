package com.academic.system.auth.dto;

public record AuthResponse(

        String token,
        String email,
        String role
) {
}
