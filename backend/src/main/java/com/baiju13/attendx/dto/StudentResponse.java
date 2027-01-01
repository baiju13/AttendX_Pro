package com.baiju13.attendx.dto;

import java.util.UUID;

public record StudentResponse(UUID id, UUID userId, String email, String fullName, String rollNumber, boolean active) {
}

