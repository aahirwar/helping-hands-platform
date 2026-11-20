package org.helpinghands.needs.model;

import java.util.UUID;

public record VerificationRequest(VerificationStatus status, UUID reviewerId, String notes) { }
