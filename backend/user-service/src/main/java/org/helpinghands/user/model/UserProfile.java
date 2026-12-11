package org.helpinghands.user.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;


public record UserProfile(
        UUID id,
        Role role,
        String displayName,
        String phone,
        String email,
        String locality,
        List<String> helpAreas,
        int trustScore,
        OnboardingStatus onboardingStatus,
        KycStatus kycStatus,
        Instant createdAt,
        Instant updatedAt
) { }
