package org.helpinghands.notification.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertTemplateRequest(
        @NotBlank String templateKey,
        @NotNull Channel channel,
        String language,
        String subject,
        @NotBlank String body,
        Boolean active
) { }
