package org.helpinghands.needs.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateNeedRequest(
        @NotNull UUID beneficiaryId,
        @NotNull NeedCategory category,
        @NotBlank String description,
        @NotNull Urgency urgency,
        @NotBlank String locality,
        List<String> documents,
        Double latitude,
        Double longitude,
        Instant availableFrom
) { }
