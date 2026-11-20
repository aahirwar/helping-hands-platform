package org.helpinghands.impact.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RecordOutcomeRequest(
        @NotNull UUID aggregateId,
        @NotBlank String outcomeType,
        OutcomeStatus status,
        UUID beneficiaryId,
        String locality,
        String category,
        Double value,
        String evidenceUri
) { }
