CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS notification_device_tokens (
    user_id UUID NOT NULL,
    token TEXT NOT NULL,
    platform VARCHAR(16) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, token)
);

CREATE TABLE IF NOT EXISTS notification_templates (
    id UUID PRIMARY KEY,
    template_key VARCHAR(120) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    language VARCHAR(16) NOT NULL DEFAULT 'en',
    subject VARCHAR(255),
    body TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (template_key, channel, language)
);

CREATE TABLE IF NOT EXISTS notification_jobs (
    id UUID PRIMARY KEY,
    source_event_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    aggregate_id UUID,
    recipient_user_id UUID,
    recipient_phone VARCHAR(32),
    recipient_email VARCHAR(255),
    recipient_device_token TEXT,
    recipient_display_name VARCHAR(160),
    channel VARCHAR(32) NOT NULL,
    template_key VARCHAR(120) NOT NULL,
    language VARCHAR(16) NOT NULL DEFAULT 'en',
    subject VARCHAR(255),
    message TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 3,
    provider_message_id VARCHAR(160),
    failure_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_delivery_logs (
    id UUID PRIMARY KEY,
    job_id UUID NOT NULL REFERENCES notification_jobs(id) ON DELETE CASCADE,
    channel VARCHAR(32) NOT NULL,
    provider VARCHAR(80) NOT NULL,
    status VARCHAR(32) NOT NULL,
    provider_message_id VARCHAR(160),
    detail TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_event_queue (
    id UUID PRIMARY KEY,
    aggregate_id UUID,
    event_type VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NOT NULL,
    failure_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_dlq (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    event_type VARCHAR(120),
    payload TEXT NOT NULL,
    reason TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'NeedSubmitted', channel, 'en', 'Need request received',
       'Hello {{displayName}}, your need request {{aggregateId}} has been received. We will notify you as verification progresses.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'NeedVerified', channel, 'en', 'Need verified',
       'Hello {{displayName}}, need {{aggregateId}} has been verified and is ready for matching with local helpers.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'MatchGenerated', channel, 'en', 'Helper match found',
       'Hello {{displayName}}, we found a helper match for {{aggregateId}}. Please review the assignment in Helping Hands.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'HelperCommitted', channel, 'en', 'Helper committed',
       'Hello {{displayName}}, a helper has committed to support {{aggregateId}}. We will keep you updated.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'RiskBlockAlert', channel, 'en', 'Case needs review',
       'Hello {{displayName}}, case {{aggregateId}} has a trust and safety alert and needs review before outreach continues.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;

INSERT INTO notification_templates (id, template_key, channel, language, subject, body)
SELECT gen_random_uuid(), 'CaseClosed', channel, 'en', 'Case closed',
       'Hello {{displayName}}, case {{aggregateId}} is now closed. Thank you for using Helping Hands.'
FROM (VALUES ('SMS'), ('WHATSAPP'), ('PUSH')) AS channels(channel)
ON CONFLICT (template_key, channel, language) DO NOTHING;
