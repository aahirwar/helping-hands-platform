package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record UserSession(
        UUID id,
        UUID userId,
        SessionChannel channel,
        String subject,
        boolean otpVerified,
        Instant expiresAt,
        Instant createdAt
) { }
