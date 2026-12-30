package com.baiju13.attendx.dto;

import java.time.Instant;
import java.util.UUID;

public record SessionResponse(UUID id, UUID classId, String subjectCode, String section,
                              Instant startedAt, Instant endedAt, boolean active,
                              double latitude, double longitude, int radiusM) {
}
