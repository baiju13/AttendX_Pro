package com.baiju13.attendx.dto;

import com.baiju13.attendx.domain.AttendanceStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ManualMarkRequest(
        @NotNull UUID studentId,
        @NotNull AttendanceStatus status
) {
}
