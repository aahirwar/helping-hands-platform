package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record FieldCheckRequest(
        UUID verifierId,
        @NotNull FieldCheckOutcome outcome,
        String notes,
        String location
) { }
