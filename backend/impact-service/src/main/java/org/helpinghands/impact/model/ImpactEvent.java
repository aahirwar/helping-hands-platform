package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record ImpactEvent(
        UUID id,
        String sourceService,
        String eventType,
        UUID aggregateId,
        UUID actorId,
        String locality,
        String category,
        double numericValue,
        String payload,
        Instant occurredAt,
        Instant collectedAt
) { }
