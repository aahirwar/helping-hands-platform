package org.helpinghands.needs.model;

import java.time.Instant;
import java.util.UUID;

public record NeedDomainEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        boolean published,
        Instant createdAt
) { }
