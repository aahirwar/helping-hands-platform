package org.helpinghands.notification.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DeliveryWebhookRequest(
        @NotNull UUID jobId,
        @NotNull Channel channel,
        @NotNull DeliveryStatus status,
        String providerMessageId,
        String detail
) { }
