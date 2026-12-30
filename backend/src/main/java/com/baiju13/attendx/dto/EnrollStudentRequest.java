package com.baiju13.attendx.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record EnrollStudentRequest(
        @NotNull UUID classId,
        @NotNull UUID studentId
) {
}
