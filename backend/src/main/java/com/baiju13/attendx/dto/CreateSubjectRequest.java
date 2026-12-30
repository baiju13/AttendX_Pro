package com.baiju13.attendx.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 150) String name
) {
}
