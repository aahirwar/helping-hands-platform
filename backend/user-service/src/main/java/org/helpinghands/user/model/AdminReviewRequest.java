package org.helpinghands.user.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AdminReviewRequest(
        UUID adminId,
        @NotNull AdminAction action,
        String notes
) { }
