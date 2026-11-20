package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record MetricSnapshot(
        UUID id,
        String metricKey,
        Period period,
        String locality,
        String category,
        double value,
        Instant computedAt
) { }
