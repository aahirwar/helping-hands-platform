package org.helpinghands.verification.model;

import java.time.Instant;
import java.util.UUID;

public record FieldCheck(
        UUID id,
        UUID caseId,
        UUID verifierId,
        FieldCheckOutcome outcome,
        String notes,
        String location,
        Instant checkedAt
) { }
