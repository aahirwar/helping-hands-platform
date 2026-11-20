package org.helpinghands.notification.model;

import java.util.List;
import java.util.UUID;

public record IngestResult(UUID eventId, QueueStatus status, int jobsCreated, List<UUID> jobIds) { }
