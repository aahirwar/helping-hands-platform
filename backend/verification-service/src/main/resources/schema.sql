CREATE TABLE IF NOT EXISTS verification_cases (
    id UUID PRIMARY KEY,
    subject_type VARCHAR(32) NOT NULL,
    subject_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    reviewer_id UUID,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS verification_type VARCHAR(32) NOT NULL DEFAULT 'NEED';
ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS requested_by UUID;
ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS priority VARCHAR(16) NOT NULL DEFAULT 'NORMAL';
ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS sla_due_at TIMESTAMP;
ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS trust_score INTEGER;
ALTER TABLE verification_cases ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE TABLE IF NOT EXISTS verification_documents (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES verification_cases(id) ON DELETE CASCADE,
    document_type VARCHAR(64) NOT NULL,
    document_uri TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    reviewer_id UUID,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_assignments (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES verification_cases(id) ON DELETE CASCADE,
    verifier_id UUID NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_field_checks (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES verification_cases(id) ON DELETE CASCADE,
    verifier_id UUID,
    outcome VARCHAR(32) NOT NULL,
    notes TEXT,
    location VARCHAR(255),
    checked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_evidence (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES verification_cases(id) ON DELETE CASCADE,
    evidence_type VARCHAR(64) NOT NULL,
    evidence_uri TEXT NOT NULL,
    submitted_by UUID,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_audit_logs (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES verification_cases(id) ON DELETE CASCADE,
    actor_id UUID,
    action VARCHAR(80) NOT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS verification_domain_events (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_verification_cases_status ON verification_cases(status);
CREATE INDEX IF NOT EXISTS idx_verification_cases_subject ON verification_cases(subject_type, subject_id);
CREATE INDEX IF NOT EXISTS idx_verification_events_published ON verification_domain_events(published, created_at);
