package org.helpinghands.impact;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

enum Period { DAILY, WEEKLY, MONTHLY, ALL_TIME }
enum OutcomeStatus { IN_PROGRESS, ACHIEVED, VERIFIED, DISPUTED }

record CollectImpactEventRequest(
        @NotBlank String sourceService,
        @NotBlank String eventType,
        UUID aggregateId,
        UUID actorId,
        String locality,
        String category,
        Double numericValue,
        Instant occurredAt,
        Map<String, Object> payload
) { }

record RecordOutcomeRequest(
        @NotNull UUID aggregateId,
        @NotBlank String outcomeType,
        OutcomeStatus status,
        UUID beneficiaryId,
        String locality,
        String category,
        Double value,
        String evidenceUri
) { }

record RecordContributionRequest(
        @NotNull UUID contributorId,
        UUID aggregateId,
        @NotBlank String contributionType,
        String locality,
        String category,
        Double value
) { }

record CreateGoalRequest(
        @NotBlank String metricKey,
        @Min(1) double targetValue,
        Period period,
        String locality,
        Instant dueAt
) { }

record BuildReportRequest(
        String title,
        String audience,
        Period period,
        String locality
) { }

record DashboardQuery(Period period, String locality, String category, @Min(1) @Max(200) Integer limit) { }

record ImpactEvent(
        UUID id,
        String sourceService,
        String eventType,
        UUID aggregateId,
        UUID actorId,
        String locality,
        String category,
        double numericValue,
        String payload,
        Instant occurredAt,
        Instant collectedAt
) { }

record MetricCatalogEntry(
        String metricKey,
        String displayName,
        String description,
        String unit,
        List<String> sourceEventTypes,
        boolean active,
        Instant updatedAt
) { }

record MetricSnapshot(
        UUID id,
        String metricKey,
        Period period,
        String locality,
        String category,
        double value,
        Instant computedAt
) { }

record OutcomeRecord(
        UUID id,
        UUID aggregateId,
        String outcomeType,
        OutcomeStatus status,
        UUID beneficiaryId,
        String locality,
        String category,
        double value,
        String evidenceUri,
        Instant recordedAt
) { }

record ContributionRecord(
        UUID id,
        UUID contributorId,
        UUID aggregateId,
        String contributionType,
        String locality,
        String category,
        double value,
        Instant recordedAt
) { }

record AuditEntry(UUID id, UUID actorId, UUID aggregateId, String action, String details, boolean anomaly, Instant createdAt) { }

record ImpactReport(UUID id, String title, String audience, Period period, String locality, String content, Instant generatedAt) { }

record ImpactGoal(UUID id, String metricKey, double targetValue, Period period, String locality, Instant dueAt, boolean active, Instant createdAt) { }

record PublishedMetric(UUID id, String eventType, String metricKey, String payload, boolean published, Instant createdAt) { }

record GoalProgress(ImpactGoal goal, double currentValue, double percentComplete, boolean breached) { }

record TrendInsight(String metricKey, double currentValue, double previousValue, double delta, String message) { }

record DashboardSummary(
        List<MetricSnapshot> metrics,
        List<OutcomeRecord> outcomes,
        List<ContributionRecord> contributions,
        List<AuditEntry> audit,
        List<GoalProgress> goals,
        List<TrendInsight> insights
) { }

record ImpactSummary(long collectedEvents, long outcomesAchieved, long contributions, long reports, long activeGoals, long publishedAlerts) { }

record CollectImpactEventResult(UUID eventId, int snapshotsCreated, List<String> metricKeys) { }

