package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationDomainEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        boolean published,
        Instant createdAt
) { }
