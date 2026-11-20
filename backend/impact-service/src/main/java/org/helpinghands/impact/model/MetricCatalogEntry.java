package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.List;

public record MetricCatalogEntry(
        String metricKey,
        String displayName,
        String description,
        String unit,
        List<String> sourceEventTypes,
        boolean active,
        Instant updatedAt
) { }
