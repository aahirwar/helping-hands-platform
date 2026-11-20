package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotBlank;

public record AddDocumentRequest(
        @NotBlank String documentType,
        @NotBlank String documentUri
) { }
