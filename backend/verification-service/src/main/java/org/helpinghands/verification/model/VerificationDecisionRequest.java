package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VerificationDecisionRequest(
        @NotNull VerificationStatus status,
        UUID reviewerId,
        String notes
) { }
