package org.helpinghands.user.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddressRequest(
        @NotBlank String line1,
        String line2,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String postalCode,
        String country,
        Double latitude,
        Double longitude,
        @Min(1) @Max(500) Integer serviceRadiusKm
) { }
