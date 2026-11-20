package org.helpinghands.user.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ReviewKycRequest(
        @NotNull KycStatus status,
        UUID reviewerId,
        String notes
) { }
