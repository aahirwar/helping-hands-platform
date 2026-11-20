package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record ImpactReport(UUID id, String title, String audience, Period period, String locality, String content, Instant generatedAt) { }
