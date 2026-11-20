package org.helpinghands.user.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateSessionRequest(
        @NotNull UUID userId,
        @NotNull SessionChannel channel,
        @NotBlank String subject
) { }
