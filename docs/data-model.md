# Helping Hands Platform — Data Model & Entity Relationship Specification

## 1. Overview & Storage Architecture

The platform connects verified helpers with beneficiaries who need local, category-specific assistance. The persistence architecture follows a **hybrid polyglot persistence model**:

- **PostgreSQL**: Stores relational transactional entities across user profiles, need requests, verification workflows, commitments, fulfillment, notifications, and analytics.
- **Secure Object Storage (S3 / MinIO)**: Stores unstructured binary assets (KYC verification documents, fulfillment receipts, delivery images/videos, geo-tagged proof of work).
- **Redis**: Low-latency cache, session store, OTP rate limiting, and short-lived workflow locks.
- **Analytics & Event Logs**: Audit trails, outbox domain events, and aggregate impact metrics.

> **Draw.io Diagram**: The complete visual schema is available for editing and inspection at [er-diagram.drawio](file:///Users/aahirwar/Documents/Projects/helping-hands-platform/docs/er-diagram.drawio). Open it directly in [draw.io / diagrams.net](https://app.diagrams.net) or your IDE's Draw.io extension.

---

## 2. Core Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| USER_PREFERENCES : "has preferences"
    USERS ||--o| USER_ADDRESSES : "has physical address"
    USERS ||--o{ KYC_DOCUMENTS : "submits"
    USERS ||--o{ TRUST_SIGNALS : "accrues"
    USERS ||--o{ USER_SESSIONS : "authenticates via"
    USERS ||--o{ NEED_REQUESTS : "creates (as beneficiary)"
    USERS ||--o{ COMMITMENTS : "makes (as helper)"
    USERS ||--o{ VERIFICATION_CASES : "reviews / verifier"

    NEED_REQUESTS ||--o{ VERIFICATION_CASES : "verified by (subject_id)"
    NEED_REQUESTS ||--o{ COMMITMENTS : "fulfilled through"
    NEED_REQUESTS ||--o{ NEED_AUDIT_LOGS : "tracks history"
    NEED_REQUESTS ||--o{ NEED_DOMAIN_EVENTS : "emits"

    COMMITMENTS ||--o| FULFILLMENT_RECORDS : "produces proof"

    VERIFICATION_CASES ||--o{ VERIFICATION_DOCUMENTS : "contains"
    VERIFICATION_CASES ||--o{ VERIFICATION_ASSIGNMENTS : "assigned to"
    VERIFICATION_CASES ||--o{ VERIFICATION_FIELD_CHECKS : "conducts"
    VERIFICATION_CASES ||--o{ VERIFICATION_EVIDENCE : "gathers"
    VERIFICATION_CASES ||--o{ VERIFICATION_AUDIT_LOGS : "logs actions"

    NOTIFICATION_JOBS ||--o{ NOTIFICATION_DELIVERY_LOGS : "records delivery"
    IMPACT_METRIC_CATALOG ||--o{ IMPACT_METRIC_SNAPSHOTS : "aggregates"
    IMPACT_METRIC_CATALOG ||--o{ IMPACT_GOALS : "targets"
```

---

## 3. Bounded Context Entity Models

### 3.1. User & Identity Management Context

Manages helper, beneficiary, verifier, and admin accounts, onboarding stages, KYC validation, location profiles, and trust scores.

```mermaid
erDiagram
    USERS {
        uuid id PK
        varchar role "HELPER, BENEFICIARY, VERIFIER, ORGANIZATION, ADMIN"
        varchar display_name
        varchar phone UK "E.164 format"
        varchar email
        varchar locality
        text_array help_areas "e.g. MEDICAL, FOOD_SHELTER, EDUCATION"
        integer trust_score "Default: 0"
        varchar onboarding_status "REGISTERED, PROFILE_COMPLETED, KYC_PENDING, ACTIVE, SUSPENDED"
        varchar kyc_status "NOT_STARTED, IN_REVIEW, APPROVED, REJECTED"
        timestamp created_at
        timestamp updated_at
    }

    USER_PREFERENCES {
        uuid user_id PK,FK "References USERS(id) ON DELETE CASCADE"
        varchar preferred_language "Default: en"
        text_array notification_channels "SMS, WHATSAPP, EMAIL, PUSH"
        boolean consent_share_profile
        boolean consent_contact
        boolean consent_data_processing
        timestamp updated_at
    }

    USER_ADDRESSES {
        uuid user_id PK,FK "References USERS(id) ON DELETE CASCADE"
        varchar line1
        varchar line2
        varchar city
        varchar state
        varchar postal_code
        varchar country "Default: IN"
        double latitude
        double longitude
        integer service_radius_km "1 - 500 km"
        timestamp updated_at
    }

    KYC_DOCUMENTS {
        uuid id PK
        uuid user_id FK "References USERS(id) ON DELETE CASCADE"
        varchar document_type "AADHAAR, MEDICAL_RECORD, INCOME_PROOF, etc."
        text document_uri "Object store URI"
        varchar status "PENDING, VALID, INVALID, NEEDS_MORE_INFO"
        uuid reviewer_id FK "References USERS(id)"
        text notes
        timestamp submitted_at
        timestamp reviewed_at
    }

    TRUST_SIGNALS {
        uuid id PK
        uuid user_id FK "References USERS(id) ON DELETE CASCADE"
        varchar signal_type "VERIFIED_AADHAAR, FULFILLED_NEED, COMMUNITY_VOUCH, etc."
        integer score_delta "-100 to +100"
        varchar source
        text notes
        timestamp created_at
    }

    USER_SESSIONS {
        uuid id PK
        uuid user_id FK "References USERS(id) ON DELETE CASCADE"
        varchar channel "SMS, WHATSAPP, EMAIL, PUSH"
        varchar subject
        boolean otp_verified
        timestamp expires_at
        timestamp created_at
    }

    ADMIN_REVIEW_ACTIONS {
        uuid id PK
        uuid target_user_id FK "References USERS(id) ON DELETE CASCADE"
        uuid admin_id FK "References USERS(id)"
        varchar action "APPROVE, REJECT, SUSPEND, REINSTATE, REQUEST_MORE_INFO"
        text notes
        timestamp created_at
    }

    USER_ACTIVITY_LOGS {
        uuid id PK
        uuid user_id FK "References USERS(id)"
        uuid actor_id FK "References USERS(id)"
        varchar action
        text details
        timestamp created_at
    }

    USERS ||--|| USER_PREFERENCES : "1:1 configures"
    USERS ||--|| USER_ADDRESSES : "1:1 resides at"
    USERS ||--o{ KYC_DOCUMENTS : "1:N submits"
    USERS ||--o{ TRUST_SIGNALS : "1:N earns"
    USERS ||--o{ USER_SESSIONS : "1:N creates"
    USERS ||--o{ ADMIN_REVIEW_ACTIONS : "1:N targeted by"
    USERS ||--o{ USER_ACTIVITY_LOGS : "1:N activity"
```

---

### 3.2. Need Management, Commitments & Fulfillment Context

Manages help requests submitted by beneficiaries, geo-coordinates, SLA deadlines, volunteer commitments, delivery verification, and beneficiary confirmation.

```mermaid
erDiagram
    NEED_REQUESTS {
        uuid id PK
        uuid beneficiary_id FK "References USERS(id)"
        varchar category "MEDICAL, FOOD_SHELTER, EDUCATION, LEGAL, LIVELIHOOD"
        text description
        varchar urgency "LOW, MEDIUM, HIGH, CRITICAL"
        varchar locality
        varchar status "SUBMITTED, UNDER_REVIEW, VERIFIED, MATCHED, ESCALATED, CLOSED, CANCELLED"
        text_array documents "Object store URIs"
        integer priority_score "Weighted urgency + locality"
        varchar assigned_team
        double latitude
        double longitude
        timestamp available_from
        timestamp sla_due_at
        timestamp created_at
        timestamp updated_at
    }

    COMMITMENTS {
        uuid id PK
        uuid need_id FK "References NEED_REQUESTS(id)"
        uuid helper_id FK "References USERS(id)"
        varchar commitment_type "VOLUNTEER_TIME, MATERIAL_DONATION, FINANCIAL_AID, DIRECT_SERVICE"
        varchar status "ACTIVE, CANCELLED, COMPLETED"
        timestamp created_at
    }

    FULFILLMENT_RECORDS {
        uuid id PK
        uuid commitment_id FK "References COMMITMENTS(id)"
        text proof_uri "Photo/receipt proof in object store"
        boolean beneficiary_confirmed "Default: FALSE"
        varchar status "IN_PROGRESS, CONFIRMED"
        timestamp closed_at
    }

    NEED_AUDIT_LOGS {
        uuid id PK
        uuid need_id FK "References NEED_REQUESTS(id) ON DELETE CASCADE"
        uuid actor_id FK "References USERS(id)"
        varchar action
        text details
        timestamp created_at
    }

    NEED_DOMAIN_EVENTS {
        uuid id PK
        uuid aggregate_id
        varchar event_type "NeedSubmitted, NeedVerified, MatchGenerated, etc."
        text payload "JSON string"
        boolean published "Default: FALSE"
        timestamp created_at
    }

    NEED_REQUESTS ||--o{ COMMITMENTS : "1:N accepted by"
    COMMITMENTS ||--o| FULFILLMENT_RECORDS : "1:1 fulfilled via"
    NEED_REQUESTS ||--o{ NEED_AUDIT_LOGS : "1:N audit trail"
    NEED_REQUESTS ||--o{ NEED_DOMAIN_EVENTS : "1:N outbox events"
```

---

### 3.3. Verification & Trust Verification Context

Handles community verification, field agent visits, identity verification, document validity checks, and fraud prevention signals.

```mermaid
erDiagram
    VERIFICATION_CASES {
        uuid id PK
        varchar subject_type "NEED, USER, ORGANIZATION"
        uuid subject_id "ID of need_requests or users"
        varchar verification_type "IDENTITY, DOCUMENT, COMMUNITY, NEED"
        varchar status "IN_REVIEW, APPROVED, REJECTED"
        uuid requested_by FK "References USERS(id)"
        uuid reviewer_id FK "References USERS(id)"
        varchar priority "LOW, NORMAL, HIGH, CRITICAL"
        timestamp sla_due_at
        integer trust_score
        text notes
        timestamp created_at
        timestamp updated_at
    }

    VERIFICATION_DOCUMENTS {
        uuid id PK
        uuid case_id FK "References VERIFICATION_CASES(id) ON DELETE CASCADE"
        varchar document_type "INCOME_CERTIFICATE, HOSPITAL_BILL, RATION_CARD, etc."
        text document_uri
        varchar status "PENDING, VALID, INVALID, NEEDS_MORE_INFO"
        uuid reviewer_id FK "References USERS(id)"
        text notes
        timestamp created_at
        timestamp reviewed_at
    }

    VERIFICATION_ASSIGNMENTS {
        uuid id PK
        uuid case_id FK "References VERIFICATION_CASES(id) ON DELETE CASCADE"
        uuid verifier_id FK "References USERS(id)"
        timestamp assigned_at
        timestamp completed_at
    }

    VERIFICATION_FIELD_CHECKS {
        uuid id PK
        uuid case_id FK "References VERIFICATION_CASES(id) ON DELETE CASCADE"
        uuid verifier_id FK "References USERS(id)"
        varchar outcome "PASSED, FAILED, INCONCLUSIVE"
        text notes
        varchar location "GPS / locality text"
        timestamp checked_at
    }

    VERIFICATION_EVIDENCE {
        uuid id PK
        uuid case_id FK "References VERIFICATION_CASES(id) ON DELETE CASCADE"
        varchar evidence_type "GEO_PHOTO, WITNESS_STATEMENT, GOVT_ID_SCAN"
        text evidence_uri
        uuid submitted_by FK "References USERS(id)"
        text notes
        timestamp created_at
    }

    VERIFICATION_AUDIT_LOGS {
        uuid id PK
        uuid case_id FK "References VERIFICATION_CASES(id) ON DELETE CASCADE"
        uuid actor_id FK "References USERS(id)"
        varchar action
        text details
        timestamp created_at
    }

    VERIFICATION_CASES ||--o{ VERIFICATION_DOCUMENTS : "1:N documents"
    VERIFICATION_CASES ||--o{ VERIFICATION_ASSIGNMENTS : "1:N assigned verifiers"
    VERIFICATION_CASES ||--o{ VERIFICATION_FIELD_CHECKS : "1:N on-site inspections"
    VERIFICATION_CASES ||--o{ VERIFICATION_EVIDENCE : "1:N supporting evidence"
    VERIFICATION_CASES ||--o{ VERIFICATION_AUDIT_LOGS : "1:N audit logs"
```

---

### 3.4. Multichannel Notification Context

Delivers real-time SMS, WhatsApp, mobile Push notifications (via Expo), and email updates with retry scheduling and Dead Letter Queue (DLQ) support.

```mermaid
erDiagram
    NOTIFICATION_DEVICE_TOKENS {
        uuid user_id PK
        text token PK "Expo push token / FCM token"
        varchar platform "ANDROID, IOS, WEB"
        boolean active "Default: TRUE"
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_TEMPLATES {
        uuid id PK
        varchar template_key "NeedSubmitted, NeedVerified, MatchGenerated, HelperCommitted"
        varchar channel "SMS, WHATSAPP, PUSH, EMAIL"
        varchar language "Default: en"
        varchar subject
        text body "Mustache template e.g. {{displayName}}"
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_JOBS {
        uuid id PK
        uuid source_event_id
        varchar event_type
        uuid aggregate_id
        uuid recipient_user_id
        varchar recipient_phone
        varchar recipient_email
        text recipient_device_token
        varchar recipient_display_name
        varchar channel "SMS, WHATSAPP, PUSH, EMAIL"
        varchar template_key
        varchar language
        varchar subject
        text message
        varchar status "PENDING, DELIVERED, FAILED, RETRY"
        timestamp scheduled_at
        integer attempts "Default: 0"
        integer max_attempts "Default: 3"
        varchar provider_message_id
        text failure_reason
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_DELIVERY_LOGS {
        uuid id PK
        uuid job_id FK "References NOTIFICATION_JOBS(id) ON DELETE CASCADE"
        varchar channel
        varchar provider "EXPO, TWILIO, GUPSHUP, SES"
        varchar status
        varchar provider_message_id
        text detail
        timestamp created_at
    }

    NOTIFICATION_EVENT_QUEUE {
        uuid id PK
        uuid aggregate_id
        varchar event_type
        text payload
        varchar status
        integer attempts
        timestamp next_attempt_at
        text failure_reason
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_DLQ {
        uuid id PK
        uuid source_id
        varchar source_type
        varchar event_type
        text payload
        text reason
        timestamp created_at
    }

    NOTIFICATION_JOBS ||--o{ NOTIFICATION_DELIVERY_LOGS : "1:N attempts"
```

---

### 3.5. Impact, Transparency & Analytics Context

Aggregates operational indicators, transparency metrics, locality impact figures, and donor reports.

```mermaid
erDiagram
    IMPACT_METRIC_CATALOG {
        varchar metric_key PK "e.g. active_helpers, requests_fulfilled, needs_verified"
        varchar display_name
        text description
        varchar unit "count, currency, hours"
        text_array source_event_types
        boolean active
        timestamp updated_at
    }

    IMPACT_METRIC_SNAPSHOTS {
        uuid id PK
        varchar metric_key FK "References IMPACT_METRIC_CATALOG(metric_key)"
        varchar period "DAILY, WEEKLY, MONTHLY, LIFETIME"
        varchar locality
        varchar category
        double value
        timestamp computed_at
    }

    IMPACT_OUTCOMES {
        uuid id PK
        uuid aggregate_id
        varchar outcome_type
        varchar status
        uuid beneficiary_id
        varchar locality
        varchar category
        double value
        text evidence_uri
        timestamp recorded_at
    }

    IMPACT_CONTRIBUTIONS {
        uuid id PK
        uuid contributor_id
        uuid aggregate_id
        varchar contribution_type
        varchar locality
        varchar category
        double value
        timestamp recorded_at
    }

    IMPACT_AUDIT_ENTRIES {
        uuid id PK
        uuid actor_id
        uuid aggregate_id
        varchar action
        text details
        boolean anomaly "Default: FALSE"
        timestamp created_at
    }

    IMPACT_GOALS {
        uuid id PK
        varchar metric_key FK "References IMPACT_METRIC_CATALOG(metric_key)"
        double target_value
        varchar period
        varchar locality
        timestamp due_at
        boolean active
        timestamp created_at
    }

    IMPACT_REPORTS {
        uuid id PK
        varchar title
        varchar audience "PUBLIC, DONORS, GOVERNMENT, REGULATOR"
        varchar period
        varchar locality
        text content
        timestamp generated_at
    }

    IMPACT_EVENTS {
        uuid id PK
        varchar source_service
        varchar event_type
        uuid aggregate_id
        uuid actor_id
        varchar locality
        varchar category
        double numeric_value
        text payload
        timestamp occurred_at
        timestamp collected_at
    }

    IMPACT_METRIC_CATALOG ||--o{ IMPACT_METRIC_SNAPSHOTS : "1:N snapshots"
    IMPACT_METRIC_CATALOG ||--o{ IMPACT_GOALS : "1:N target goals"
```

---

## 4. Cross-Entity Cardinality & Relational Constraints

| Parent Entity | Child Entity | Cardinality | Foreign Key Column | On Delete | Description |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `users` | `user_preferences` | 1 : 0..1 | `user_id` | CASCADE | User settings, notification channels, privacy consent |
| `users` | `user_addresses` | 1 : 0..1 | `user_id` | CASCADE | Physical address, coordinates, service radius |
| `users` | `kyc_documents` | 1 : 0..N | `user_id` | CASCADE | Uploaded ID cards and proof documents |
| `users` | `trust_signals` | 1 : 0..N | `user_id` | CASCADE | Incremental trust adjustments |
| `users` | `user_sessions` | 1 : 0..N | `user_id` | CASCADE | Authentication sessions and OTP tokens |
| `users` | `need_requests` | 1 : 0..N | `beneficiary_id` | RESTRICT | Requests submitted by beneficiaries |
| `users` | `commitments` | 1 : 0..N | `helper_id` | RESTRICT | Volunteer assistance pledges |
| `need_requests` | `commitments` | 1 : 0..N | `need_id` | RESTRICT | Helper commitments tied to a need |
| `commitments` | `fulfillment_records` | 1 : 0..1 | `commitment_id` | RESTRICT | Fulfillment proof and beneficiary confirmation |
| `verification_cases` | `verification_documents`| 1 : 0..N | `case_id` | CASCADE | Documents under review for verification |
| `verification_cases` | `verification_assignments`| 1 : 0..N | `case_id` | CASCADE | Field agents / verifiers assigned |
| `verification_cases` | `verification_field_checks`| 1 : 0..N | `case_id` | CASCADE | On-site inspections and GPS notes |
| `verification_cases` | `verification_evidence`| 1 : 0..N | `case_id` | CASCADE | Photos, notes, and auxiliary proofs |
| `notification_jobs` | `notification_delivery_logs`| 1 : 0..N | `job_id` | CASCADE | Multi-provider delivery attempts |
| `impact_metric_catalog` | `impact_metric_snapshots`| 1 : 0..N | `metric_key`| RESTRICT | Aggregated impact metrics over time |
| `impact_metric_catalog` | `impact_goals` | 1 : 0..N | `metric_key`| RESTRICT | Target goals defined for regions/metrics |

---

## 5. Domain Enums and State Lifecycles

### 5.1 User Role & Lifecycle State
```text
[REGISTERED] ---> (Complete Profile) ---> [PROFILE_COMPLETED]
     |                                           |
     v                                           v
[SUSPENDED] <--- (Fraud / Violations) <--- [KYC_PENDING] ---> (KYC Approval) ---> [ACTIVE]
```
- **Role**: `HELPER`, `BENEFICIARY`, `VERIFIER`, `ORGANIZATION`, `ADMIN`
- **OnboardingStatus**: `REGISTERED`, `PROFILE_COMPLETED`, `KYC_PENDING`, `ACTIVE`, `SUSPENDED`
- **KycStatus**: `NOT_STARTED`, `IN_REVIEW`, `APPROVED`, `REJECTED`

### 5.2 Need Request Lifecycle State
```text
[SUBMITTED] ---> [UNDER_REVIEW] ---> [VERIFIED] ---> [MATCHED] ---> [CLOSED]
     |                 |                 |              |
     v                 v                 v              v
[CANCELLED]       [ESCALATED]       [ESCALATED]    [CANCELLED]
```
- **NeedCategory**: `MEDICAL`, `FOOD_SHELTER`, `EDUCATION`, `LEGAL`, `LIVELIHOOD`
- **Urgency**: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- **NeedStatus**: `SUBMITTED`, `UNDER_REVIEW`, `VERIFIED`, `MATCHED`, `ESCALATED`, `CLOSED`, `CANCELLED`
- **CommitmentStatus**: `ACTIVE`, `CANCELLED`, `COMPLETED`
- **FulfillmentStatus**: `IN_PROGRESS`, `CONFIRMED`
