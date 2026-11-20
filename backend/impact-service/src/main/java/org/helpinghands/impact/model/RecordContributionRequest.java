package org.helpinghands.impact.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RecordContributionRequest(
        @NotNull UUID contributorId,
        UUID aggregateId,
        @NotBlank String contributionType,
        String locality,
        String category,
        Double value
) { }
