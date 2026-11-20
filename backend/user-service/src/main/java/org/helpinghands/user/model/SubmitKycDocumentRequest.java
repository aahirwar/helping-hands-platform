package org.helpinghands.user.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubmitKycDocumentRequest(
        @NotNull KycDocumentType documentType,
        @NotBlank String documentUri
) { }
