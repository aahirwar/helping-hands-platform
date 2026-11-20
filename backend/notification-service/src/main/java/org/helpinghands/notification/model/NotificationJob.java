package org.helpinghands.notification.model;

import java.time.Instant;
import java.util.UUID;

public record NotificationJob(
        UUID id,
        UUID sourceEventId,
        String eventType,
        UUID aggregateId,
        UUID recipientUserId,
        String recipientPhone,
        String recipientEmail,
        String recipientDeviceToken,
        String recipientDisplayName,
        Channel channel,
        String templateKey,
        String language,
        String subject,
        String message,
        JobStatus status,
        Instant scheduledAt,
        int attempts,
        int maxAttempts,
        String providerMessageId,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) { }
