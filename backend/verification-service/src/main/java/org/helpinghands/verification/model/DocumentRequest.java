package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotBlank;

public record DocumentRequest(
        @NotBlank String documentType,
        @NotBlank String documentUri
) { }
