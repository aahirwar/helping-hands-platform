package org.helpinghands.needs.model;

import java.time.Instant;
import java.util.UUID;

public record NeedAuditLog(
        UUID id,
        UUID needId,
        UUID actorId,
        String action,
        String details,
        Instant createdAt
) { }
