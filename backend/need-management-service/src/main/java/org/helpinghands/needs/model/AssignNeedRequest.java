package org.helpinghands.needs.model;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record AssignNeedRequest(@NotBlank String assignedTeam, UUID actorId, String notes) { }
