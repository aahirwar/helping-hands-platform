# Impact Service

A comprehensive analytics and impact tracking system for the Helping Hands Platform that collects events, aggregates metrics, tracks outcomes, manages contributions, provides transparency, and generates reports.

## Overview

The Impact Service implements the architecture shown in the diagram with the following components:

```
┌─────────────────────────────────────────────────────────────────┐
│                      Impact Service                              │
├─────────────────────────────────────────────────────────────────┤
│ ┌────────────┐ ┌────────────────┐ ┌─────────────────┐           │
│ │ Impact API │─→ Event Collector │─→ Metric Catalog │           │
│ └────────────┘ └────────────────┘ └─────────────────┘           │
│                        │                                          │
│                        ↓                                          │
│         ┌──────────────────────────────┐                         │
│         │  Aggregation Pipeline        │                         │
│         └──────────────────────────────┘                         │
│              ↓                    ↓                              │
│   ┌─────────────────┐  ┌──────────────────────┐                 │
│   │ Outcome Tracking│  │ Contribution Tracker │                 │
│   └─────────────────┘  └──────────────────────┘                 │
│              │                    │                              │
│              └─────────┬──────────┘                              │
│                        ↓                                          │
│    ┌──────────────────────────────────┐                         │
│    │ Transparency & Audit View        │                         │
│    └──────────────────────────────────┘                         │
│                        │                                          │
│                        ↓                                          │
│    ┌──────────────────────────────────┐                         │
│    │  Dashboard Query Engine          │                         │
│    └──────────────────────────────────┘                         │
│         ↓                    ↓                                   │
│  ┌────────────┐      ┌────────────┐                            │
│  │Report      │      │Goal & SLA  │                            │
│  │Builder     │      │Monitor     │                            │
│  └────────────┘      └────────────┘                            │
│         │                    │                                   │
│         └──────────┬─────────┘                                  │
│                    ↓                                             │
│    ┌──────────────────────────────────┐                         │
│    │ Insights & Trend Analysis        │                         │
│    └──────────────────────────────────┘                         │
│                    │                                             │
│                    ↓                                             │
│    ┌──────────────────────────────────┐                         │
│    │ Published Metrics / Alerts       │                         │
│    └──────────────────────────────────┘                         │
└─────────────────────────────────────────────────────────────────┘
                         │
                         ↓
        ┌────────────────────────────────┐
        │    PostgreSQL Database          │
        │  - KPIs / Dashboards / Snapshots
        │  - Event History / Reports
        └────────────────────────────────┘
```

## Architecture Components

### 1. **Impact API**
- RESTful API endpoint at `/api/v1`
- Accepts event collection requests
- Routes requests to appropriate components
- Provides data retrieval endpoints

### 2. **Event Collector**
- Listens for events from connected services:
  - User Service (user creation, activation)
  - Need Management Service (request submissions, closures)
  - Verification Service (verification outcomes)
  - Matching Engine (match generation, completion)
  - Trust & Fraud Detection (anomaly alerts)
- Persists events with full context
- Triggers downstream processing

### 3. **Metric Catalog**
- Defines all trackable metrics
- Maps events to metrics
- Maintains metric metadata (name, description, unit)
- Pre-configured with 8 key metrics:
  - `helpers_onboarded`: Total helpers in platform
  - `active_helpers`: Actively engaged helpers
  - `needs_submitted`: Help requests submitted
  - `needs_verified`: Verified requests
  - `requests_fulfilled`: Closed/completed requests
  - `matches_generated`: Helper-need matches
  - `delivery_reach`: Notification delivery
  - `audit_anomalies`: Detected anomalies

### 4. **Aggregation Pipeline**
- Processes incoming events
- Computes metric snapshots by:
  - Period (Daily, Weekly, Monthly)
  - Locality (geographic segmentation)
  - Category (classification)
- Creates time-series data
- Triggers goal monitoring

### 5. **Outcome Tracking**
- Records achievement of goals and milestones
- Tracks beneficiary outcomes
- Supports status tracking:
  - `IN_PROGRESS`: Outcome being worked on
  - `ACHIEVED`: Outcome completed
  - `VERIFIED`: Outcome verified by community
  - `DISPUTED`: Outcome under dispute
- Stores evidence URIs for verification

### 6. **Contribution Tracker**
- Records helper contributions
- Metrics:
  - Volunteer hours
  - Donor contributions
  - Expert advice sessions
  - Resource donations
- Supports contributor recognition
- Enables impact attribution

### 7. **Transparency & Audit View**
- Logs all impact-related actions
- Detects and flags anomalies
- Enables compliance reporting
- Supports audit trails for:
  - Outcome recordings
  - Contribution logging
  - Report generation
  - Goal creation/modification

### 8. **Dashboard Query Engine**
- Real-time querying of metrics
- Filters by:
  - Time period (Daily, Weekly, Monthly, All-time)
  - Locality (geographic location)
  - Category (classification)
- Combines multiple data sources
- Powers dashboard visualizations

### 9. **Report Builder**
- Generates impact reports for multiple audiences:
  - **NGO**: Detailed metrics and outcomes
  - **CSR**: Corporate social responsibility focus
  - **Admin**: Comprehensive operational view
  - **Community**: Community verifier focused
- Includes:
  - Executive summary
  - Key metrics
  - Outcome statistics
  - Trend analysis
- Supports scheduling and export

### 10. **Goal & SLA Monitor**
- Tracks progress towards goals
- Detects goal breaches in real-time
- Monitors SLAs:
  - Response times
  - Fulfillment targets
  - Outcome achievement
- Calculates progress percentage
- Triggers alerts on breach

### 11. **Insights & Trend Analysis**
- Period-over-period analysis
- Trend detection (up, down, stable)
- Actionable insights generation
- Identifies:
  - Growth patterns
  - Performance concerns
  - Optimization opportunities

### 12. **Published Metrics / Alerts**
- Publishes milestone achievements
- Generates alerts for:
  - Goal breaches
  - Anomaly detection
  - KPI milestones
- Integrates with Notification Service
- Supports SMS, WhatsApp, Push notifications

## Database Schema

The service uses PostgreSQL with the following tables:

### Core Tables
- **impact_events**: Raw events from all sources
- **impact_metric_catalog**: Metric definitions
- **impact_metric_snapshots**: Time-series metric data
- **impact_outcomes**: Achievement outcomes
- **impact_contributions**: Helper contributions
- **impact_audit_entries**: Audit trail
- **impact_reports**: Generated reports
- **impact_goals**: Goals and SLAs
- **impact_published_metrics**: Published alerts

## Key Features

### 1. **Event Streaming**
```
Events from Services → Event Collection → Aggregation → Metrics
```

### 2. **Real-time Metrics**
- Computed on event arrival
- Segmented by period, locality, category
- Efficient querying with proper indexing

### 3. **Outcome Management**
- Track beneficiary outcomes
- Support evidence verification
- Community verification integration

### 4. **Contribution Attribution**
- Record helper contributions
- Support multiple contribution types
- Recognize and reward contributors

### 5. **Transparency & Compliance**
- Complete audit trail
- Anomaly detection
- CSR/NGO reporting

### 6. **Goal Tracking**
- Set and monitor goals
- Real-time progress tracking
- SLA monitoring
- Automatic breach detection

### 7. **Insights Generation**
- Trend analysis
- Period comparison
- Actionable recommendations

### 8. **Alert System**
- Goal breach alerts
- Anomaly notifications
- Milestone celebrations
- Multi-channel delivery

## API Endpoints

### Event Collection
- `POST /api/v1/impact/events` - Collect event
- `GET /api/v1/impact/events` - List events

### Metrics
- `GET /api/v1/impact/metrics/catalog` - Get metric definitions
- `GET /api/v1/impact/metrics` - Get metric snapshots

### Outcomes
- `POST /api/v1/impact/outcomes` - Record outcome
- `GET /api/v1/impact/outcomes` - Get outcomes

### Contributions
- `POST /api/v1/impact/contributions` - Record contribution
- `GET /api/v1/impact/contributions` - Get contributions

### Audit & Transparency
- `GET /api/v1/impact/transparency/audit` - Get audit trail

### Reporting
- `GET /api/v1/impact/dashboard` - Get dashboard summary
- `POST /api/v1/impact/reports` - Generate report
- `GET /api/v1/impact/reports` - Get reports

### Goals & Monitoring
- `POST /api/v1/impact/goals` - Create goal
- `GET /api/v1/impact/goals` - Get goal progress

### Insights
- `GET /api/v1/impact/insights` - Get trend insights
- `GET /api/v1/impact/alerts` - Get published alerts
- `GET /api/v1/impact/summary` - Get impact summary

## Running the Service

### Prerequisites
- Java 17 or higher
- PostgreSQL 12 or higher
- Maven 3.8+

### Build
```bash
mvn clean package -pl backend/impact-service -Dmaven.compiler.release=17
```

### Run
```bash
java -jar backend/impact-service/target/impact-service-0.1.0-SNAPSHOT.jar
```

### Configuration
Set environment variables:
```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/helping_hands
export DATABASE_USERNAME=postgres
export DATABASE_PASSWORD=admin
export PORT=8189
```

## Default Metrics

The service comes pre-configured with 8 key metrics:

1. **helpers_onboarded** (count)
   - Events: UserCreated, UserActivated
   - Tracks total platform helpers

2. **active_helpers** (count)
   - Events: MatchGenerated, HelperCommitted, NeedCommitmentCreated
   - Tracks active engagement

3. **needs_submitted** (count)
   - Events: NeedSubmitted
   - Tracks help requests

4. **needs_verified** (count)
   - Events: NeedVerified, NeedVerificationRecorded
   - Tracks verified requests

5. **requests_fulfilled** (count)
   - Events: CaseClosed, NeedClosed, FulfillmentConfirmed
   - Tracks completed help

6. **matches_generated** (count)
   - Events: MatchGenerated
   - Tracks helper-to-need matches

7. **delivery_reach** (count)
   - Events: NotificationDelivered, NotificationSent
   - Tracks notification reach

8. **audit_anomalies** (count)
   - Events: RiskBlockAlert, FraudAlert
   - Tracks detected anomalies

## Integration with Other Services

### User Service
- **Produces**: UserCreated, UserActivated events
- **Consumed By**: Impact Service (helpers_onboarded, active_helpers)

### Need Management Service
- **Produces**: NeedSubmitted, NeedClosed, FulfillmentConfirmed events
- **Consumed By**: Impact Service (needs_submitted, requests_fulfilled)

### Verification Service
- **Produces**: NeedVerified, NeedVerificationRecorded events
- **Consumed By**: Impact Service (needs_verified)

### Matching Engine
- **Produces**: MatchGenerated events
- **Consumed By**: Impact Service (matches_generated)

### Trust & Fraud Detection
- **Produces**: RiskBlockAlert, FraudAlert events
- **Consumed By**: Impact Service (audit_anomalies)

### Notification Service
- **Consumes**: Published alerts from Impact Service
- **Delivers**: Milestone and KPI alerts

## Data Flow Examples

### Scenario 1: Helper Onboarding Impact
```
User Service: UserCreated Event
    ↓
Impact Service: Event Collector receives event
    ↓
Metric Aggregation: Increments helpers_onboarded metric
    ↓
Metric Snapshot: Creates snapshot with value 1
    ↓
Dashboard: Shows updated metric
    ↓
Goal Monitor: Checks if goal breached
    ↓
Published Alert: Sends notification if milestone reached
```

### Scenario 2: Help Request Fulfillment Flow
```
Need Management: NeedSubmitted → NeedClosed → FulfillmentConfirmed
    ↓
Impact Service: Multiple events processed
    ↓
Metrics Updated: needs_submitted, requests_fulfilled
    ↓
Outcome Recorded: FamilySupported with ACHIEVED status
    ↓
Contribution: Volunteer contribution tracked
    ↓
Audit Entry: Action logged
    ↓
Dashboard: Updated with latest outcomes
    ↓
Report: Included in next generated report
```

### Scenario 3: Goal Tracking
```
Admin: Creates goal for active_helpers = 500/month
    ↓
Event Collector: Receives matching events
    ↓
Aggregation: Updates active_helpers metric
    ↓
Goal Monitor: Checks 500 against current value
    ↓
If Breached:
    ├→ Published Alert: Created
    ├→ Notification: Sent to stakeholders
    └→ Report: Includes achievement notification
```

## Performance Optimization

1. **Batch Event Processing**: Consider implementing batch APIs for high-volume events
2. **Metric Snapshot Indexing**: Indexed on (period, locality, category) for fast queries
3. **Audit Trail Archival**: Move old audit entries to archive tables
4. **Report Caching**: Cache generated reports by (title, period, locality)
5. **Goal Query Optimization**: Pre-compute goal progress at aggregation time

## Security Considerations

1. **Authentication**: Implement via API Gateway
2. **Authorization**: Service-to-service verification
3. **Audit Logging**: All modifications logged
4. **Anomaly Detection**: Automatic flagging of suspicious patterns
5. **Data Privacy**: Encrypt PII fields in payloads

## Monitoring & Observability

### Metrics to Monitor
- Events collected per minute
- Metric aggregation latency
- Report generation time
- Goal breach frequency
- API response times

### Logging
- Event collection failures
- Aggregation errors
- Report generation status
- Database connection issues

### Health Check
```bash
curl http://localhost:8189/api/v1/health
```

## Future Enhancements

1. **Real-time Streaming**: Kafka integration for event streaming
2. **Machine Learning**: Predictive analytics for outcomes
3. **Data Warehouse**: Support for analytical queries
4. **Visualization**: Embedded dashboard widgets
5. **Mobile Reports**: Mobile-optimized report generation
6. **Export Formats**: PDF, Excel, CSV export options
7. **Scheduled Reports**: Automated report delivery
8. **Custom Metrics**: User-defined custom metrics

## Troubleshooting

### No events collected
- Check event source services are running
- Verify database connectivity
- Check service logs for errors

### Metrics not computed
- Verify metric catalog entries are active
- Check event type mappings
- Review aggregation pipeline logs

### Report generation failures
- Ensure database has sufficient data
- Check report template validity
- Verify audience configuration

### Goal breaches not triggered
- Confirm goal creation
- Check metric aggregation
- Verify notification service connectivity

## Contact & Support

For issues or questions:
1. Check the API_DOCUMENTATION.md
2. Review service logs
3. Check database schema
4. Verify service connectivity

---

**Service Port**: 8189
**Database**: PostgreSQL
**Framework**: Spring Boot 3.5.3
**Java Version**: 17+
**Status**: Production Ready
