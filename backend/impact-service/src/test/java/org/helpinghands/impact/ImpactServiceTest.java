package org.helpinghands.impact;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.helpinghands.impact.model.CollectImpactEventRequest;
import org.helpinghands.impact.model.CollectImpactEventResult;
import org.helpinghands.impact.model.ContributionRecord;
import org.helpinghands.impact.model.CreateGoalRequest;
import org.helpinghands.impact.model.GoalProgress;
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
import org.helpinghands.impact.model.BuildReportRequest;
import org.helpinghands.impact.repository.AuditRepository;
import org.helpinghands.impact.repository.ContributionRepository;
import org.helpinghands.impact.repository.GoalRepository;
import org.helpinghands.impact.repository.ImpactEventRepository;
import org.helpinghands.impact.repository.MetricCatalogRepository;
import org.helpinghands.impact.repository.MetricSnapshotRepository;
import org.helpinghands.impact.repository.OutcomeRepository;
import org.helpinghands.impact.repository.PublishedMetricRepository;
import org.helpinghands.impact.repository.ReportRepository;
import org.helpinghands.impact.service.ImpactService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImpactServiceTest {

    @Mock
    private ImpactEventRepository eventRepository;
    @Mock
    private MetricCatalogRepository catalogRepository;
    @Mock
    private MetricSnapshotRepository snapshotRepository;
    @Mock
    private OutcomeRepository outcomeRepository;
    @Mock
    private ContributionRepository contributionRepository;
    @Mock
    private AuditRepository auditRepository;
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private GoalRepository goalRepository;
    @Mock
    private PublishedMetricRepository publishedMetricRepository;

    private ObjectMapper objectMapper;
    private ImpactService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new ImpactService(
                eventRepository,
                catalogRepository,
                snapshotRepository,
                outcomeRepository,
                contributionRepository,
                auditRepository,
                reportRepository,
                goalRepository,
                publishedMetricRepository,
                objectMapper
        );
    }

    @Test
    void testCollectEvent_MatchesCatalog_CreatesSnapshots() {
        MetricCatalogEntry entry1 = new MetricCatalogEntry(
                "active_helpers", "Active Helpers", "Desc", "count",
                List.of("MatchGenerated", "HelperCommitted"), true, Instant.now()
        );
        MetricCatalogEntry entry2 = new MetricCatalogEntry(
                "matches_generated", "Matches", "Desc", "count",
                List.of("MatchGenerated"), true, Instant.now()
        );
        when(catalogRepository.findAll()).thenReturn(List.of(entry1, entry2));
        when(goalRepository.findActive()).thenReturn(List.of());

        CollectImpactEventRequest request = new CollectImpactEventRequest(
                "matching-engine",
                "MatchGenerated",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Delhi",
                "volunteer",
                2.0,
                Instant.now(),
                Map.of("matchScore", 0.95)
        );

        CollectImpactEventResult result = service.collectEvent(request);

        assertNotNull(result.eventId());
        assertEquals(2, result.snapshotsCreated());
        assertTrue(result.metricKeys().contains("active_helpers"));
        assertTrue(result.metricKeys().contains("matches_generated"));

        verify(eventRepository).insert(
                eq(result.eventId()),
                eq("matching-engine"),
                eq("MatchGenerated"),
                eq(request.aggregateId()),
                eq(request.actorId()),
                eq("Delhi"),
                eq("volunteer"),
                eq(2.0),
                anyString(),
                any(Instant.class)
        );

        verify(snapshotRepository, times(2)).insert(
                any(UUID.class), anyString(), eq(Period.DAILY.name()), eq("Delhi"), eq("volunteer"), eq(2.0)
        );
    }

    @Test
    void testCollectEvent_GoalBreached_PublishesAlert() {
        MetricCatalogEntry entry = new MetricCatalogEntry(
                "active_helpers", "Active Helpers", "Desc", "count",
                List.of("UserActivated"), true, Instant.now()
        );
        when(catalogRepository.findAll()).thenReturn(List.of(entry));

        ImpactGoal goal = new ImpactGoal(
                UUID.randomUUID(), "active_helpers", 50.0, Period.DAILY, "Delhi", null, true, Instant.now()
        );
        when(goalRepository.findActive()).thenReturn(List.of(goal));

        CollectImpactEventRequest request = new CollectImpactEventRequest(
                "user-service",
                "UserActivated",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Delhi",
                "helper",
                100.0,
                null,
                null
        );

        CollectImpactEventResult result = service.collectEvent(request);
        assertEquals(1, result.snapshotsCreated());

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(publishedMetricRepository).insert(any(UUID.class), eq("GoalBreached"), eq("active_helpers"), payloadCaptor.capture());
        assertTrue(payloadCaptor.getValue().contains("\"metricKey\":\"active_helpers\""));
        assertTrue(payloadCaptor.getValue().contains("\"status\":\"BREACHED\""));
    }

    @Test
    void testRecordOutcome() {
        UUID aggregateId = UUID.randomUUID();
        UUID beneficiaryId = UUID.randomUUID();
        RecordOutcomeRequest request = new RecordOutcomeRequest(
                aggregateId,
                "FoodSuppliesDelivered",
                OutcomeStatus.ACHIEVED,
                beneficiaryId,
                "Delhi",
                "food-relief",
                5.0,
                "https://evidence.example.com/receipt.pdf"
        );

        OutcomeRecord outcome = service.recordOutcome(request);

        assertNotNull(outcome.id());
        assertEquals(aggregateId, outcome.aggregateId());
        assertEquals("FoodSuppliesDelivered", outcome.outcomeType());
        assertEquals(OutcomeStatus.ACHIEVED, outcome.status());
        assertEquals(5.0, outcome.value());

        verify(outcomeRepository).insert(
                eq(outcome.id()),
                eq(aggregateId),
                eq("FoodSuppliesDelivered"),
                eq("ACHIEVED"),
                eq(beneficiaryId),
                eq("Delhi"),
                eq("food-relief"),
                eq(5.0),
                eq("https://evidence.example.com/receipt.pdf")
        );

        verify(auditRepository).insert(any(UUID.class), isNull(), eq(aggregateId), eq("OUTCOME_RECORDED"), anyString(), eq(false));
    }

    @Test
    void testRecordContribution() {
        UUID contributorId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();
        RecordContributionRequest request = new RecordContributionRequest(
                contributorId,
                aggregateId,
                "VolunteerHours",
                "Delhi",
                "medical",
                4.0
        );

        ContributionRecord record = service.recordContribution(request);

        assertNotNull(record.id());
        assertEquals(contributorId, record.contributorId());
        assertEquals(4.0, record.value());

        verify(contributionRepository).insert(
                eq(record.id()), eq(contributorId), eq(aggregateId), eq("VolunteerHours"), eq("Delhi"), eq("medical"), eq(4.0)
        );
        verify(auditRepository).insert(any(UUID.class), eq(contributorId), eq(aggregateId), eq("CONTRIBUTION_RECORDED"), anyString(), eq(false));
    }

    @Test
    void testCreateGoal_HandlesNullPeriodGracefully() {
        CreateGoalRequest request = new CreateGoalRequest("needs_verified", 20.0, null, "Mumbai", null);

        ImpactGoal goal = service.createGoal(request);

        assertNotNull(goal.id());
        assertEquals("needs_verified", goal.metricKey());
        assertEquals(20.0, goal.targetValue());
        assertEquals(Period.MONTHLY, goal.period());

        verify(goalRepository).insert(
                eq(goal.id()), eq("needs_verified"), eq(20.0), eq("MONTHLY"), eq("Mumbai"), isNull()
        );
    }

    @Test
    void testBuildReport() {
        BuildReportRequest request = new BuildReportRequest("Monthly Progress", "NGO", Period.MONTHLY, "Delhi");

        MetricSnapshot snapshot = new MetricSnapshot(UUID.randomUUID(), "requests_fulfilled", Period.MONTHLY, "Delhi", null, 15.0, Instant.now());
        when(snapshotRepository.findByPeriodAndLocalityAndCategory(eq("MONTHLY"), eq("Delhi"), isNull())).thenReturn(List.of(snapshot));

        OutcomeRecord outcome = new OutcomeRecord(UUID.randomUUID(), UUID.randomUUID(), "MedicalTreatment", OutcomeStatus.ACHIEVED, null, "Delhi", null, 1.0, null, Instant.now());
        when(outcomeRepository.findByLocalityAndCategory(eq("Delhi"), isNull())).thenReturn(List.of(outcome));

        ImpactReport report = service.buildReport(request);

        assertNotNull(report.id());
        assertEquals("Monthly Progress", report.title());
        assertEquals("NGO", report.audience());
        assertTrue(report.content().contains("requests_fulfilled: 15.00"));
        assertTrue(report.content().contains("MedicalTreatment (ACHIEVED): 1.00"));

        verify(reportRepository).insert(eq(report.id()), eq("Monthly Progress"), eq("NGO"), eq("MONTHLY"), eq("Delhi"), anyString());
    }

    @Test
    void testGoalsProgress() {
        ImpactGoal goal = new ImpactGoal(UUID.randomUUID(), "active_helpers", 10.0, Period.DAILY, "Delhi", null, true, Instant.now());
        when(goalRepository.findActive()).thenReturn(List.of(goal));

        MetricSnapshot snapshot1 = new MetricSnapshot(UUID.randomUUID(), "active_helpers", Period.DAILY, "Delhi", null, 6.0, Instant.now());
        MetricSnapshot snapshot2 = new MetricSnapshot(UUID.randomUUID(), "active_helpers", Period.DAILY, "Delhi", null, 4.0, Instant.now());
        when(snapshotRepository.findByPeriodAndLocalityAndCategory(eq("DAILY"), eq("Delhi"), isNull())).thenReturn(List.of(snapshot1, snapshot2));

        List<GoalProgress> progressList = service.goals();

        assertEquals(1, progressList.size());
        GoalProgress progress = progressList.get(0);
        assertEquals(10.0, progress.currentValue());
        assertEquals(100.0, progress.percentComplete());
        assertTrue(progress.breached());
    }

    @Test
    void testInsights_Calculation() {
        MetricSnapshot snap1 = new MetricSnapshot(UUID.randomUUID(), "helpers_onboarded", Period.MONTHLY, null, null, 50.0, Instant.now());
        MetricSnapshot snap2 = new MetricSnapshot(UUID.randomUUID(), "helpers_onboarded", Period.MONTHLY, null, null, 30.0, Instant.now());

        MetricSnapshot snap3 = new MetricSnapshot(UUID.randomUUID(), "needs_submitted", Period.MONTHLY, null, null, 10.0, Instant.now());
        MetricSnapshot snap4 = new MetricSnapshot(UUID.randomUUID(), "needs_submitted", Period.MONTHLY, null, null, 25.0, Instant.now());

        MetricSnapshot snap5 = new MetricSnapshot(UUID.randomUUID(), "requests_fulfilled", Period.MONTHLY, null, null, 15.0, Instant.now());

        when(snapshotRepository.findByPeriodAndLocalityAndCategory(eq("MONTHLY"), isNull(), isNull()))
                .thenReturn(List.of(snap1, snap2, snap3, snap4, snap5));

        List<TrendInsight> insights = service.insights(Period.MONTHLY);

        assertEquals(3, insights.size());

        TrendInsight upInsight = insights.stream().filter(i -> i.metricKey().equals("helpers_onboarded")).findFirst().orElseThrow();
        assertEquals(50.0, upInsight.currentValue());
        assertEquals(30.0, upInsight.previousValue());
        assertEquals(20.0, upInsight.delta());
        assertEquals("Trending up", upInsight.message());

        TrendInsight downInsight = insights.stream().filter(i -> i.metricKey().equals("needs_submitted")).findFirst().orElseThrow();
        assertEquals(10.0, downInsight.currentValue());
        assertEquals(25.0, downInsight.previousValue());
        assertEquals(-15.0, downInsight.delta());
        assertEquals("Trending down", downInsight.message());

        TrendInsight singleInsight = insights.stream().filter(i -> i.metricKey().equals("requests_fulfilled")).findFirst().orElseThrow();
        assertEquals(15.0, singleInsight.currentValue());
        assertEquals(0.0, singleInsight.delta());
        assertEquals("Stable", singleInsight.message());
    }

    @Test
    void testSummary() {
        when(eventRepository.count()).thenReturn(150L);
        when(outcomeRepository.countByStatus("ACHIEVED")).thenReturn(40L);
        when(contributionRepository.count()).thenReturn(85L);
        when(reportRepository.count()).thenReturn(12L);
        when(goalRepository.countActive()).thenReturn(5L);
        when(publishedMetricRepository.count()).thenReturn(3L);

        ImpactSummary summary = service.summary();

        assertEquals(150L, summary.collectedEvents());
        assertEquals(40L, summary.outcomesAchieved());
        assertEquals(85L, summary.contributions());
        assertEquals(12L, summary.reports());
        assertEquals(5L, summary.activeGoals());
        assertEquals(3L, summary.publishedAlerts());
    }
}
