package org.helpinghands.notification.model;

import java.time.Instant;
import java.util.UUID;

public record DeliveryLog(
        UUID id,
        UUID jobId,
        Channel channel,
        String provider,
        DeliveryStatus status,
        String providerMessageId,
        String detail,
        Instant createdAt
) { }
