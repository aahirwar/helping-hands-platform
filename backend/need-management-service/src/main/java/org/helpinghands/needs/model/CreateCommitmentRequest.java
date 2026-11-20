package org.helpinghands.needs.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateCommitmentRequest(@NotNull UUID needId, @NotNull UUID helperId, @NotBlank String commitmentType) { }
