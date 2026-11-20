package org.helpinghands.impact.controller;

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
import org.helpinghands.impact.model.Period;
import org.helpinghands.impact.model.PublishedMetric;
import org.helpinghands.impact.model.RecordContributionRequest;
import org.helpinghands.impact.model.RecordOutcomeRequest;
import org.helpinghands.impact.model.TrendInsight;
import org.helpinghands.impact.service.ImpactService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
public class ImpactController {
    private final ImpactService service;

    public ImpactController(ImpactService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "impact-service");
    }

    @PostMapping("/impact/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CollectImpactEventResult collectEvent(@Valid @RequestBody CollectImpactEventRequest request) {
        return service.collectEvent(request);
    }

    @GetMapping("/impact/events")
    public List<ImpactEvent> events(@RequestParam(name = "sourceService", required = false) String sourceService,
                                    @RequestParam(name = "eventType", required = false) String eventType) {
        return service.listEvents(sourceService, eventType);
    }

    @GetMapping("/impact/metrics/catalog")
    public List<MetricCatalogEntry> metricCatalog() {
        return service.metricCatalog();
    }

    @GetMapping("/impact/metrics")
    public List<MetricSnapshot> metrics(@RequestParam(name = "period", required = false) Period period,
                                        @RequestParam(name = "locality", required = false) String locality,
                                        @RequestParam(name = "category", required = false) String category) {
        return service.metrics(new DashboardQuery(period, locality, category, 100));
    }

    @PostMapping("/impact/outcomes")
    @ResponseStatus(HttpStatus.CREATED)
    public OutcomeRecord recordOutcome(@Valid @RequestBody RecordOutcomeRequest request) {
        return service.recordOutcome(request);
    }

    @GetMapping("/impact/outcomes")
    public List<OutcomeRecord> outcomes(@RequestParam(name = "locality", required = false) String locality,
                                        @RequestParam(name = "category", required = false) String category) {
        return service.outcomes(locality, category);
    }

    @PostMapping("/impact/contributions")
    @ResponseStatus(HttpStatus.CREATED)
    public ContributionRecord recordContribution(@Valid @RequestBody RecordContributionRequest request) {
        return service.recordContribution(request);
    }

    @GetMapping("/impact/contributions")
    public List<ContributionRecord> contributions(@RequestParam(name = "contributorId", required = false) UUID contributorId) {
        return service.contributions(contributorId);
    }

    @GetMapping("/impact/transparency/audit")
    public List<AuditEntry> audit(@RequestParam(name = "anomaly", required = false) Boolean anomaly) {
        return service.audit(anomaly);
    }

    @GetMapping("/impact/dashboard")
    public DashboardSummary dashboard(@RequestParam(name = "period", required = false) Period period,
                                      @RequestParam(name = "locality", required = false) String locality,
                                      @RequestParam(name = "category", required = false) String category,
                                      @RequestParam(name = "limit", required = false) Integer limit) {
        return service.dashboard(new DashboardQuery(period, locality, category, limit));
    }

    @PostMapping("/impact/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ImpactReport buildReport(@Valid @RequestBody(required = false) BuildReportRequest request) {
        return service.buildReport(request == null ? new BuildReportRequest(null, null, null, null) : request);
    }

    @GetMapping("/impact/reports")
    public List<ImpactReport> reports(@RequestParam(name = "audience", required = false) String audience) {
        return service.reports(audience);
    }

    @PostMapping("/impact/goals")
    @ResponseStatus(HttpStatus.CREATED)
    public ImpactGoal createGoal(@Valid @RequestBody CreateGoalRequest request) {
        return service.createGoal(request);
    }

    @GetMapping("/impact/goals")
    public List<GoalProgress> goals() {
        return service.goals();
    }

    @GetMapping("/impact/insights")
    public List<TrendInsight> insights(@RequestParam(name = "period", required = false) Period period) {
        return service.insights(period == null ? Period.ALL_TIME : period);
    }

    @GetMapping("/impact/alerts")
    public List<PublishedMetric> alerts() {
        return service.alerts();
    }

    @GetMapping("/impact/summary")
    public ImpactSummary summary() {
        return service.summary();
    }
}
