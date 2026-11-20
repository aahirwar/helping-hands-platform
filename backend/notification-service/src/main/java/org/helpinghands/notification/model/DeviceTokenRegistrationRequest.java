package org.helpinghands.notification.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DeviceTokenRegistrationRequest(
        @NotNull UUID userId,
        @NotBlank String token,
        @NotBlank String platform
) { }
