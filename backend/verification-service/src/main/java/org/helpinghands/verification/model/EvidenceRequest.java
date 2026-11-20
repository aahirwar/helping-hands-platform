package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record EvidenceRequest(
        @NotBlank String evidenceType,
        @NotBlank String evidenceUri,
        UUID submittedBy,
        String notes
) { }
