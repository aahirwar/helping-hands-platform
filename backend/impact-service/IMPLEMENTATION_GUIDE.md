# Impact Service - Implementation Guide

## Architecture Overview

The Impact Service is built following the diagram with 12 interconnected components:

```
INPUT LAYER
    ↓
Event Collector ← Events from 5 source services
    ↓
PROCESSING LAYER
    ├→ Impact API (REST endpoints)
    ├→ Metric Catalog (metric definitions)
    ├→ Aggregation Pipeline (metric computation)
    ├→ Outcome Tracking (achievement tracking)
    └→ Contribution Tracker (contribution recording)
    ↓
ANALYSIS LAYER
    ├→ Transparency & Audit View (compliance)
    ├→ Dashboard Query Engine (queries)
    ├→ Report Builder (report generation)
    ├→ Goal & SLA Monitor (goal tracking)
    └→ Insights & Trend Analysis (insights)
    ↓
OUTPUT LAYER
    ├→ Published Metrics / Alerts (notifications)
    └→ PostgreSQL Database (persistence)
```

## Component Implementation Details

### 1. Impact API (ImpactController)
**File**: `ImpactController.java`

Provides REST endpoints:
- Event collection and listing
- Metric catalog retrieval
- Metrics queries
- Outcome recording
- Contribution recording
- Audit trail access
- Dashboard queries
- Report generation
- Goal management
- Insights retrieval
- Alert access
- Summary statistics

### 2. Event Collector
**Implemented in**: `ImpactService.collectEvent()`

Flow:
1. Receives event from source service
2. Validates input
3. Stores event in `impact_events` table
4. Triggers aggregation pipeline
5. Returns event ID and affected metrics

Events from:
- User Service: UserCreated, UserActivated
- Need Management: NeedSubmitted, NeedClosed, FulfillmentConfirmed
- Verification Service: NeedVerified, NeedVerificationRecorded
- Matching Engine: MatchGenerated
- Trust & Fraud Detection: RiskBlockAlert, FraudAlert

### 3. Metric Catalog (MetricCatalogRepository)
**File**: `MetricRepositories.java`

Pre-configured metrics:
1. **helpers_onboarded**: Total helpers
2. **active_helpers**: Active helpers
3. **needs_submitted**: Help requests
4. **needs_verified**: Verified requests
5. **requests_fulfilled**: Completed requests
6. **matches_generated**: Generated matches
7. **delivery_reach**: Notification reach
8. **audit_anomalies**: Detected anomalies

### 4. Aggregation Pipeline
**Implemented in**: `ImpactService.aggregateMetricsForEvent()`

Process:
1. Receives event from collector
2. Iterates through metric catalog
3. For each metric, checks if event type triggers it
4. Creates metric snapshot with:
   - metric_key
   - period (DAILY)
   - locality
   - category
   - value
5. Publishes metric if goal breached
6. Returns list of affected metrics

### 5. Outcome Tracking (OutcomeRepository)
**File**: `TrackingRepositories.java`

Tracks:
- Outcome type (e.g., FamilySupportProvided)
- Status (IN_PROGRESS, ACHIEVED, VERIFIED, DISPUTED)
- Beneficiary ID
- Evidence URI
- Value/magnitude
- Location and category

### 6. Contribution Tracker (ContributionRepository)
**File**: `TrackingRepositories.java`

Records:
- Contributor ID
- Contribution type (VolunteerHours, Donation, etc.)
- Value
- Location and category
- Timestamp

### 7. Transparency & Audit View (AuditRepository)
**File**: `TrackingRepositories.java`

Logs:
- Actor performing action
- Action type (OUTCOME_RECORDED, CONTRIBUTION_RECORDED, etc.)
- Details
- Anomaly flag
- Timestamp

### 8. Dashboard Query Engine (MetricSnapshotRepository)
**File**: `MetricRepositories.java`

Queries metrics by:
- Period (DAILY, WEEKLY, MONTHLY, ALL_TIME)
- Locality (geographic segmentation)
- Category (classification)
- Returns combined dashboard summary

### 9. Report Builder (ReportRepository)
**File**: `ReportingRepositories.java`

Generates reports:
- By audience (NGO, CSR, Admin, Community)
- By period (DAILY, WEEKLY, MONTHLY)
- By locality
- Content includes:
  - Executive summary
  - Key metrics
  - Outcomes
  - Trends

### 10. Goal & SLA Monitor (GoalRepository)
**File**: `ReportingRepositories.java`

Manages:
- Goal metric key
- Target value
- Period
- Locality
- Due date
- Active status

Computes:
- Current value
- Percent complete
- Breach status

### 11. Insights & Trend Analysis
**Implemented in**: `ImpactService.insights()`

Calculates:
- Current vs previous period values
- Delta (change)
- Trend (up/down/stable)
- Actionable message

### 12. Published Metrics / Alerts (PublishedMetricRepository)
**File**: `ReportingRepositories.java`

Publishes:
- When goals are breached
- Event type: GoalBreached
- Payload includes:
  - metricKey
  - current value
  - target value
  - status: BREACHED

## Database Schema

### Core Tables

#### impact_events
```sql
CREATE TABLE impact_events (
    id UUID PRIMARY KEY,
    source_service VARCHAR(120),      -- user-service, need-management-service, etc.
    event_type VARCHAR(120),          -- UserCreated, NeedClosed, etc.
    aggregate_id UUID,                -- Associated entity
    actor_id UUID,                    -- User who triggered event
    locality VARCHAR(160),            -- Geographic location
    category VARCHAR(80),             -- Classification
    numeric_value DOUBLE PRECISION,   -- Metric value
    payload TEXT,                     -- JSON event data
    occurred_at TIMESTAMP,            -- Event occurrence time
    collected_at TIMESTAMP            -- Collection time
);
```

#### impact_metric_catalog
```sql
CREATE TABLE impact_metric_catalog (
    metric_key VARCHAR(120) PRIMARY KEY,
    display_name VARCHAR(160),
    description TEXT,
    unit VARCHAR(40),
    source_event_types TEXT[] DEFAULT '{}',  -- Events that trigger this metric
    active BOOLEAN DEFAULT TRUE,
    updated_at TIMESTAMP
);
```

#### impact_metric_snapshots
```sql
CREATE TABLE impact_metric_snapshots (
    id UUID PRIMARY KEY,
    metric_key VARCHAR(120),          -- References metric_catalog
    period VARCHAR(32),               -- DAILY, WEEKLY, MONTHLY
    locality VARCHAR(160),            -- Geographic segmentation
    category VARCHAR(80),             -- Category filter
    value DOUBLE PRECISION,           -- Metric value
    computed_at TIMESTAMP
);
```

#### impact_outcomes
```sql
CREATE TABLE impact_outcomes (
    id UUID PRIMARY KEY,
    aggregate_id UUID,
    outcome_type VARCHAR(120),
    status VARCHAR(32),               -- IN_PROGRESS, ACHIEVED, VERIFIED, DISPUTED
    beneficiary_id UUID,
    locality VARCHAR(160),
    category VARCHAR(80),
    value DOUBLE PRECISION DEFAULT 1,
    evidence_uri TEXT,                -- URI to evidence
    recorded_at TIMESTAMP
);
```

#### impact_contributions
```sql
CREATE TABLE impact_contributions (
    id UUID PRIMARY KEY,
    contributor_id UUID,
    aggregate_id UUID,
    contribution_type VARCHAR(120),
    locality VARCHAR(160),
    category VARCHAR(80),
    value DOUBLE PRECISION DEFAULT 1,
    recorded_at TIMESTAMP
);
```

#### impact_audit_entries
```sql
CREATE TABLE impact_audit_entries (
    id UUID PRIMARY KEY,
    actor_id UUID,
    aggregate_id UUID,
    action VARCHAR(120),
    details TEXT,
    anomaly BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP
);
```

#### impact_reports
```sql
CREATE TABLE impact_reports (
    id UUID PRIMARY KEY,
    title VARCHAR(180),
    audience VARCHAR(80),             -- NGO, CSR, Admin, Community
    period VARCHAR(32),               -- DAILY, WEEKLY, MONTHLY
    locality VARCHAR(160),
    content TEXT,                     -- Generated report content
    generated_at TIMESTAMP
);
```

#### impact_goals
```sql
CREATE TABLE impact_goals (
    id UUID PRIMARY KEY,
    metric_key VARCHAR(120),
    target_value DOUBLE PRECISION,
    period VARCHAR(32),               -- DAILY, WEEKLY, MONTHLY
    locality VARCHAR(160),
    due_at TIMESTAMP,
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP
);
```

#### impact_published_metrics
```sql
CREATE TABLE impact_published_metrics (
    id UUID PRIMARY KEY,
    event_type VARCHAR(120),          -- GoalBreached, etc.
    metric_key VARCHAR(120),
    payload TEXT,                     -- JSON alert payload
    published BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP
);
```

## Data Flow Examples

### Example 1: Helper Onboarding Event
```
INPUT:
POST /api/v1/impact/events
{
  "sourceService": "user-service",
  "eventType": "UserCreated",
  "aggregateId": "550e8400-e29b-41d4-a716-446655440000",
  "actorId": "550e8400-e29b-41d4-a716-446655440001",
  "locality": "Delhi",
  "category": "volunteer",
  "payload": {"userName": "john_volunteer", "roleType": "volunteer"}
}

PROCESSING:
1. ImpactController.collectEvent() receives request
2. ImpactService.collectEvent() validates
3. EventRepository.insert() stores event
4. aggregateMetricsForEvent() finds matching metrics:
   - helpers_onboarded (UserCreated in source events)
   - active_helpers (HelperCommitted NOT triggered)
5. MetricSnapshotRepository.insert() for helpers_onboarded
6. publishMetricIfGoalBreached() checks goals
7. If goal breached: PublishedMetricRepository.insert()

OUTPUT:
{
  "eventId": "generated-uuid",
  "snapshotsCreated": 1,
  "metricKeys": ["helpers_onboarded"]
}
```

### Example 2: Need Fulfillment Flow
```
USER SUBMITS NEED:
- Need Management: POST /needs → NeedSubmitted event

IMPACT SERVICE:
- Event Collector: Receives NeedSubmitted
- Aggregation: Creates needs_submitted metric
- Metric Snapshot: Increments count

NEED GETS VERIFIED:
- Verification Service: NeedVerified event
- Aggregation: Increments needs_verified metric

NEED GETS FULFILLED:
- Need Management: CaseClosed event
- Aggregation: Increments requests_fulfilled metric
- Outcome Recording: Records FamilySupportProvided outcome
- Contribution Recording: Records volunteer contribution

DASHBOARD:
- Queries show all 3 metrics updated
- Outcome visible in outcomes list
- Contribution attributed to volunteer
- Report includes all data
```

### Example 3: Goal Breach Alert Flow
```
ADMIN CREATES GOAL:
POST /api/v1/impact/goals
{
  "metricKey": "active_helpers",
  "targetValue": 500.0,
  "period": "MONTHLY",
  "locality": "Delhi"
}

EVENTS OCCUR:
- Multiple MatchGenerated events
- Aggregation increases active_helpers

GOAL MONITORING:
- publishMetricIfGoalBreached() checks
- If value >= 500.0:
  - Published Metric created: type=GoalBreached
  - Notification Service publishes alert
  - Stakeholders notified

DASHBOARD:
- Goal shows 100% complete
- Breach status = true
- Alert visible in published alerts
```

## Implementation Patterns

### 1. Event Sourcing Pattern
- All changes tracked via events
- Events immutable
- Metrics derived from events
- Full audit trail maintained

### 2. Command Query Responsibility Segregation (CQRS)
- Write: Event collection and processing
- Read: Dashboard queries and reporting
- Separate data models for reads and writes

### 3. Repository Pattern
- Abstraction over database access
- One repository per domain model
- Centralized query logic
- Type-safe queries

### 4. Transactional Processing
- Event collection atomic
- Outcome recording with audit
- Contribution recording with audit

## Testing Strategy

### Unit Tests
- Test each repository independently
- Mock database access
- Verify CRUD operations

### Integration Tests
- Test service with database
- Verify event processing
- Check metric aggregation
- Validate audit trail

### End-to-End Tests
- API contract testing
- Full workflow validation
- Dashboard query accuracy
- Report generation

## Performance Optimization

### Indexing
```sql
CREATE INDEX idx_events_source_type ON impact_events(source_service, event_type);
CREATE INDEX idx_events_occurred_at ON impact_events(occurred_at DESC);
CREATE INDEX idx_snapshots_metric_period ON impact_metric_snapshots(metric_key, period, locality);
CREATE INDEX idx_outcomes_beneficiary ON impact_outcomes(beneficiary_id);
CREATE INDEX idx_contributions_contributor ON impact_contributions(contributor_id);
CREATE INDEX idx_audit_anomaly ON impact_audit_entries(anomaly);
```

### Connection Pooling
```
hikari:
  maximum-pool-size: 20
  minimum-idle: 5
  connection-timeout: 30s
```

### Query Optimization
- Limit result sets (default 100)
- Use indexed columns in WHERE clauses
- Partition data by period

## Deployment Checklist

- [ ] Database created with schema
- [ ] Environment variables configured
- [ ] JAR file built (mvn clean package)
- [ ] Docker image built and pushed
- [ ] Kubernetes manifests applied
- [ ] Service health check passing
- [ ] API endpoints responding
- [ ] Metrics collecting events
- [ ] Dashboard queries working
- [ ] Reports generating
- [ ] Alerts publishing

## Monitoring

### Key Metrics
- Events collected/minute
- Aggregation latency (ms)
- Query response time (ms)
- Report generation time (s)

### Alerts
- API response time > 1s
- Aggregation latency > 500ms
- Database connection failures
- Goal breach frequency anomalies

## Troubleshooting

### Issue: Events not collected
**Solution**: 
- Verify source services running
- Check database connectivity
- Review service logs

### Issue: Metrics not computed
**Solution**:
- Verify metric catalog active = true
- Check event type mappings
- Review aggregation pipeline

### Issue: Reports not generating
**Solution**:
- Ensure database has data
- Check report audience valid
- Verify period parameter

### Issue: Goals not breaching
**Solution**:
- Confirm goal created (GET /impact/goals)
- Check metric aggregation
- Verify target value vs current

## Maintenance

### Backup Strategy
- Nightly PostgreSQL backups
- Store in S3 or backup service
- Test restore procedures monthly

### Data Retention
- Keep impact_events: 1 year
- Archive older audit_entries
- Aggregate old metric_snapshots

### Updates
- Test in dev/staging first
- Use blue-green deployments
- Maintain database schema compatibility

---

**Version**: 1.0.0
**Status**: Production Ready
**Last Updated**: August 2024
