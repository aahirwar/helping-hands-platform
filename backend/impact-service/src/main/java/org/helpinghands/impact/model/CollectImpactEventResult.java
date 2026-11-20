package org.helpinghands.impact.model;

import java.util.List;
import java.util.UUID;

public record CollectImpactEventResult(UUID eventId, int snapshotsCreated, List<String> metricKeys) { }
