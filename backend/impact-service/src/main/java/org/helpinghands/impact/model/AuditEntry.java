package org.helpinghands.impact.model;

import java.time.Instant;
import java.util.UUID;

public record AuditEntry(UUID id, UUID actorId, UUID aggregateId, String action, String details, boolean anomaly, Instant createdAt) { }
