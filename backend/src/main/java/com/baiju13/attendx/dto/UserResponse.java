package com.baiju13.attendx.dto;

import java.util.UUID;

public record UserResponse(UUID userId, String email, String role, String fullName) {
}
