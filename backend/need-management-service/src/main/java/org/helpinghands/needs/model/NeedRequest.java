package org.helpinghands.needs.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record NeedRequest(
        UUID id,
        UUID beneficiaryId,
        NeedCategory category,
        String description,
        Urgency urgency,
        String locality,
        NeedStatus status,
        List<String> documents,
        int priorityScore,
        String assignedTeam,
        Double latitude,
        Double longitude,
        Instant availableFrom,
        Instant slaDueAt,
        Instant createdAt,
        Instant updatedAt
) { }
