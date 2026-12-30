package com.baiju13.attendx.dto;

import java.util.UUID;

public record EnrollmentResponse(UUID id, UUID classId, String subjectCode, String section,
                                 String studentName, String rollNumber) {
}
