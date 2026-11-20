package org.helpinghands.notification.model;

import java.time.Instant;
import java.util.UUID;

public record NotificationTemplate(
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
