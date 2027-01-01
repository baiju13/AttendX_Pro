package com.baiju13.attendx.dto;

import java.util.UUID;

public record TeacherResponse(UUID id, UUID userId, String email, String fullName, String employeeCode, boolean active) {
}

