package org.helpinghands.notification.model;

import java.util.List;
import java.util.UUID;

public record Recipient(
        UUID userId,
        String displayName,
        String phone,
        String email,
        String deviceToken,
        String language,
        List<Channel> allowedChannels
) { }
