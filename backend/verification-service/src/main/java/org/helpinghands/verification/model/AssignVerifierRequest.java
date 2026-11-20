package org.helpinghands.verification.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignVerifierRequest(@NotNull UUID verifierId) { }
