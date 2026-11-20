package org.helpinghands.gateway.model;

public record ImpactSummary(
        long totalUsers,
        long totalNeeds,
        long verifiedNeeds,
        long commitments,
        long closedCases
) { }
