# Impact Service - Quick Start Guide

## 5-Minute Setup

### Prerequisites
```bash
# Check Java version (need 17+)
java -version

# Check Maven
mvn -version

# PostgreSQL running on localhost:5432
```

### Step 1: Build the Service
```bash
cd /Users/aahirwar/Documents/Projects/helping-hands-platform

mvn clean package -pl backend/impact-service -Dmaven.compiler.release=17 -DskipTests -q
```

### Step 2: Create Database
```bash
# Connect to PostgreSQL
psql -U postgres -d helping_hands

# Schema will be created automatically on first run
```

### Step 3: Set Environment Variables
```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/helping_hands
export DATABASE_USERNAME=postgres
export DATABASE_PASSWORD=admin
export PORT=8189
```

### Step 4: Run the Service
```bash
java -jar backend/impact-service/target/impact-service-0.1.0-SNAPSHOT.jar
```

### Step 5: Verify Service is Running
```bash
curl http://localhost:8189/api/v1/health
# Response: {"status":"UP","service":"impact-service"}
```

## Testing the API

### 1. Collect an Event
```bash
curl -X POST http://localhost:8189/api/v1/impact/events \
  -H "Content-Type: application/json" \
  -d '{
    "sourceService": "user-service",
    "eventType": "UserCreated",
    "aggregateId": "550e8400-e29b-41d4-a716-446655440000",
    "actorId": "550e8400-e29b-41d4-a716-446655440001",
    "locality": "Delhi",
    "category": "volunteer",
    "numericValue": 1.0,
    "payload": {
      "userName": "test_user",
      "roleType": "volunteer"
    }
  }'
```

### 2. Get Metrics
```bash
curl http://localhost:8189/api/v1/impact/metrics/catalog
```

### 3. Query Dashboard
```bash
curl "http://localhost:8189/api/v1/impact/dashboard?period=DAILY"
```

### 4. Create a Goal
```bash
curl -X POST http://localhost:8189/api/v1/impact/goals \
  -H "Content-Type: application/json" \
  -d '{
    "metricKey": "helpers_onboarded",
    "targetValue": 100.0,
    "period": "MONTHLY",
    "locality": "Delhi",
    "dueAt": "2024-09-30T23:59:59Z"
  }'
```

### 5. Get Goal Progress
```bash
curl http://localhost:8189/api/v1/impact/goals
```

### 6. Record an Outcome
```bash
curl -X POST http://localhost:8189/api/v1/impact/outcomes \
  -H "Content-Type: application/json" \
  -d '{
    "aggregateId": "550e8400-e29b-41d4-a716-446655440000",
    "outcomeType": "FamilySupportProvided",
    "status": "ACHIEVED",
    "beneficiaryId": "750e8400-e29b-41d4-a716-446655440000",
    "locality": "Delhi",
    "category": "food-assistance",
    "value": 1.0,
    "evidenceUri": "s3://evidence/outcome-123.pdf"
  }'
```

### 7. Generate Report
```bash
curl -X POST http://localhost:8189/api/v1/impact/reports \
  -H "Content-Type: application/json" \
  -d '{
    "title": "August 2024 Report",
    "audience": "NGO",
    "period": "MONTHLY",
    "locality": "Delhi"
  }'
```

### 8. Get Report Summary
```bash
curl http://localhost:8189/api/v1/impact/summary
```

## File Structure

```
backend/impact-service/
├── src/
│   ├── main/
│   │   ├── java/org/helpinghands/impact/
│   │   │   ├── ImpactServiceApplication.java      # Spring Boot app
│   │   │   ├── ImpactController.java              # REST endpoints
│   │   │   ├── ImpactService.java                 # Business logic
│   │   │   ├── Domain.java                        # Data classes
│   │   │   ├── ImpactEventRepository.java         # Event persistence
│   │   │   ├── MetricRepositories.java            # Metric persistence
│   │   │   ├── TrackingRepositories.java          # Outcome/Contribution
│   │   │   ├── ReportingRepositories.java         # Reports/Goals
│   │   │   └── ApiExceptionHandler.java           # Error handling
│   │   └── resources/
│   │       ├── schema.sql                         # Database schema
│   │       └── application.yml                    # Spring config
│   └── test/                                      # Test files
├── pom.xml                                        # Maven config
├── Dockerfile                                     # Docker build
├── k8s-deployment.yaml                           # Kubernetes config
├── README.md                                      # Overview
├── API_DOCUMENTATION.md                          # API specs
├── IMPLEMENTATION_GUIDE.md                       # Detailed guide
└── service.yaml                                  # Service manifest
```

## Component Mapping

| Component | Java Class | Repository |
|-----------|-----------|-----------|
| Impact API | ImpactController | - |
| Event Collector | ImpactService.collectEvent() | ImpactEventRepository |
| Metric Catalog | ImpactService.metricCatalog() | MetricCatalogRepository |
| Aggregation Pipeline | ImpactService.aggregateMetricsForEvent() | MetricSnapshotRepository |
| Outcome Tracking | ImpactService.recordOutcome() | OutcomeRepository |
| Contribution Tracker | ImpactService.recordContribution() | ContributionRepository |
| Transparency & Audit | ImpactService.audit() | AuditRepository |
| Dashboard Query | ImpactService.dashboard() | MetricSnapshotRepository |
| Report Builder | ImpactService.buildReport() | ReportRepository |
| Goal & SLA Monitor | ImpactService.goals() | GoalRepository |
| Insights & Trends | ImpactService.insights() | MetricSnapshotRepository |
| Published Metrics | ImpactService.alerts() | PublishedMetricRepository |

## Key Classes Overview

### Domain.java
Defines all data records:
- Requests: CollectImpactEventRequest, RecordOutcomeRequest, etc.
- Responses: ImpactEvent, OutcomeRecord, etc.
- Enums: Period, OutcomeStatus
- Results: CollectImpactEventResult

### ImpactService.java
Implements all business logic:
- Event collection and aggregation
- Metric computation
- Outcome and contribution tracking
- Audit logging
- Report generation
- Goal monitoring
- Trend analysis
- Alert publishing

### Repositories
Each repository handles CRUD for one domain model:
- ImpactEventRepository: Events
- MetricCatalogRepository: Metric definitions
- MetricSnapshotRepository: Metric values over time
- OutcomeRepository: Achievements
- ContributionRepository: Helper contributions
- AuditRepository: Audit trail
- ReportRepository: Generated reports
- GoalRepository: Goals and SLAs
- PublishedMetricRepository: Alerts

## Common Workflows

### Workflow 1: Track Helper Onboarding
```
User Service: POST /users → UserCreated event
↓
Impact Service: POST /impact/events → collects event
↓
Aggregation: Increments helpers_onboarded metric
↓
Dashboard: Metric updated
↓
Goal Monitor: Checks if goal breached
↓
Alert: Publishes if milestone reached
```

### Workflow 2: Report Generation
```
Admin: POST /impact/reports → requests report
↓
Report Builder: Queries all relevant data
↓
Aggregation: Compiles metrics
↓
Report: Generated with summaries
↓
Database: Stored for future retrieval
```

### Workflow 3: Goal Monitoring
```
Admin: Creates goal for helpers_onboarded >= 500
↓
Events: Helper onboarding events processed
↓
Aggregation: Metric incremented for each event
↓
Goal Monitor: Checks if 500 reached
↓
If Breached:
  ├→ Published Alert: Created
  ├→ Notification: Sent to stakeholders
  └→ Dashboard: Goal shows as complete
```

## Database Schema Diagram

```
impact_events
    ↓ (filtered by event_type)
impact_metric_catalog
    ↓ (defines which events trigger metrics)
impact_metric_snapshots
    ↓ (time-series metric data)
┌───────────────────────┐
│ impact_dashboard      │ ← Aggregated view
└───────────────────────┘

impact_outcomes
impact_contributions
impact_audit_entries ←─── Related tracking
     ↓
impact_transparency

impact_goals
    ↓ (target tracking)
impact_published_metrics ← Alert publishing

impact_reports ← Report persistence
```

## Logs and Debugging

### Service Logs
```bash
# Check logs (service running in foreground)
# Logs printed to console

# Running in background
java -jar backend/impact-service/target/impact-service-0.1.0-SNAPSHOT.jar > logs.txt 2>&1 &
tail -f logs.txt
```

### Database Queries for Debugging
```sql
-- Count events collected
SELECT COUNT(*) FROM impact_events;

-- List recent events
SELECT * FROM impact_events ORDER BY collected_at DESC LIMIT 10;

-- Check metric snapshots
SELECT * FROM impact_metric_snapshots ORDER BY computed_at DESC LIMIT 10;

-- List active goals
SELECT * FROM impact_goals WHERE active = TRUE;

-- Check anomalies
SELECT * FROM impact_audit_entries WHERE anomaly = TRUE;
```

## Common Issues and Solutions

### Issue: "Connection refused to database"
**Cause**: PostgreSQL not running
```bash
# Start PostgreSQL
brew services start postgresql@15
# or
pg_ctl -D /usr/local/var/postgres start
```

### Issue: "Database already exists"
**Cause**: Schema was already created
**Solution**: It's okay, just continue. Drop database if needed:
```sql
DROP DATABASE helping_hands;
CREATE DATABASE helping_hands;
```

### Issue: "Metrics not appearing"
**Cause**: Events not matching metric catalog event types
**Solution**: 
- Check metric source_event_types
- Verify event eventType matches
- Check aggregation logic

### Issue: "Goals not breaching"
**Cause**: Goal target not reached
**Solution**:
- Create more events
- Lower target value
- Check current metric value with GET /impact/metrics

## Next Steps

1. **Integrate with other services**: Update User Service, Need Management, etc. to publish events
2. **Add authentication**: Implement API Gateway auth
3. **Set up monitoring**: Configure log aggregation and metrics
4. **Test workflows**: Run end-to-end tests
5. **Deploy to production**: Use k8s-deployment.yaml

## Useful Commands

```bash
# Build
mvn clean package -pl backend/impact-service -DskipTests

# Run locally
java -jar backend/impact-service/target/impact-service-0.1.0-SNAPSHOT.jar

# Docker build
docker build -t helping-hands/impact-service:latest -f backend/impact-service/Dockerfile .

# Kubernetes deploy
kubectl apply -f backend/impact-service/k8s-deployment.yaml

# Check pod status
kubectl get pods -l app=impact-service

# View logs
kubectl logs -f -l app=impact-service

# Test health
curl http://localhost:8189/api/v1/health
```

## Documentation Files

- **README.md** - Service overview and features
- **API_DOCUMENTATION.md** - Complete API reference
- **IMPLEMENTATION_GUIDE.md** - Architecture details
- **QUICK_START.md** - This file

## Support

For issues:
1. Check the documentation files
2. Review service logs
3. Query database directly
4. Check API response status codes

---

**Ready to go!** Your Impact Service should be running on `http://localhost:8189`
