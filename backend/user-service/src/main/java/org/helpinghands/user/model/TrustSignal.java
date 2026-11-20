package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record TrustSignal(
        UUID id,
        UUID userId,
        String signalType,
        int scoreDelta,
        String source,
        String notes,
        Instant createdAt
) { }
