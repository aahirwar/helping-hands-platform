package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record PublishedMetric(UUID id, String eventType, String metricKey, String payload, boolean published, Instant createdAt) { }
