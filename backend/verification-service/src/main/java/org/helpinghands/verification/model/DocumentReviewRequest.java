package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DocumentReviewRequest(
        @NotNull DocumentStatus status,
        UUID reviewerId,
        String notes
) { }
