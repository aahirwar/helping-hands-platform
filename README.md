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

## Local Docker Testing on macOS

Install Docker Desktop for Mac, open it, and wait until the Docker engine is
running:

```bash
docker version
docker compose version
```

From the repository root, copy the example environment file:

```bash
cp .env.example .env
```

Build and start the local Docker stack from the repository root:

```bash
docker compose config --quiet
docker compose build --parallel
docker compose up -d
docker compose ps
```

This starts PostgreSQL, Redis, MinIO, the API gateway, and all backend
services. Database tables are initialized automatically.

- PostgreSQL on `localhost:5432`
- Redis on `localhost:6379`
- MinIO object storage on `localhost:9000`
- MinIO console on `localhost:9001`

Check service health:

```bash
curl http://localhost:8180/api/v1/health
curl http://localhost:8181/api/v1/health
curl http://localhost:8183/api/v1/health
curl http://localhost:8184/api/v1/health
curl http://localhost:8185/api/v1/health
curl http://localhost:8186/api/v1/health
curl http://localhost:8187/api/v1/health
curl http://localhost:8188/api/v1/health
curl http://localhost:8189/api/v1/health
```

View logs while testing:

```bash
docker compose logs -f --tail=100 api-gateway
docker compose logs -f verification-service
```

Stop the stack:

```bash
docker compose down
```

Reset containers and local database/storage data:

```bash
docker compose down -v
```

If Docker cannot connect to its daemon, start Docker Desktop and retry. The
provided Java and Maven images support standard macOS arm64 and amd64 hosts.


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
