package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record KycDocument(
        UUID id,
        UUID userId,
        KycDocumentType documentType,
        String documentUri,
        KycStatus status,
        UUID reviewerId,
        String notes,
        Instant submittedAt,
        Instant reviewedAt
) { }
