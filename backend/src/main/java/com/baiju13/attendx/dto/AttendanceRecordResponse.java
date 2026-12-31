package com.baiju13.attendx.dto;

import java.time.Instant;
import java.util.UUID;

public record AttendanceRecordResponse(UUID id, UUID sessionId, UUID studentId, String subjectCode,
                                       String studentName, String rollNumber,
                                       String status, String source, Instant markedAt) {
}
