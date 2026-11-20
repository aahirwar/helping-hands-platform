package org.helpinghands.impact.model;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CollectImpactEventRequest(
        @NotBlank String sourceService,
        @NotBlank String eventType,
        UUID aggregateId,
        UUID actorId,
        String locality,
        String category,
        Double numericValue,
        Instant occurredAt,
        Map<String, Object> payload
) { }
