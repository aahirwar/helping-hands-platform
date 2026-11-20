package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record OutcomeRecord(
        UUID id,
        UUID aggregateId,
        String outcomeType,
        OutcomeStatus status,
        UUID beneficiaryId,
        String locality,
        String category,
        double value,
        String evidenceUri,
        Instant recordedAt
) { }
