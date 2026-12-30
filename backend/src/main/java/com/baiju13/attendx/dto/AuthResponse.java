package com.baiju13.attendx.dto;

import com.baiju13.attendx.domain.Role;

import java.util.UUID;

public record AuthResponse(UUID userId, String email, Role role, String accessToken, String refreshToken) {
}
