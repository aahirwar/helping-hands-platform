package org.helpinghands.gateway.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationCase(
        UUID id,
        String subjectType,
        UUID subjectId,
        VerificationStatus status,
        UUID reviewerId,
        String notes,
        Instant createdAt
) { }
