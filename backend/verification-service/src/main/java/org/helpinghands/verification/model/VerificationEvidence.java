package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record VerificationEvidence(
        UUID id,
        UUID caseId,
        String evidenceType,
        String evidenceUri,
        UUID submittedBy,
        String notes,
        Instant createdAt
) { }
