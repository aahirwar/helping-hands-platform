package org.helpinghands.user.model;

import java.util.List;

public record PreferencesRequest(
        String preferredLanguage,
        List<String> notificationChannels,
        boolean consentShareProfile,
        boolean consentContact,
        boolean consentDataProcessing
) { }
