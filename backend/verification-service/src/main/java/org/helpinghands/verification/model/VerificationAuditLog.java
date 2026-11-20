package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationAuditLog(
        UUID id,
        UUID caseId,
        UUID actorId,
        String action,
        String details,
        Instant createdAt
) { }
