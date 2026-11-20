package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateVerificationRequest(
        @NotBlank String subjectType,
        @NotNull UUID subjectId,
        @NotNull VerificationType verificationType,
        UUID requestedBy,
        VerificationPriority priority,
        List<DocumentRequest> documents,
        String notes
) { }
