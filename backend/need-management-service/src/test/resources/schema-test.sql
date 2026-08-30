CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    role VARCHAR(32) NOT NULL,
    display_name VARCHAR(160) NOT NULL,
    phone VARCHAR(32) NOT NULL UNIQUE,
    email VARCHAR(255),
    locality VARCHAR(160) NOT NULL,
    help_areas TEXT ARRAY DEFAULT ARRAY[],
    trust_score INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS need_requests (
    id UUID PRIMARY KEY,
    beneficiary_id UUID NOT NULL REFERENCES users(id),
    category VARCHAR(64) NOT NULL,
    description TEXT NOT NULL,
    urgency VARCHAR(32) NOT NULL,
    locality VARCHAR(160) NOT NULL,
    status VARCHAR(32) NOT NULL,
    documents TEXT ARRAY DEFAULT ARRAY[],
    priority_score INTEGER NOT NULL DEFAULT 0,
    assigned_team VARCHAR(120),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    available_from TIMESTAMP,
    sla_due_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_cases (
    id UUID PRIMARY KEY,
    subject_type VARCHAR(32) NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    reviewer_id UUID REFERENCES users(id),
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS commitments (
    id UUID PRIMARY KEY,
    need_id UUID NOT NULL REFERENCES need_requests(id),
    helper_id UUID NOT NULL REFERENCES users(id),
    commitment_type VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS fulfillment_records (
    id UUID PRIMARY KEY,
    commitment_id UUID NOT NULL REFERENCES commitments(id),
    proof_uri TEXT,
    beneficiary_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL,
    closed_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS need_audit_logs (
    id UUID PRIMARY KEY,
    need_id UUID NOT NULL REFERENCES need_requests(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES users(id),
    action VARCHAR(80) NOT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS need_domain_events (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
