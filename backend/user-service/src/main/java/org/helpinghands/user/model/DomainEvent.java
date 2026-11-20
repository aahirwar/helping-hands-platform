package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record DomainEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        boolean published,
        Instant createdAt
) { }
