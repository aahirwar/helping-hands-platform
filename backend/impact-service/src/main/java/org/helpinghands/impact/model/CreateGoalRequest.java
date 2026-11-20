package org.helpinghands.impact.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record CreateGoalRequest(
        @NotBlank String metricKey,
        @Min(1) double targetValue,
        Period period,
        String locality,
        Instant dueAt
) { }
