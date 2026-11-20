package org.helpinghands.gateway.model;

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
        Instant createdAt
) { }
