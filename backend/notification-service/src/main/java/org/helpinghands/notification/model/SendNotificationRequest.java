package org.helpinghands.notification.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record SendNotificationRequest(
        @NotNull UUID recipientUserId,
        @NotBlank String templateKey,
        List<Channel> channels,
        String language,
        Instant scheduledAt,
        Map<String, Object> attributes
) { }
