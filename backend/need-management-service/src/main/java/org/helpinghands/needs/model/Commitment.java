package org.helpinghands.needs.model;

import java.time.Instant;
import java.util.UUID;

public record Commitment(
        UUID id,
        UUID needId,
        UUID helperId,
        String commitmentType,
        CommitmentStatus status,
        Instant createdAt
) { }
