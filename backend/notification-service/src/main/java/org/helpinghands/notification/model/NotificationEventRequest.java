package org.helpinghands.notification.model;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record NotificationEventRequest(
        @NotBlank String eventType,
        UUID aggregateId,
        UUID recipientUserId,
        List<UUID> recipientUserIds,
        String recipientPhone,
        String recipientEmail,
        String recipientDeviceToken,
        String templateKey,
        List<Channel> channels,
        String language,
        Instant scheduledAt,
        Map<String, Object> attributes
) { }
