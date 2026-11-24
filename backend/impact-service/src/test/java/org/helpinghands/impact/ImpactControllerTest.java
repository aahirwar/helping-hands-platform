package org.helpinghands.impact;

import tools.jackson.databind.ObjectMapper;
import org.helpinghands.impact.controller.ImpactController;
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
import org.helpinghands.impact.service.ImpactService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ImpactController.class)
class ImpactControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ImpactService service;

    @Test
    void testHealth() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("impact-service"));
    }

    @Test
    void testCollectEvent_Success() throws Exception {
        CollectImpactEventRequest request = new CollectImpactEventRequest(
                "user-service",
                "UserCreated",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Delhi",
                "volunteer",
                1.0,
                Instant.now(),
                Map.of("name", "Jane")
        );

        UUID eventId = UUID.randomUUID();
        when(service.collectEvent(any(CollectImpactEventRequest.class)))
                .thenReturn(new CollectImpactEventResult(eventId, 2, List.of("helpers_onboarded", "active_helpers")));

        mockMvc.perform(post("/api/v1/impact/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.snapshotsCreated").value(2))
                .andExpect(jsonPath("$.metricKeys[0]").value("helpers_onboarded"));
    }

    @Test
    void testCollectEvent_ValidationError() throws Exception {
        // Missing sourceService and eventType
        String invalidJson = "{\"locality\": \"Delhi\"}";

        mockMvc.perform(post("/api/v1/impact/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid impact request"));
    }

    @Test
    void testListEvents() throws Exception {
        UUID eventId = UUID.randomUUID();
        ImpactEvent event = new ImpactEvent(
                eventId, "user-service", "UserCreated", UUID.randomUUID(), UUID.randomUUID(),
                "Delhi", "volunteer", 1.0, "{}", Instant.now(), Instant.now()
        );
        when(service.listEvents("user-service", "UserCreated")).thenReturn(List.of(event));

        mockMvc.perform(get("/api/v1/impact/events")
                        .param("sourceService", "user-service")
                        .param("eventType", "UserCreated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$[0].sourceService").value("user-service"));
    }

    @Test
    void testMetricCatalog() throws Exception {
        MetricCatalogEntry entry = new MetricCatalogEntry(
                "active_helpers", "Active Helpers", "Desc", "count", List.of("MatchGenerated"), true, Instant.now()
        );
        when(service.metricCatalog()).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/v1/impact/metrics/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].metricKey").value("active_helpers"));
    }

    @Test
    void testMetrics() throws Exception {
        MetricSnapshot snapshot = new MetricSnapshot(
                UUID.randomUUID(), "active_helpers", Period.DAILY, "Delhi", "volunteer", 42.0, Instant.now()
        );
        when(service.metrics(any(DashboardQuery.class))).thenReturn(List.of(snapshot));

        mockMvc.perform(get("/api/v1/impact/metrics")
                        .param("period", "DAILY")
                        .param("locality", "Delhi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].metricKey").value("active_helpers"))
                .andExpect(jsonPath("$[0].value").value(42.0));
    }

    @Test
    void testRecordOutcome() throws Exception {
        UUID outcomeId = UUID.randomUUID();
        UUID aggId = UUID.randomUUID();
        RecordOutcomeRequest request = new RecordOutcomeRequest(
                aggId, "FamilySupportProvided", OutcomeStatus.ACHIEVED, UUID.randomUUID(),
                "Delhi", "food", 1.0, "http://evidence.pdf"
        );
        OutcomeRecord record = new OutcomeRecord(
                outcomeId, aggId, "FamilySupportProvided", OutcomeStatus.ACHIEVED, request.beneficiaryId(),
                "Delhi", "food", 1.0, "http://evidence.pdf", Instant.now()
        );
        when(service.recordOutcome(any(RecordOutcomeRequest.class))).thenReturn(record);

        mockMvc.perform(post("/api/v1/impact/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(outcomeId.toString()))
                .andExpect(jsonPath("$.outcomeType").value("FamilySupportProvided"));
    }

    @Test
    void testRecordContribution() throws Exception {
        UUID contribId = UUID.randomUUID();
        UUID contributorId = UUID.randomUUID();
        RecordContributionRequest request = new RecordContributionRequest(
                contributorId, UUID.randomUUID(), "VolunteerHours", "Delhi", "education", 5.0
        );
        ContributionRecord record = new ContributionRecord(
                contribId, contributorId, request.aggregateId(), "VolunteerHours", "Delhi", "education", 5.0, Instant.now()
        );
        when(service.recordContribution(any(RecordContributionRequest.class))).thenReturn(record);

        mockMvc.perform(post("/api/v1/impact/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(contribId.toString()))
                .andExpect(jsonPath("$.contributionType").value("VolunteerHours"));
    }

    @Test
    void testGetAudit() throws Exception {
        AuditEntry entry = new AuditEntry(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "ACTION", "details", false, Instant.now());
        when(service.audit(true)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/v1/impact/transparency/audit").param("anomaly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("ACTION"));
    }

    @Test
    void testDashboard() throws Exception {
        DashboardSummary summary = new DashboardSummary(List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        when(service.dashboard(any(DashboardQuery.class))).thenReturn(summary);

        mockMvc.perform(get("/api/v1/impact/dashboard")
                        .param("period", "MONTHLY")
                        .param("locality", "Delhi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics").isArray());
    }

    @Test
    void testBuildReport() throws Exception {
        BuildReportRequest request = new BuildReportRequest("Impact 2024", "CSR", Period.MONTHLY, "Delhi");
        ImpactReport report = new ImpactReport(UUID.randomUUID(), "Impact 2024", "CSR", Period.MONTHLY, "Delhi", "# Report", Instant.now());
        when(service.buildReport(any(BuildReportRequest.class))).thenReturn(report);

        mockMvc.perform(post("/api/v1/impact/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Impact 2024"));
    }

    @Test
    void testCreateGoal() throws Exception {
        CreateGoalRequest request = new CreateGoalRequest("active_helpers", 100.0, Period.MONTHLY, "Delhi", null);
        ImpactGoal goal = new ImpactGoal(UUID.randomUUID(), "active_helpers", 100.0, Period.MONTHLY, "Delhi", null, true, Instant.now());
        when(service.createGoal(any(CreateGoalRequest.class))).thenReturn(goal);

        mockMvc.perform(post("/api/v1/impact/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metricKey").value("active_helpers"))
                .andExpect(jsonPath("$.targetValue").value(100.0));
    }

    @Test
    void testGetGoals() throws Exception {
        ImpactGoal goal = new ImpactGoal(UUID.randomUUID(), "active_helpers", 100.0, Period.MONTHLY, "Delhi", null, true, Instant.now());
        GoalProgress progress = new GoalProgress(goal, 42.0, 42.0, false);
        when(service.goals()).thenReturn(List.of(progress));

        mockMvc.perform(get("/api/v1/impact/goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currentValue").value(42.0));
    }

    @Test
    void testGetInsights() throws Exception {
        TrendInsight insight = new TrendInsight("active_helpers", 42.0, 38.0, 4.0, "Trending up");
        when(service.insights(Period.MONTHLY)).thenReturn(List.of(insight));

        mockMvc.perform(get("/api/v1/impact/insights").param("period", "MONTHLY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].metricKey").value("active_helpers"))
                .andExpect(jsonPath("$[0].delta").value(4.0));
    }

    @Test
    void testGetAlerts() throws Exception {
        PublishedMetric alert = new PublishedMetric(UUID.randomUUID(), "GoalBreached", "active_helpers", "{}", true, Instant.now());
        when(service.alerts()).thenReturn(List.of(alert));

        mockMvc.perform(get("/api/v1/impact/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("GoalBreached"));
    }

    @Test
    void testGetSummary() throws Exception {
        ImpactSummary summary = new ImpactSummary(10, 5, 8, 2, 1, 0);
        when(service.summary()).thenReturn(summary);

        mockMvc.perform(get("/api/v1/impact/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collectedEvents").value(10))
                .andExpect(jsonPath("$.outcomesAchieved").value(5));
    }
}
