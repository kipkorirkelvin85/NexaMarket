package com.example.backend.audit.dto;

import java.time.Instant;

public final class AdminAuditDtos {
    private AdminAuditDtos() {}

    public record AuditLogResponse(
            Long id,
            Long actorUserId,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            String oldValue,
            String newValue,
            String metadata,
            String ipAddress,
            String userAgent,
            Instant occurredAt
    ) {}
}
