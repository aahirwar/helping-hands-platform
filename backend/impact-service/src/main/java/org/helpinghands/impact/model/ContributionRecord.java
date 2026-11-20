package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record ContributionRecord(
        UUID id,
        UUID contributorId,
        UUID aggregateId,
        String contributionType,
        String locality,
        String category,
        double value,
        Instant recordedAt
) { }
