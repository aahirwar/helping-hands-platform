package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationCase(
        UUID id,
        String subjectType,
        UUID subjectId,
        VerificationType verificationType,
        VerificationStatus status,
        UUID requestedBy,
        UUID reviewerId,
        VerificationPriority priority,
        Instant slaDueAt,
        Integer trustScore,
        String notes,
        Instant createdAt,
        Instant updatedAt
) { }
