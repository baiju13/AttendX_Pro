package com.baiju13.attendx.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(UUID id, UUID actorId, String actorEmail, String action,
                               String entity, UUID entityId, String details, Instant createdAt) {
}
