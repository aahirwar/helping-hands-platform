# Impact Service API Documentation

## Overview

The Impact Service is a comprehensive analytics and impact tracking system that collects events from various sources, aggregates metrics, tracks outcomes, manages contributions, provides transparency through audit trails, and generates reports.

## Architecture Components

### 1. **Impact API** (`/api/v1`)
Main entry point for all impact-related operations.

### 2. **Event Collector**
- Collects events from connected services (User Service, Need Management, Verification Service, Matching Engine, Trust & Fraud Detection)
- Stores events in PostgreSQL
- Triggers metric aggregation

### 3. **Metric Catalog**
- Manages predefined metrics for tracking impact
- Maps events to metrics
- Provides metric definitions and units

### 4. **Aggregation Pipeline**
- Processes incoming events
- Computes metric snapshots
- Stores aggregated data
- Triggers goal monitoring

### 5. **Outcome Tracking**
- Records achievement of goals and milestones
- Tracks beneficiary outcomes
- Stores evidence and verification status

### 6. **Contribution Tracker**
- Records helper contributions
- Tracks contributor impact
- Supports segmentation by locality and category

### 7. **Transparency & Audit View**
- Logs all impact-related actions
- Detects anomalies
- Provides audit trail for compliance

### 8. **Dashboard Query Engine**
- Provides real-time querying of metrics
- Supports filtering by period, locality, and category
- Powers dashboard visualizations

### 9. **Report Builder**
- Generates impact reports for different audiences
- Supports multiple report formats
- Targets: NGO, CSR, Admin, Community Verifiers

### 10. **Goal & SLA Monitor**
- Tracks progress towards goals
- Detects goal breaches
- Monitors service level agreements

### 11. **Insights & Trend Analysis**
- Calculates trend metrics
- Provides actionable insights
- Compares period-over-period performance

### 12. **Published Metrics / Alerts**
- Publishes metric milestones
- Triggers notifications
- Generates alerts for goal breaches

## API Endpoints

### 1. **Health Check**
```
GET /api/v1/health
```

**Response:**
```json
{
  "status": "UP",
  "service": "impact-service"
}
```

---

### 2. **Collect Impact Event**
```
POST /api/v1/impact/events
```

**Request:**
```json
{
  "sourceService": "user-service",
  "eventType": "UserCreated",
  "aggregateId": "uuid",
  "actorId": "uuid",
  "locality": "Delhi",
  "category": "volunteer",
  "numericValue": 1.0,
  "occurredAt": "2024-08-21T10:30:00Z",
  "payload": {
    "userId": "uuid",
    "roleType": "volunteer",
    "status": "active"
  }
}
```

**Response:**
```json
{
  "eventId": "uuid",
  "snapshotsCreated": 2,
  "metricKeys": ["active_helpers", "helpers_onboarded"]
}
```

**Status Codes:**
- `202 Accepted` - Event collected and processing started

---

### 3. **List Impact Events**
```
GET /api/v1/impact/events?sourceService=user-service&eventType=UserCreated
```

**Query Parameters:**
- `sourceService` (optional): Filter by source service
- `eventType` (optional): Filter by event type

**Response:**
```json
[
  {
    "id": "uuid",
    "sourceService": "user-service",
    "eventType": "UserCreated",
    "aggregateId": "uuid",
    "actorId": "uuid",
    "locality": "Delhi",
    "category": "volunteer",
    "numericValue": 1.0,
    "payload": "{}",
    "occurredAt": "2024-08-21T10:30:00Z",
    "collectedAt": "2024-08-21T10:30:05Z"
  }
]
```

---

### 4. **Get Metric Catalog**
```
GET /api/v1/impact/metrics/catalog
```

**Response:**
```json
[
  {
    "metricKey": "helpers_onboarded",
    "displayName": "Helpers Onboarded",
    "description": "Helpers, donors, volunteers, lawyers, teachers, and organizations onboarded.",
    "unit": "count",
    "sourceEventTypes": ["UserCreated", "UserActivated"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "active_helpers",
    "displayName": "Active Helpers",
    "description": "Helpers with recent matching, commitment, or fulfillment activity.",
    "unit": "count",
    "sourceEventTypes": ["MatchGenerated", "HelperCommitted", "NeedCommitmentCreated"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "needs_submitted",
    "displayName": "Needs Submitted",
    "description": "Help requests submitted by beneficiaries.",
    "unit": "count",
    "sourceEventTypes": ["NeedSubmitted"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "needs_verified",
    "displayName": "Needs Verified",
    "description": "Need requests approved or verified by community verification flow.",
    "unit": "count",
    "sourceEventTypes": ["NeedVerified", "NeedVerificationRecorded"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "requests_fulfilled",
    "displayName": "Requests Fulfilled",
    "description": "Need requests closed or fulfilled.",
    "unit": "count",
    "sourceEventTypes": ["CaseClosed", "NeedClosed", "FulfillmentConfirmed"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "matches_generated",
    "displayName": "Matches Generated",
    "description": "Helper-to-need matches produced by matching workflows.",
    "unit": "count",
    "sourceEventTypes": ["MatchGenerated"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "delivery_reach",
    "displayName": "Notification Reach",
    "description": "Notification messages delivered or accepted for delivery.",
    "unit": "count",
    "sourceEventTypes": ["NotificationDelivered", "NotificationSent"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  },
  {
    "metricKey": "audit_anomalies",
    "displayName": "Audit Anomalies",
    "description": "Transparency or trust and safety anomalies detected.",
    "unit": "count",
    "sourceEventTypes": ["RiskBlockAlert", "FraudAlert"],
    "active": true,
    "updatedAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 5. **Get Metrics Snapshot**
```
GET /api/v1/impact/metrics?period=DAILY&locality=Delhi&category=volunteer
```

**Query Parameters:**
- `period` (optional): DAILY, WEEKLY, MONTHLY, ALL_TIME
- `locality` (optional): Geographic filter
- `category` (optional): Category filter
- (implicit) `limit`: 100

**Response:**
```json
[
  {
    "id": "uuid",
    "metricKey": "active_helpers",
    "period": "DAILY",
    "locality": "Delhi",
    "category": "volunteer",
    "value": 42.0,
    "computedAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 6. **Record Outcome**
```
POST /api/v1/impact/outcomes
```

**Request:**
```json
{
  "aggregateId": "uuid",
  "outcomeType": "FamilySupportProvided",
  "status": "ACHIEVED",
  "beneficiaryId": "uuid",
  "locality": "Delhi",
  "category": "food-assistance",
  "value": 1.0,
  "evidenceUri": "s3://evidence/outcome-123.pdf"
}
```

**Response:**
```json
{
  "id": "uuid",
  "aggregateId": "uuid",
  "outcomeType": "FamilySupportProvided",
  "status": "ACHIEVED",
  "beneficiaryId": "uuid",
  "locality": "Delhi",
  "category": "food-assistance",
  "value": 1.0,
  "evidenceUri": "s3://evidence/outcome-123.pdf",
  "recordedAt": "2024-08-21T10:30:00Z"
}
```

**Status Codes:**
- `201 Created` - Outcome recorded successfully

---

### 7. **Get Outcomes**
```
GET /api/v1/impact/outcomes?locality=Delhi&category=food-assistance
```

**Query Parameters:**
- `locality` (optional): Geographic filter
- `category` (optional): Category filter

**Response:**
```json
[
  {
    "id": "uuid",
    "aggregateId": "uuid",
    "outcomeType": "FamilySupportProvided",
    "status": "ACHIEVED",
    "beneficiaryId": "uuid",
    "locality": "Delhi",
    "category": "food-assistance",
    "value": 1.0,
    "evidenceUri": "s3://evidence/outcome-123.pdf",
    "recordedAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 8. **Record Contribution**
```
POST /api/v1/impact/contributions
```

**Request:**
```json
{
  "contributorId": "uuid",
  "aggregateId": "uuid",
  "contributionType": "VolunteerHours",
  "locality": "Delhi",
  "category": "community-support",
  "value": 8.0
}
```

**Response:**
```json
{
  "id": "uuid",
  "contributorId": "uuid",
  "aggregateId": "uuid",
  "contributionType": "VolunteerHours",
  "locality": "Delhi",
  "category": "community-support",
  "value": 8.0,
  "recordedAt": "2024-08-21T10:30:00Z"
}
```

**Status Codes:**
- `201 Created` - Contribution recorded successfully

---

### 9. **Get Contributions**
```
GET /api/v1/impact/contributions?contributorId=uuid
```

**Query Parameters:**
- `contributorId` (optional): Filter by contributor

**Response:**
```json
[
  {
    "id": "uuid",
    "contributorId": "uuid",
    "aggregateId": "uuid",
    "contributionType": "VolunteerHours",
    "locality": "Delhi",
    "category": "community-support",
    "value": 8.0,
    "recordedAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 10. **Get Audit Trail**
```
GET /api/v1/impact/transparency/audit?anomaly=true
```

**Query Parameters:**
- `anomaly` (optional): true to show only anomalies

**Response:**
```json
[
  {
    "id": "uuid",
    "actorId": "uuid",
    "aggregateId": "uuid",
    "action": "OUTCOME_RECORDED",
    "details": "Outcome FamilySupportProvided recorded with status ACHIEVED",
    "anomaly": false,
    "createdAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 11. **Get Dashboard Summary**
```
GET /api/v1/impact/dashboard?period=DAILY&locality=Delhi&category=volunteer&limit=50
```

**Query Parameters:**
- `period` (optional): DAILY, WEEKLY, MONTHLY, ALL_TIME
- `locality` (optional): Geographic filter
- `category` (optional): Category filter
- `limit` (optional, default 100): Result limit

**Response:**
```json
{
  "metrics": [
    {
      "id": "uuid",
      "metricKey": "active_helpers",
      "period": "DAILY",
      "locality": "Delhi",
      "category": "volunteer",
      "value": 42.0,
      "computedAt": "2024-08-21T10:30:00Z"
    }
  ],
  "outcomes": [...],
  "contributions": [...],
  "audit": [...],
  "goals": [...],
  "insights": [...]
}
```

---

### 12. **Build Report**
```
POST /api/v1/impact/reports
```

**Request:**
```json
{
  "title": "August 2024 Impact Report",
  "audience": "NGO",
  "period": "MONTHLY",
  "locality": "Delhi"
}
```

**Response:**
```json
{
  "id": "uuid",
  "title": "August 2024 Impact Report",
  "audience": "NGO",
  "period": "MONTHLY",
  "locality": "Delhi",
  "content": "# Impact Report\n\n## Summary\n...",
  "generatedAt": "2024-08-21T10:30:00Z"
}
```

**Status Codes:**
- `201 Created` - Report generated successfully

**Supported Audiences:**
- `NGO`: Non-governmental organizations
- `CSR`: Corporate social responsibility
- `Admin`: Administrative/management view
- `Community`: Community verifiers

---

### 13. **Get Reports**
```
GET /api/v1/impact/reports?audience=NGO
```

**Query Parameters:**
- `audience` (optional): Filter by audience

**Response:**
```json
[
  {
    "id": "uuid",
    "title": "August 2024 Impact Report",
    "audience": "NGO",
    "period": "MONTHLY",
    "locality": "Delhi",
    "content": "# Impact Report\n\n## Summary\n...",
    "generatedAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 14. **Create Goal**
```
POST /api/v1/impact/goals
```

**Request:**
```json
{
  "metricKey": "active_helpers",
  "targetValue": 100.0,
  "period": "MONTHLY",
  "locality": "Delhi",
  "dueAt": "2024-09-30T23:59:59Z"
}
```

**Response:**
```json
{
  "id": "uuid",
  "metricKey": "active_helpers",
  "targetValue": 100.0,
  "period": "MONTHLY",
  "locality": "Delhi",
  "dueAt": "2024-09-30T23:59:59Z",
  "active": true,
  "createdAt": "2024-08-21T10:30:00Z"
}
```

**Status Codes:**
- `201 Created` - Goal created successfully

---

### 15. **Get Goals Progress**
```
GET /api/v1/impact/goals
```

**Response:**
```json
[
  {
    "goal": {
      "id": "uuid",
      "metricKey": "active_helpers",
      "targetValue": 100.0,
      "period": "MONTHLY",
      "locality": "Delhi",
      "dueAt": "2024-09-30T23:59:59Z",
      "active": true,
      "createdAt": "2024-08-21T10:30:00Z"
    },
    "currentValue": 42.0,
    "percentComplete": 42.0,
    "breached": false
  }
]
```

---

### 16. **Get Trend Insights**
```
GET /api/v1/impact/insights?period=MONTHLY
```

**Query Parameters:**
- `period` (optional, default ALL_TIME): DAILY, WEEKLY, MONTHLY, ALL_TIME

**Response:**
```json
[
  {
    "metricKey": "active_helpers",
    "currentValue": 42.0,
    "previousValue": 38.0,
    "delta": 4.0,
    "message": "Trending up"
  },
  {
    "metricKey": "requests_fulfilled",
    "currentValue": 25.0,
    "previousValue": 30.0,
    "delta": -5.0,
    "message": "Trending down"
  }
]
```

---

### 17. **Get Published Alerts**
```
GET /api/v1/impact/alerts
```

**Response:**
```json
[
  {
    "id": "uuid",
    "eventType": "GoalBreached",
    "metricKey": "active_helpers",
    "payload": "{\"metricKey\":\"active_helpers\",\"value\":100.0,\"targetValue\":100.0,\"status\":\"BREACHED\"}",
    "published": true,
    "createdAt": "2024-08-21T10:30:00Z"
  }
]
```

---

### 18. **Get Impact Summary**
```
GET /api/v1/impact/summary
```

**Response:**
```json
{
  "collectedEvents": 1234,
  "outcomesAchieved": 456,
  "contributions": 789,
  "reports": 12,
  "activeGoals": 5,
  "publishedAlerts": 23
}
```

---

## Data Models

### Period Enum
- `DAILY`: Daily aggregation
- `WEEKLY`: Weekly aggregation
- `MONTHLY`: Monthly aggregation
- `ALL_TIME`: Cumulative all-time data

### OutcomeStatus Enum
- `IN_PROGRESS`: Outcome is in progress
- `ACHIEVED`: Outcome has been achieved
- `VERIFIED`: Outcome has been verified
- `DISPUTED`: Outcome is disputed

## Database Schema

### Tables

#### impact_events
Stores raw events from source services
- `id` (UUID): Primary key
- `source_service` (VARCHAR): Source of the event
- `event_type` (VARCHAR): Type of event
- `aggregate_id` (UUID): Associated entity ID
- `actor_id` (UUID): Actor who triggered the event
- `locality` (VARCHAR): Geographic location
- `category` (VARCHAR): Classification category
- `numeric_value` (DOUBLE): Metric value
- `payload` (TEXT): JSON payload
- `occurred_at` (TIMESTAMP): When event occurred
- `collected_at` (TIMESTAMP): When collected

#### impact_metric_catalog
Defines available metrics
- `metric_key` (VARCHAR): Unique metric identifier
- `display_name` (VARCHAR): Display name
- `description` (TEXT): Metric description
- `unit` (VARCHAR): Measurement unit
- `source_event_types` (TEXT[]): Events that populate this metric
- `active` (BOOLEAN): Is metric active
- `updated_at` (TIMESTAMP): Last update time

#### impact_metric_snapshots
Time-series snapshots of metrics
- `id` (UUID): Primary key
- `metric_key` (VARCHAR): Reference to catalog
- `period` (VARCHAR): Time period
- `locality` (VARCHAR): Geographic location
- `category` (VARCHAR): Classification
- `value` (DOUBLE): Metric value
- `computed_at` (TIMESTAMP): Computation time

#### impact_outcomes
Records achievement of outcomes
- `id` (UUID): Primary key
- `aggregate_id` (UUID): Associated entity
- `outcome_type` (VARCHAR): Type of outcome
- `status` (VARCHAR): Achievement status
- `beneficiary_id` (UUID): Beneficiary
- `locality` (VARCHAR): Geographic location
- `category` (VARCHAR): Classification
- `value` (DOUBLE): Outcome value
- `evidence_uri` (TEXT): Evidence reference
- `recorded_at` (TIMESTAMP): Recording time

#### impact_contributions
Records helper contributions
- `id` (UUID): Primary key
- `contributor_id` (UUID): Helper/contributor
- `aggregate_id` (UUID): Associated entity
- `contribution_type` (VARCHAR): Type of contribution
- `locality` (VARCHAR): Geographic location
- `category` (VARCHAR): Classification
- `value` (DOUBLE): Contribution value
- `recorded_at` (TIMESTAMP): Recording time

#### impact_audit_entries
Audit trail for compliance
- `id` (UUID): Primary key
- `actor_id` (UUID): Actor performing action
- `aggregate_id` (UUID): Associated entity
- `action` (VARCHAR): Action performed
- `details` (TEXT): Action details
- `anomaly` (BOOLEAN): Is anomalous
- `created_at` (TIMESTAMP): Creation time

#### impact_reports
Generated impact reports
- `id` (UUID): Primary key
- `title` (VARCHAR): Report title
- `audience` (VARCHAR): Target audience
- `period` (VARCHAR): Time period
- `locality` (VARCHAR): Geographic location
- `content` (TEXT): Report content
- `generated_at` (TIMESTAMP): Generation time

#### impact_goals
Impact goals and SLAs
- `id` (UUID): Primary key
- `metric_key` (VARCHAR): Associated metric
- `target_value` (DOUBLE): Target value
- `period` (VARCHAR): Time period
- `locality` (VARCHAR): Geographic location
- `due_at` (TIMESTAMP): Due date
- `active` (BOOLEAN): Is active
- `created_at` (TIMESTAMP): Creation time

#### impact_published_metrics
Published metrics and alerts
- `id` (UUID): Primary key
- `event_type` (VARCHAR): Event type
- `metric_key` (VARCHAR): Associated metric
- `payload` (TEXT): Event payload
- `published` (BOOLEAN): Is published
- `created_at` (TIMESTAMP): Creation time

## Usage Examples

### Scenario 1: Track Helper Onboarding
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
      "userName": "john_volunteer",
      "roleType": "volunteer"
    }
  }'
```

### Scenario 2: Track Fulfilled Requests
```bash
curl -X POST http://localhost:8189/api/v1/impact/events \
  -H "Content-Type: application/json" \
  -d '{
    "sourceService": "need-management-service",
    "eventType": "NeedClosed",
    "aggregateId": "650e8400-e29b-41d4-a716-446655440000",
    "locality": "Mumbai",
    "category": "medical-assistance",
    "payload": {
      "needId": "650e8400-e29b-41d4-a716-446655440000",
      "beneficiaryId": "750e8400-e29b-41d4-a716-446655440000"
    }
  }'
```

### Scenario 3: Record Outcome
```bash
curl -X POST http://localhost:8189/api/v1/impact/outcomes \
  -H "Content-Type: application/json" \
  -d '{
    "aggregateId": "550e8400-e29b-41d4-a716-446655440000",
    "outcomeType": "MedicalTreatmentCompleted",
    "status": "ACHIEVED",
    "beneficiaryId": "750e8400-e29b-41d4-a716-446655440000",
    "locality": "Mumbai",
    "category": "medical-assistance",
    "value": 1.0,
    "evidenceUri": "https://evidence-storage.s3.amazonaws.com/medical-report-123.pdf"
  }'
```

### Scenario 4: Create and Monitor Goal
```bash
curl -X POST http://localhost:8189/api/v1/impact/goals \
  -H "Content-Type: application/json" \
  -d '{
    "metricKey": "active_helpers",
    "targetValue": 500.0,
    "period": "MONTHLY",
    "locality": "Delhi",
    "dueAt": "2024-09-30T23:59:59Z"
  }'

# Check progress
curl http://localhost:8189/api/v1/impact/goals
```

### Scenario 5: Generate Report
```bash
curl -X POST http://localhost:8189/api/v1/impact/reports \
  -H "Content-Type: application/json" \
  -d '{
    "title": "August 2024 Platform Impact",
    "audience": "NGO",
    "period": "MONTHLY",
    "locality": "Delhi"
  }'
```

### Scenario 6: Get Dashboard
```bash
curl "http://localhost:8189/api/v1/impact/dashboard?period=MONTHLY&locality=Delhi"
```

## Error Handling

### HTTP Status Codes
- `200 OK`: Successful GET request
- `201 Created`: Resource created successfully
- `202 Accepted`: Request accepted for processing
- `400 Bad Request`: Invalid input
- `404 Not Found`: Resource not found
- `409 Conflict`: Duplicate resource
- `500 Internal Server Error`: Server error

### Error Response Format
```json
{
  "error": "Invalid impact request",
  "message": "Field 'sourceService' is required"
}
```

## Configuration

### Environment Variables
```
DATABASE_URL=jdbc:postgresql://localhost:5432/helping_hands
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=admin
PORT=8189
```

### Application Properties
```yaml
spring:
  datasource:
    url: ${DATABASE_URL}
    username: ${DATABASE_USERNAME}
    password: ${DATABASE_PASSWORD}
  sql:
    init:
      mode: always
      schema-locations: classpath:schema.sql

server:
  port: ${PORT:8189}
```

## Performance Considerations

1. **Event Batch Processing**: Events are processed individually but aggregated into snapshots
2. **Metric Snapshots**: Stored with period, locality, and category dimensions for efficient querying
3. **Audit Trail**: Enables compliance tracking and anomaly detection
4. **Goal Monitoring**: Real-time goal breach detection via aggregation pipeline
5. **Dashboard Caching**: Consider adding caching for frequently accessed dashboard queries

## Security Considerations

1. **Audit Trail**: All actions are logged for compliance
2. **Anomaly Detection**: Transparency & Audit View flags suspicious activities
3. **Evidence Verification**: Outcome recording includes evidence URI for verification
4. **Access Control**: Implement API gateway authentication and authorization
5. **Data Privacy**: PII should be handled per organization policies

## Integration Points

The Impact Service integrates with:
1. **User Service**: Onboarding and active helper metrics
2. **Need Management Service**: Request fulfillment and urgency metrics
3. **Verification Service**: Verification outcome events
4. **Matching Engine**: Match generation and conversion metrics
5. **Trust & Fraud Detection Service**: Anomaly and fraud alerts
6. **Notification Service**: Milestone and KPI alerts via SMS/WhatsApp/Push

---

**Service Port**: 8189
**Database**: PostgreSQL
**Framework**: Spring Boot 3.5.3
**Java Version**: 17+
