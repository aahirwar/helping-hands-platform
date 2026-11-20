package org.helpinghands.notification.model;

import java.time.Instant;
import java.util.UUID;

public record QueuedEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        QueueStatus status,
        int attempts,
        Instant nextAttemptAt,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) { }
