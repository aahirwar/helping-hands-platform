package org.helpinghands.notification;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

enum Channel { SMS, WHATSAPP, PUSH }
enum JobStatus { SCHEDULED, SENT, DELIVERED, FAILED, SKIPPED }
enum QueueStatus { RECEIVED, PROCESSED, FAILED, DLQ }
enum DeliveryStatus { SENT, DELIVERED, FAILED }

record NotificationEventRequest(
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

record SendNotificationRequest(
        @NotNull UUID recipientUserId,
        @NotBlank String templateKey,
        List<Channel> channels,
        String language,
        Instant scheduledAt,
        Map<String, Object> attributes
) { }

record UpsertTemplateRequest(
        @NotBlank String templateKey,
        @NotNull Channel channel,
        String language,
        String subject,
        @NotBlank String body,
        Boolean active
) { }

record DeliveryWebhookRequest(
        @NotNull UUID jobId,
        @NotNull Channel channel,
        @NotNull DeliveryStatus status,
        String providerMessageId,
        String detail
) { }

record ProcessQueueRequest(@Min(1) @Max(100) Integer limit) { }

record DeviceTokenRegistrationRequest(
        @NotNull UUID userId,
        @NotBlank String token,
        @NotBlank String platform
) { }

record NotificationTemplate(
        UUID id,
        String templateKey,
        Channel channel,
        String language,
        String subject,
        String body,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) { }

record Recipient(
        UUID userId,
        String displayName,
        String phone,
        String email,
        String deviceToken,
        String language,
        List<Channel> allowedChannels
) { }

record NotificationJob(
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

record DeliveryLog(
        UUID id,
        UUID jobId,
        Channel channel,
        String provider,
        DeliveryStatus status,
        String providerMessageId,
        String detail,
        Instant createdAt
) { }

record QueuedEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        QueueStatus status,
        int attempts,
        Instant nextAttemptAt,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) { }

record DeadLetter(
        UUID id,
        UUID sourceId,
        String sourceType,
        String eventType,
        String payload,
        String reason,
        Instant createdAt
) { }

record NotificationSummary(
        long queuedEvents,
        long scheduledJobs,
        long sentJobs,
        long deliveredJobs,
        long failedJobs,
        long deadLetters
) { }

record IngestResult(UUID eventId, QueueStatus status, int jobsCreated, List<UUID> jobIds) { }
