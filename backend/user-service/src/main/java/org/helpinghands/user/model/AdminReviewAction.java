package org.helpinghands.user.model;

import java.time.Instant;
import java.util.UUID;

public record AdminReviewAction(
        UUID id,
        UUID targetUserId,
        UUID adminId,
        AdminAction action,
        String notes,
        Instant createdAt
) { }
