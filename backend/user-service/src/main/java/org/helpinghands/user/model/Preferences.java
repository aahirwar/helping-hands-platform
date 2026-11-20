package org.helpinghands.user.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Preferences(
        UUID userId,
        String preferredLanguage,
        List<String> notificationChannels,
        boolean consentShareProfile,
        boolean consentContact,
        boolean consentDataProcessing,
        Instant updatedAt
) { }
