package org.helpinghands.user.model;

import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(@NotNull Role role) { }
