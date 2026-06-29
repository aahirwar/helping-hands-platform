# Helping Hands Platform

Connecting genuine helping hands to needy people in their locality.

This starter project is generated from the high-level architecture diagram. It defines the first project structure, service boundaries, storage choices, API contract, domain events, and local infrastructure placeholders.

## Architecture Layers

| Layer | Modules |
| --- | --- |
| Access Layer | Web portal, mobile app, WhatsApp bot, voice/IVR, help kiosk |
| API Gateway & Security | Authentication, authorization, rate limiting, encryption, audit logs |
| Core Services | User, need management, verification, matching, trust/fraud, notification |
| Verification & Trust | Identity, document, community, AI/ML checks, trust score |
| Matching & Communication | Helper ranking, communication hub, offers and commitments |
| Fulfillment & Tracking | Delivery tracking, proof, beneficiary confirmation, case closure |
| Impact & Transparency | Impact dashboard, public reports, ratings, reviews |
| Data & Storage | PostgreSQL, object storage, analytics/logs, Redis |

## Project Structure

```text
helping-hands-platform/
  apps/
    web-portal/
    mobile-app/
    whatsapp-bot/
    voice-ivr/
    help-kiosk/
  backend/
    api-gateway/
    user-service/
    need-management-service/
    verification-service/
    matching-engine/
    trust-fraud-service/
    notification-service/
    fulfillment-service/
    impact-service/
  shared/
    api-contracts/openapi.yaml
    domain-events/events.md
  data/
    postgres/schema.sql
    object-storage/
    analytics/
    redis/
  infra/
    docker/docker-compose.yml
    kubernetes/
    observability/
  docs/
    architecture.md
    data-model.md
```

## User Roles

- Helping Hands: donors, volunteers, experts, NGOs, service providers, and organizations.
- Beneficiaries: needy individuals or families submitting requests.
- Verifiers: NGOs, citizens, social workers, and authorized reviewers.
- Admins: platform operators handling policy, moderation, and escalations.

## Core Scenarios

- Medical help: surgery, treatment, medicine, blood, and hospital bills.
- Food and shelter: daily meals, ration, shelter, and clothing.
- Education support: school fees, books, tuition, scholarships, and digital learning.
- Legal assistance: legal advice, court representation, and documentation.
- Livelihood support: job assistance, skill training, and small business support.

## Local Infrastructure

Copy the example environment file before running local services:

```bash
cp .env.example .env
```

Start storage dependencies:

```bash
cd infra/docker
docker compose up -d
```

This starts:

- PostgreSQL on `localhost:5432`
- Redis on `localhost:6379`
- MinIO object storage on `localhost:9000`
- MinIO console on `localhost:9001`

Apply the starter database schema:

```bash
psql postgresql://helping_hands:change-me@localhost:5432/helping_hands -f ../../data/postgres/schema.sql
```

## API Contract

The first OpenAPI draft is in [shared/api-contracts/openapi.yaml](shared/api-contracts/openapi.yaml). It covers:

- User registration
- Need submission and search
- Need verification
- Helper matching
- Commitments
- Fulfillment confirmation
- Impact summary

## Event Contract

The first domain events are documented in [shared/domain-events/events.md](shared/domain-events/events.md). Use these events to keep services loosely coupled as implementation begins.

## Suggested Implementation Order

1. Build the API gateway with request validation, auth middleware, audit logging, and rate limits.
2. Implement user registration and role-based profiles.
3. Implement need submission, document metadata, and request status tracking.
4. Add verification workflows with manual review states.
5. Implement matching with a simple weighted score before introducing ML.
6. Add notification adapters for SMS, WhatsApp, email, push, and IVR.
7. Add fulfillment tracking, proof upload, confirmation, and case closure.
8. Build impact dashboards and public transparency summaries.

## Security Notes

- Store documents only in secure object storage and keep database records to metadata and access references.
- Audit all verification decisions, document access, role changes, commitments, and case closures.
- Keep fraud signals explainable for manual review.
- Use short-lived tokens for sessions, upload URLs, and OTP flows.
- Treat beneficiary identity and need details as sensitive data.

