package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationDocument(
        UUID id,
        UUID caseId,
        String documentType,
        String documentUri,
        DocumentStatus status,
        UUID reviewerId,
        String notes,
        Instant createdAt,
        Instant reviewedAt
) { }
