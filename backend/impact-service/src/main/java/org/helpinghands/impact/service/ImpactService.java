package org.helpinghands.impact.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.helpinghands.impact.model.AuditEntry;
import org.helpinghands.impact.model.BuildReportRequest;
import org.helpinghands.impact.model.CollectImpactEventRequest;
import org.helpinghands.impact.model.CollectImpactEventResult;
import org.helpinghands.impact.model.ContributionRecord;
import org.helpinghands.impact.model.CreateGoalRequest;
import org.helpinghands.impact.model.DashboardQuery;
import org.helpinghands.impact.model.DashboardSummary;
import org.helpinghands.impact.model.GoalProgress;
import org.helpinghands.impact.model.ImpactEvent;
import org.helpinghands.impact.model.ImpactGoal;
import org.helpinghands.impact.model.ImpactReport;
import org.helpinghands.impact.model.ImpactSummary;
import org.helpinghands.impact.model.MetricCatalogEntry;
import org.helpinghands.impact.model.MetricSnapshot;
import org.helpinghands.impact.model.OutcomeRecord;
import org.helpinghands.impact.model.OutcomeStatus;
import org.helpinghands.impact.model.Period;
import org.helpinghands.impact.model.PublishedMetric;
import org.helpinghands.impact.model.RecordContributionRequest;
import org.helpinghands.impact.model.RecordOutcomeRequest;
import org.helpinghands.impact.model.TrendInsight;
import org.helpinghands.impact.repository.AuditRepository;
import org.helpinghands.impact.repository.ContributionRepository;
import org.helpinghands.impact.repository.GoalRepository;
import org.helpinghands.impact.repository.ImpactEventRepository;
import org.helpinghands.impact.repository.MetricCatalogRepository;
import org.helpinghands.impact.repository.MetricSnapshotRepository;
import org.helpinghands.impact.repository.OutcomeRepository;
import org.helpinghands.impact.repository.PublishedMetricRepository;
import org.helpinghands.impact.repository.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ImpactService {
    private final ImpactEventRepository eventRepository;
    private final MetricCatalogRepository catalogRepository;
    private final MetricSnapshotRepository snapshotRepository;
    private final OutcomeRepository outcomeRepository;
    private final ContributionRepository contributionRepository;
    private final AuditRepository auditRepository;
    private final ReportRepository reportRepository;
    private final GoalRepository goalRepository;
    private final PublishedMetricRepository publishedMetricRepository;
    private final ObjectMapper objectMapper;

    public ImpactService(ImpactEventRepository eventRepository,
                         MetricCatalogRepository catalogRepository,
                         MetricSnapshotRepository snapshotRepository,
                         OutcomeRepository outcomeRepository,
                         ContributionRepository contributionRepository,
                         AuditRepository auditRepository,
                         ReportRepository reportRepository,
                         GoalRepository goalRepository,
                         PublishedMetricRepository publishedMetricRepository,
                         ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.catalogRepository = catalogRepository;
        this.snapshotRepository = snapshotRepository;
        this.outcomeRepository = outcomeRepository;
        this.contributionRepository = contributionRepository;
        this.auditRepository = auditRepository;
        this.reportRepository = reportRepository;
        this.goalRepository = goalRepository;
        this.publishedMetricRepository = publishedMetricRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CollectImpactEventResult collectEvent(@Valid CollectImpactEventRequest request) {
        UUID eventId = UUID.randomUUID();
        String payload = serializePayload(request.payload());

        eventRepository.insert(
                eventId,
                request.sourceService(),
                request.eventType(),
                request.aggregateId(),
                request.actorId(),
                request.locality(),
                request.category(),
                request.numericValue(),
                payload,
                request.occurredAt() != null ? request.occurredAt() : Instant.now()
        );

        List<String> affectedMetrics = aggregateMetricsForEvent(request);
        return new CollectImpactEventResult(eventId, affectedMetrics.size(), affectedMetrics);
    }

    private List<String> aggregateMetricsForEvent(CollectImpactEventRequest request) {
        List<String> affectedMetrics = new ArrayList<>();
        List<MetricCatalogEntry> catalog = catalogRepository.findAll();

        for (MetricCatalogEntry entry : catalog) {
            if (entry.sourceEventTypes().contains(request.eventType())) {
                UUID snapshotId = UUID.randomUUID();
                double value = request.numericValue() != null ? request.numericValue() : 1.0;
                String period = determinePeriod();

                snapshotRepository.insert(
                        snapshotId,
                        entry.metricKey(),
                        period,
                        request.locality(),
                        request.category(),
                        value
                );

                affectedMetrics.add(entry.metricKey());

                publishMetricIfGoalBreached(entry.metricKey(), value);
            }
        }

        return affectedMetrics;
    }

    private void publishMetricIfGoalBreached(String metricKey, double value) {
        List<ImpactGoal> goals = goalRepository.findActive();
        for (ImpactGoal goal : goals) {
            if (goal.metricKey().equals(metricKey) && value >= goal.targetValue()) {
                UUID publishId = UUID.randomUUID();
                Map<String, Object> payloadMap = Map.of(
                        "metricKey", metricKey,
                        "value", value,
                        "targetValue", goal.targetValue(),
                        "status", "BREACHED"
                );
                String payload = serializePayload(payloadMap);
                publishedMetricRepository.insert(publishId, "GoalBreached", metricKey, payload);
            }
        }
    }

    private String determinePeriod() {
        return Period.DAILY.name();
    }

    private String serializePayload(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload != null ? payload : new HashMap<>());
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    public List<ImpactEvent> listEvents(String sourceService, String eventType) {
        return eventRepository.findBySourceServiceAndEventType(sourceService, eventType);
    }

    public List<MetricCatalogEntry> metricCatalog() {
        return catalogRepository.findAll();
    }

    public List<MetricSnapshot> metrics(DashboardQuery query) {
        String period = query.period() != null ? query.period().name() : null;
        return snapshotRepository.findByPeriodAndLocalityAndCategory(
                period, query.locality(), query.category(), query.limit() != null ? query.limit() : 100
        );
    }

    @Transactional
    public OutcomeRecord recordOutcome(@Valid RecordOutcomeRequest request) {
        UUID outcomeId = UUID.randomUUID();
        OutcomeStatus status = request.status() != null ? request.status() : OutcomeStatus.IN_PROGRESS;
        double value = request.value() != null ? request.value() : 1.0;

        outcomeRepository.insert(
                outcomeId,
                request.aggregateId(),
                request.outcomeType(),
                status.name(),
                request.beneficiaryId(),
                request.locality(),
                request.category(),
                value,
                request.evidenceUri()
        );

        createAuditEntry(UUID.randomUUID(), null, request.aggregateId(), "OUTCOME_RECORDED",
                String.format("Outcome %s recorded with status %s", request.outcomeType(), status));

        return new OutcomeRecord(
                outcomeId,
                request.aggregateId(),
                request.outcomeType(),
                status,
                request.beneficiaryId(),
                request.locality(),
                request.category(),
                value,
                request.evidenceUri(),
                Instant.now()
        );
    }

    public List<OutcomeRecord> outcomes(String locality, String category) {
        return outcomeRepository.findByLocalityAndCategory(locality, category);
    }

    @Transactional
    public ContributionRecord recordContribution(@Valid RecordContributionRequest request) {
        UUID contributionId = UUID.randomUUID();
        double value = request.value() != null ? request.value() : 1.0;

        contributionRepository.insert(
                contributionId,
                request.contributorId(),
                request.aggregateId(),
                request.contributionType(),
                request.locality(),
                request.category(),
                value
        );

        createAuditEntry(UUID.randomUUID(), request.contributorId(), request.aggregateId(),
                "CONTRIBUTION_RECORDED", String.format("Contribution %s recorded", request.contributionType()));

        return new ContributionRecord(
                contributionId,
                request.contributorId(),
                request.aggregateId(),
                request.contributionType(),
                request.locality(),
                request.category(),
                value,
                Instant.now()
        );
    }

    public List<ContributionRecord> contributions(UUID contributorId) {
        if (contributorId != null) {
            return contributionRepository.findByContributorId(contributorId);
        }
        return contributionRepository.findAll();
    }

    public List<AuditEntry> audit(Boolean anomaly) {
        return auditRepository.findByAnomaly(anomaly);
    }

    private void createAuditEntry(UUID id, UUID actorId, UUID aggregateId, String action, String details) {
        auditRepository.insert(id, actorId, aggregateId, action, details, false);
    }

    public DashboardSummary dashboard(DashboardQuery query) {
        String period = query.period() != null ? query.period().name() : null;
        List<MetricSnapshot> metrics = snapshotRepository.findByPeriodAndLocalityAndCategory(
                period, query.locality(), query.category(), query.limit() != null ? query.limit() : 100
        );
        List<OutcomeRecord> outcomes = outcomeRepository.findByLocalityAndCategory(query.locality(), query.category());
        List<ContributionRecord> contributions = contributionRepository.findAll();
        List<AuditEntry> auditEntries = auditRepository.findByAnomaly(null);
        List<GoalProgress> goals = getGoalsProgress();
        Period periodForInsights = query.period() != null ? query.period() : Period.ALL_TIME;
        List<TrendInsight> insights = insights(periodForInsights);

        return new DashboardSummary(metrics, outcomes, contributions, auditEntries, goals, insights);
    }

    @Transactional
    public ImpactReport buildReport(@Valid BuildReportRequest request) {
        UUID reportId = UUID.randomUUID();
        String title = request.title() != null ? request.title() : "Impact Report";
        String audience = request.audience() != null ? request.audience() : "NGO";
        Period periodEnum = request.period() != null ? request.period() : Period.MONTHLY;
        String period = periodEnum.name();
        String content = generateReportContent(request);

        reportRepository.insert(reportId, title, audience, period, request.locality(), content);

        createAuditEntry(UUID.randomUUID(), null, null, "REPORT_GENERATED",
                String.format("Report '%s' generated for audience %s", title, audience));

        return new ImpactReport(reportId, title, audience, periodEnum, request.locality(), content, Instant.now());
    }

    private String generateReportContent(BuildReportRequest request) {
        StringBuilder content = new StringBuilder();
        content.append("# Impact Report\n\n");
        content.append("## Summary\n");
        content.append("This report presents the impact metrics and outcomes.\n\n");

        List<MetricSnapshot> metrics = snapshotRepository.findByPeriodAndLocalityAndCategory(
                request.period() != null ? request.period().name() : null,
                request.locality(),
                null
        );

        content.append("## Metrics\n");
        metrics.forEach(m -> content.append(String.format("- %s: %.2f\n", m.metricKey(), m.value())));

        List<OutcomeRecord> outcomes = outcomeRepository.findByLocalityAndCategory(request.locality(), null);
        content.append("\n## Outcomes\n");
        outcomes.forEach(o -> content.append(String.format("- %s (%s): %.2f\n", o.outcomeType(), o.status(), o.value())));

        return content.toString();
    }

    public List<ImpactReport> reports(String audience) {
        return reportRepository.findByAudience(audience);
    }

    @Transactional
    public ImpactGoal createGoal(@Valid CreateGoalRequest request) {
        UUID goalId = UUID.randomUUID();
        Period period = request.period() != null ? request.period() : Period.MONTHLY;

        goalRepository.insert(goalId, request.metricKey(), request.targetValue(),
                period.name(), request.locality(), request.dueAt());

        createAuditEntry(UUID.randomUUID(), null, null, "GOAL_CREATED",
                String.format("Goal created for %s with target %.2f", request.metricKey(), request.targetValue()));

        return new ImpactGoal(goalId, request.metricKey(), request.targetValue(), period,
                request.locality(), request.dueAt(), true, Instant.now());
    }

    public List<GoalProgress> goals() {
        return getGoalsProgress();
    }

    private List<GoalProgress> getGoalsProgress() {
        List<ImpactGoal> goals = goalRepository.findActive();
        List<GoalProgress> progress = new ArrayList<>();

        for (ImpactGoal goal : goals) {
            List<MetricSnapshot> snapshots = snapshotRepository.findByPeriodAndLocalityAndCategory(
                    goal.period().name(), goal.locality(), null
            );

            double currentValue = snapshots.stream()
                    .filter(s -> s.metricKey().equals(goal.metricKey()))
                    .mapToDouble(MetricSnapshot::value)
                    .sum();

            double percentComplete = goal.targetValue() > 0 ? (currentValue / goal.targetValue()) * 100.0 : 100.0;
            boolean breached = currentValue >= goal.targetValue();

            progress.add(new GoalProgress(goal, currentValue, percentComplete, breached));
        }

        return progress;
    }

    public List<TrendInsight> insights(Period period) {
        Period targetPeriod = period != null ? period : Period.ALL_TIME;
        List<TrendInsight> insights = new ArrayList<>();
        List<MetricSnapshot> snapshots = snapshotRepository.findByPeriodAndLocalityAndCategory(
                targetPeriod.name(), null, null
        );

        Map<String, List<Double>> metricValues = new HashMap<>();
        snapshots.forEach(s -> metricValues.computeIfAbsent(s.metricKey(), k -> new ArrayList<>()).add(s.value()));

        metricValues.forEach((metricKey, values) -> {
            if (values.size() >= 2) {
                double current = values.get(0);
                double previous = values.get(1);
                double delta = current - previous;
                String message = delta > 0 ? "Trending up" : delta < 0 ? "Trending down" : "Stable";
                insights.add(new TrendInsight(metricKey, current, previous, delta, message));
            } else if (values.size() == 1) {
                double current = values.get(0);
                insights.add(new TrendInsight(metricKey, current, current, 0.0, "Stable"));
            }
        });

        return insights;
    }

    public List<PublishedMetric> alerts() {
        return publishedMetricRepository.findPublished();
    }

    public ImpactSummary summary() {
        long collectedEvents = eventRepository.count();
        long outcomesAchieved = outcomeRepository.countByStatus(OutcomeStatus.ACHIEVED.name());
        long contributions = contributionRepository.count();
        long reports = reportRepository.count();
        long activeGoals = goalRepository.countActive();
        long publishedAlerts = publishedMetricRepository.count();

        return new ImpactSummary(collectedEvents, outcomesAchieved, contributions, reports, activeGoals, publishedAlerts);
    }
}
