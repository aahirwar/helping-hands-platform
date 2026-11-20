package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record ActivityLog(
        UUID id,
        UUID userId,
        UUID actorId,
        String action,
        String details,
        Instant createdAt
) { }
