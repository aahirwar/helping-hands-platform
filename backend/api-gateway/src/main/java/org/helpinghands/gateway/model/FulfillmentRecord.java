package org.helpinghands.gateway.model;

import java.time.Instant;
import java.util.UUID;

public record FulfillmentRecord(
        UUID id,
        UUID commitmentId,
        String proofUri,
        boolean beneficiaryConfirmed,
        FulfillmentStatus status,
        Instant closedAt
) { }
