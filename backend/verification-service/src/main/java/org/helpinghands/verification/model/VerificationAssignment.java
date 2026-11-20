package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationAssignment(
        UUID id,
        UUID caseId,
        UUID verifierId,
        Instant assignedAt,
        Instant completedAt
) { }
