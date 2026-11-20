package org.helpinghands.notification.model;

import java.time.Instant;
import java.util.UUID;

public record DeadLetter(
        UUID id,
        UUID sourceId,
        String sourceType,
        String eventType,
        String payload,
        String reason,
        Instant createdAt
) { }
