package org.helpinghands.needs.model;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record EvidenceRequest(@NotBlank String documentUri, UUID actorId, String notes) { }
