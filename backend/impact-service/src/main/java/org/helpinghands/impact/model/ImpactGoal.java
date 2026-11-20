package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record ImpactGoal(UUID id, String metricKey, double targetValue, Period period, String locality, Instant dueAt, boolean active, Instant createdAt) { }
