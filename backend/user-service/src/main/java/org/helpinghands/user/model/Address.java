package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record Address(
        UUID userId,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String country,
        Double latitude,
        Double longitude,
        Integer serviceRadiusKm,
        Instant updatedAt
) { }
