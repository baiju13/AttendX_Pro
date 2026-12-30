package com.baiju13.attendx.dto;

import java.util.UUID;

public record AttendanceSummaryResponse(UUID classId, String subjectCode, String section,
                                        long totalSessions, long present, long late, long absent,
                                        double percentage) {
}
