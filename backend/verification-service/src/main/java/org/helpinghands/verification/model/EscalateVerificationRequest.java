package org.helpinghands.verification.model;

import java.util.UUID;

public record EscalateVerificationRequest(UUID actorId, String reason) { }
