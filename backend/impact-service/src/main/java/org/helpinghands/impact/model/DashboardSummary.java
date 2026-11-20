package org.helpinghands.impact.model;

import java.util.List;

public record DashboardSummary(
        List<MetricSnapshot> metrics,
        List<OutcomeRecord> outcomes,
        List<ContributionRecord> contributions,
        List<AuditEntry> audit,
        List<GoalProgress> goals,
        List<TrendInsight> insights
) { }
