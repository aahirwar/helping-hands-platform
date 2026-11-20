package org.helpinghands.gateway.model;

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
        Double latitude,
        Double longitude,
        Instant availableFrom,
        Instant createdAt
) {
    public NeedRequest withStatus(NeedStatus nextStatus) {
        return new NeedRequest(id, beneficiaryId, category, description, urgency, locality, nextStatus, documents,
                latitude, longitude, availableFrom, createdAt);
    }
}
