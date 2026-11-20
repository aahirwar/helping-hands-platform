package org.helpinghands.impact;

import org.helpinghands.impact.model.AuditEntry;
import org.helpinghands.impact.model.ContributionRecord;
import org.helpinghands.impact.model.ImpactEvent;
import org.helpinghands.impact.model.ImpactGoal;
import org.helpinghands.impact.model.ImpactReport;
import org.helpinghands.impact.model.MetricCatalogEntry;
import org.helpinghands.impact.model.MetricSnapshot;
import org.helpinghands.impact.model.OutcomeRecord;
import org.helpinghands.impact.model.OutcomeStatus;
import org.helpinghands.impact.model.Period;
import org.helpinghands.impact.model.PublishedMetric;
import org.helpinghands.impact.repository.AuditRepository;
import org.helpinghands.impact.repository.ContributionRepository;
import org.helpinghands.impact.repository.GoalRepository;
import org.helpinghands.impact.repository.ImpactEventRepository;
import org.helpinghands.impact.repository.MetricCatalogRepository;
import org.helpinghands.impact.repository.MetricSnapshotRepository;
import org.helpinghands.impact.repository.OutcomeRepository;
import org.helpinghands.impact.repository.PublishedMetricRepository;
import org.helpinghands.impact.repository.ReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ImpactRepositoriesIntegrationTest {

    @Autowired
    private ImpactEventRepository eventRepository;

    @Autowired
    private MetricCatalogRepository catalogRepository;

    @Autowired
    private MetricSnapshotRepository snapshotRepository;

    @Autowired
    private OutcomeRepository outcomeRepository;

    @Autowired
    private ContributionRepository contributionRepository;

    @Autowired
    private AuditRepository auditRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private PublishedMetricRepository publishedMetricRepository;

    @Test
    void testMetricCatalogInitialSeed() {
        List<MetricCatalogEntry> entries = catalogRepository.findAll();
        assertNotNull(entries);
        assertFalse(entries.isEmpty());

        MetricCatalogEntry entry = catalogRepository.findByMetricKey("helpers_onboarded");
        assertNotNull(entry);
        assertEquals("Helpers Onboarded", entry.displayName());
        assertTrue(entry.sourceEventTypes().contains("UserCreated"));
    }

    @Test
    void testImpactEventRepository() {
        long initialCount = eventRepository.count();
        UUID id = UUID.randomUUID();
        UUID aggId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        eventRepository.insert(
                id, "user-service", "UserCreated", aggId, actorId,
                "Delhi", "volunteer", 1.0, "{\"test\": true}", Instant.now()
        );

        assertEquals(initialCount + 1, eventRepository.count());

        List<ImpactEvent> events = eventRepository.findBySourceServiceAndEventType("user-service", "UserCreated");
        assertFalse(events.isEmpty());
        ImpactEvent found = events.stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertEquals("Delhi", found.locality());
        assertEquals("volunteer", found.category());
        assertEquals(1.0, found.numericValue());
        assertNotNull(found.occurredAt());
        assertNotNull(found.collectedAt());
    }

    @Test
    void testMetricSnapshotRepository() {
        UUID id = UUID.randomUUID();
        snapshotRepository.insert(id, "helpers_onboarded", "DAILY", "Delhi", "volunteer", 5.0);

        List<MetricSnapshot> snapshots = snapshotRepository.findByPeriodAndLocalityAndCategory("DAILY", "Delhi", "volunteer", 10);
        assertFalse(snapshots.isEmpty());
        MetricSnapshot found = snapshots.stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertEquals(5.0, found.value());
        assertEquals(Period.DAILY, found.period());
        assertNotNull(found.computedAt());
    }

    @Test
    void testOutcomeRepository() {
        UUID id = UUID.randomUUID();
        UUID aggId = UUID.randomUUID();
        UUID benId = UUID.randomUUID();

        outcomeRepository.insert(id, aggId, "FoodSupport", "ACHIEVED", benId, "Mumbai", "relief", 2.0, "http://evidence.pdf");

        List<OutcomeRecord> list = outcomeRepository.findByLocalityAndCategory("Mumbai", "relief");
        assertFalse(list.isEmpty());
        OutcomeRecord found = list.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertEquals(OutcomeStatus.ACHIEVED, found.status());
        assertEquals(aggId, found.aggregateId());
        assertEquals(benId, found.beneficiaryId());

        assertTrue(outcomeRepository.countByStatus("ACHIEVED") >= 1);
    }

    @Test
    void testContributionRepository() {
        UUID id = UUID.randomUUID();
        UUID contributorId = UUID.randomUUID();
        UUID aggId = UUID.randomUUID();

        contributionRepository.insert(id, contributorId, aggId, "Hours", "Delhi", "education", 10.0);

        List<ContributionRecord> byContributor = contributionRepository.findByContributorId(contributorId);
        assertFalse(byContributor.isEmpty());
        assertEquals(contributorId, byContributor.get(0).contributorId());

        assertTrue(contributionRepository.count() >= 1);
    }

    @Test
    void testAuditRepository() {
        UUID id = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID aggId = UUID.randomUUID();

        auditRepository.insert(id, actorId, aggId, "ACTION_TEST", "Audit log details", true);

        List<AuditEntry> anomalies = auditRepository.findByAnomaly(true);
        assertFalse(anomalies.isEmpty());
        AuditEntry found = anomalies.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertTrue(found.anomaly());
        assertTrue(auditRepository.countAnomalies() >= 1);
    }

    @Test
    void testReportRepository() {
        UUID id = UUID.randomUUID();
        reportRepository.insert(id, "Annual Report", "CSR", "MONTHLY", "Delhi", "# Impact 2024");

        List<ImpactReport> reports = reportRepository.findByAudience("CSR");
        assertFalse(reports.isEmpty());
        ImpactReport found = reports.stream().filter(r -> r.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertEquals("Annual Report", found.title());
        assertEquals(Period.MONTHLY, found.period());
        assertTrue(reportRepository.count() >= 1);
    }

    @Test
    void testGoalRepository() {
        UUID id = UUID.randomUUID();
        goalRepository.insert(id, "helpers_onboarded", 50.0, "MONTHLY", "Delhi", Instant.now().plusSeconds(3600));

        List<ImpactGoal> goals = goalRepository.findActive();
        assertFalse(goals.isEmpty());
        ImpactGoal found = goals.stream().filter(g -> g.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertEquals(50.0, found.targetValue());
        assertTrue(found.active());
        assertTrue(goalRepository.countActive() >= 1);
    }

    @Test
    void testPublishedMetricRepository() {
        UUID id = UUID.randomUUID();
        publishedMetricRepository.insert(id, "GoalBreached", "helpers_onboarded", "{\"status\":\"BREACHED\"}");

        List<PublishedMetric> alerts = publishedMetricRepository.findPublished();
        assertFalse(alerts.isEmpty());
        PublishedMetric found = alerts.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
        assertNotNull(found);
        assertTrue(found.published());
        assertTrue(publishedMetricRepository.count() >= 1);
    }
}
