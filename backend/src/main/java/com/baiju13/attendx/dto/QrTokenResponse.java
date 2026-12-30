package com.baiju13.attendx.dto;

import java.time.Instant;
import java.util.UUID;

public record QrTokenResponse(UUID sessionId, String qrToken, Instant expiresAt) {
}
