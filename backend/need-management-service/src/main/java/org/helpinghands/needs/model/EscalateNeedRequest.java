package org.helpinghands.needs.model;

import java.util.UUID;

public record EscalateNeedRequest(UUID actorId, String reason) { }
