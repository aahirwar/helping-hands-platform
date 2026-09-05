CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    role VARCHAR(32) NOT NULL,
    display_name VARCHAR(160) NOT NULL,
    phone VARCHAR(32) NOT NULL UNIQUE,
    email VARCHAR(255),
    locality VARCHAR(160) NOT NULL,
    help_areas TEXT[] NOT NULL DEFAULT '{}',
    trust_score INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE users ADD COLUMN IF NOT EXISTS help_areas TEXT[] NOT NULL DEFAULT '{}';

CREATE TABLE IF NOT EXISTS need_requests (
    id UUID PRIMARY KEY,
    beneficiary_id UUID NOT NULL REFERENCES users(id),
    category VARCHAR(64) NOT NULL,
    description TEXT NOT NULL,
    urgency VARCHAR(32) NOT NULL,
    locality VARCHAR(160) NOT NULL,
    status VARCHAR(32) NOT NULL,
    documents TEXT[] NOT NULL DEFAULT '{}',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    available_from TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE need_requests ADD COLUMN IF NOT EXISTS documents TEXT[] NOT NULL DEFAULT '{}';
ALTER TABLE need_requests ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE need_requests ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
ALTER TABLE need_requests ADD COLUMN IF NOT EXISTS available_from TIMESTAMP;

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
