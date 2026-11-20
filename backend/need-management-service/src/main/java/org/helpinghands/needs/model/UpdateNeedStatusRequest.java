package org.helpinghands.needs.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateNeedStatusRequest(@NotNull NeedStatus status, UUID actorId, String notes) { }
