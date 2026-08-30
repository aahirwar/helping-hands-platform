package org.helpinghands.impact;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
class ImpactController {
    private final ImpactService service;

    ImpactController(ImpactService service) {
        this.service = service;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "impact-service");
    }

    @PostMapping("/impact/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CollectImpactEventResult collectEvent(@Valid @RequestBody CollectImpactEventRequest request) {
        return service.collectEvent(request);
    }

    @GetMapping("/impact/events")
    List<ImpactEvent> events(@RequestParam(name = "sourceService", required = false) String sourceService,
                             @RequestParam(name = "eventType", required = false) String eventType) {
        return service.listEvents(sourceService, eventType);
    }

    @GetMapping("/impact/metrics/catalog")
    List<MetricCatalogEntry> metricCatalog() {
        return service.metricCatalog();
    }

    @GetMapping("/impact/metrics")
    List<MetricSnapshot> metrics(@RequestParam(name = "period", required = false) Period period,
                                 @RequestParam(name = "locality", required = false) String locality,
                                 @RequestParam(name = "category", required = false) String category) {
        return service.metrics(new DashboardQuery(period, locality, category, 100));
    }

    @PostMapping("/impact/outcomes")
    @ResponseStatus(HttpStatus.CREATED)
    OutcomeRecord recordOutcome(@Valid @RequestBody RecordOutcomeRequest request) {
        return service.recordOutcome(request);
    }

    @GetMapping("/impact/outcomes")
    List<OutcomeRecord> outcomes(@RequestParam(name = "locality", required = false) String locality,
                                 @RequestParam(name = "category", required = false) String category) {
        return service.outcomes(locality, category);
    }

    @PostMapping("/impact/contributions")
    @ResponseStatus(HttpStatus.CREATED)
    ContributionRecord recordContribution(@Valid @RequestBody RecordContributionRequest request) {
        return service.recordContribution(request);
    }

    @GetMapping("/impact/contributions")
    List<ContributionRecord> contributions(@RequestParam(name = "contributorId", required = false) UUID contributorId) {
        return service.contributions(contributorId);
    }

    @GetMapping("/impact/transparency/audit")
    List<AuditEntry> audit(@RequestParam(name = "anomaly", required = false) Boolean anomaly) {
        return service.audit(anomaly);
    }

    @GetMapping("/impact/dashboard")
    DashboardSummary dashboard(@RequestParam(name = "period", required = false) Period period,
                               @RequestParam(name = "locality", required = false) String locality,
                               @RequestParam(name = "category", required = false) String category,
                               @RequestParam(name = "limit", required = false) Integer limit) {
        return service.dashboard(new DashboardQuery(period, locality, category, limit));
    }

    @PostMapping("/impact/reports")
    @ResponseStatus(HttpStatus.CREATED)
    ImpactReport buildReport(@Valid @RequestBody(required = false) BuildReportRequest request) {
        return service.buildReport(request == null ? new BuildReportRequest(null, null, null, null) : request);
    }

    @GetMapping("/impact/reports")
    List<ImpactReport> reports(@RequestParam(name = "audience", required = false) String audience) {
        return service.reports(audience);
    }

    @PostMapping("/impact/goals")
    @ResponseStatus(HttpStatus.CREATED)
    ImpactGoal createGoal(@Valid @RequestBody CreateGoalRequest request) {
        return service.createGoal(request);
    }

    @GetMapping("/impact/goals")
    List<GoalProgress> goals() {
        return service.goals();
    }

    @GetMapping("/impact/insights")
    List<TrendInsight> insights(@RequestParam(name = "period", required = false) Period period) {
        return service.insights(period == null ? Period.ALL_TIME : period);
    }

    @GetMapping("/impact/alerts")
    List<PublishedMetric> alerts() {
        return service.alerts();
    }

    @GetMapping("/impact/summary")
    ImpactSummary summary() {
        return service.summary();
    }
}

