package org.helpinghands.user.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record TrustSignalRequest(
        @NotBlank String signalType,
        @Min(-100) @Max(100) int scoreDelta,
        @NotBlank String source,
        String notes
) { }
