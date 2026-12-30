package com.baiju13.attendx.dto;

import java.time.Instant;
import java.util.UUID;

public record DeviceResponse(UUID id, String deviceId, boolean active, Instant createdAt) {
}
