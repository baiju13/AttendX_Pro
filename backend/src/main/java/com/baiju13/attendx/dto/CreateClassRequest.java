package com.baiju13.attendx.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateClassRequest(
        @NotNull UUID subjectId,
        @NotNull UUID teacherId,
        @NotBlank @Size(max = 10) String section,
        @Min(1) @Max(12) int semester
) {
}
