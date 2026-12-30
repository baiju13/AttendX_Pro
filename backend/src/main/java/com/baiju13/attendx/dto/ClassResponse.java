package com.baiju13.attendx.dto;

import java.util.UUID;

public record ClassResponse(UUID id, String subjectCode, String subjectName,
                            String teacherName, String section, int semester) {
}
