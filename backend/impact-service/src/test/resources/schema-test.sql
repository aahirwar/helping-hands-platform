CREATE TABLE IF NOT EXISTS impact_events (
    id UUID PRIMARY KEY,
    source_service VARCHAR(120) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    aggregate_id UUID,
    actor_id UUID,
    locality VARCHAR(160),
    category VARCHAR(80),
    numeric_value DOUBLE PRECISION,
    payload TEXT NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    collected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_metric_catalog (
    metric_key VARCHAR(120) PRIMARY KEY,
    display_name VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    unit VARCHAR(40) NOT NULL,
    source_event_types TEXT ARRAY DEFAULT ARRAY[],
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_metric_snapshots (
    id UUID PRIMARY KEY,
    metric_key VARCHAR(120) NOT NULL REFERENCES impact_metric_catalog(metric_key),
    period VARCHAR(32) NOT NULL,
    locality VARCHAR(160),
    category VARCHAR(80),
    value DOUBLE PRECISION NOT NULL,
    computed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_outcomes (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    outcome_type VARCHAR(120) NOT NULL,
    status VARCHAR(32) NOT NULL,
    beneficiary_id UUID,
    locality VARCHAR(160),
    category VARCHAR(80),
    value DOUBLE PRECISION NOT NULL DEFAULT 1,
    evidence_uri TEXT,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_contributions (
    id UUID PRIMARY KEY,
    contributor_id UUID NOT NULL,
    aggregate_id UUID,
    contribution_type VARCHAR(120) NOT NULL,
    locality VARCHAR(160),
    category VARCHAR(80),
    value DOUBLE PRECISION NOT NULL DEFAULT 1,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_audit_entries (
    id UUID PRIMARY KEY,
    actor_id UUID,
    aggregate_id UUID,
    action VARCHAR(120) NOT NULL,
    details TEXT NOT NULL,
    anomaly BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_reports (
    id UUID PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    audience VARCHAR(80) NOT NULL,
    period VARCHAR(32) NOT NULL,
    locality VARCHAR(160),
    content TEXT NOT NULL,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_goals (
    id UUID PRIMARY KEY,
    metric_key VARCHAR(120) NOT NULL REFERENCES impact_metric_catalog(metric_key),
    target_value DOUBLE PRECISION NOT NULL,
    period VARCHAR(32) NOT NULL,
    locality VARCHAR(160),
    due_at TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS impact_published_metrics (
    id UUID PRIMARY KEY,
    event_type VARCHAR(120) NOT NULL,
    metric_key VARCHAR(120),
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

MERGE INTO impact_metric_catalog KEY(metric_key)
VALUES
    ('helpers_onboarded', 'Helpers Onboarded', 'Helpers, donors, volunteers, lawyers, teachers, and organizations onboarded.', 'count', ARRAY['UserCreated', 'UserActivated'], TRUE, CURRENT_TIMESTAMP),
    ('active_helpers', 'Active Helpers', 'Helpers with recent matching, commitment, or fulfillment activity.', 'count', ARRAY['MatchGenerated', 'HelperCommitted', 'NeedCommitmentCreated'], TRUE, CURRENT_TIMESTAMP),
    ('needs_submitted', 'Needs Submitted', 'Help requests submitted by beneficiaries.', 'count', ARRAY['NeedSubmitted'], TRUE, CURRENT_TIMESTAMP),
    ('needs_verified', 'Needs Verified', 'Need requests approved or verified by community verification flow.', 'count', ARRAY['NeedVerified', 'NeedVerificationRecorded'], TRUE, CURRENT_TIMESTAMP),
    ('requests_fulfilled', 'Requests Fulfilled', 'Need requests closed or fulfilled.', 'count', ARRAY['CaseClosed', 'NeedClosed', 'FulfillmentConfirmed'], TRUE, CURRENT_TIMESTAMP),
    ('matches_generated', 'Matches Generated', 'Helper-to-need matches produced by matching workflows.', 'count', ARRAY['MatchGenerated'], TRUE, CURRENT_TIMESTAMP),
    ('delivery_reach', 'Notification Reach', 'Notification messages delivered or accepted for delivery.', 'count', ARRAY['NotificationDelivered', 'NotificationSent'], TRUE, CURRENT_TIMESTAMP),
    ('audit_anomalies', 'Audit Anomalies', 'Transparency or trust and safety anomalies detected.', 'count', ARRAY['RiskBlockAlert', 'FraudAlert'], TRUE, CURRENT_TIMESTAMP);
