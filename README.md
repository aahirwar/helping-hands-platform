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

## Quick Start (Start All Services)

Launch Docker Desktop, then run:

```bash
./start-all.sh
```

This single command:
1. Validates prerequisites (Docker & Docker Compose).
2. Sets up `.env` from `.env.example` if needed.
3. Starts the infrastructure tier (PostgreSQL, Redis, MinIO) and waits for health checks.
4. Builds and launches all 9 backend microservices + Edge API Gateway.
5. Polls health endpoints and presents an interactive status dashboard.

### Other Useful Startup Commands

```bash
./start-all.sh --no-build       # Fast start using existing container images
./start-all.sh --infra-only     # Start only DB, Redis, and MinIO for local IDE development
./scripts/check-health.sh       # Run health probes on all 9 microservices
./stop-all.sh                   # Gracefully stop all platform containers
./stop-all.sh --clean           # Stop all containers and reset database/storage volumes
```

## Microservice & Port Matrix

- **PostgreSQL**: `localhost:5432`
- **Redis**: `localhost:6379`
- **MinIO Object Storage**: `localhost:9000` (API), `localhost:9001` (Console)
- **API Gateway**: `http://localhost:8180`
- **User Service**: `http://localhost:8181`
- **Need Management Service**: `http://localhost:8183`
- **Verification Service**: `http://localhost:8184`
- **Matching Engine**: `http://localhost:8185`
- **Trust & Fraud Service**: `http://localhost:8186`
- **Fulfillment Service**: `http://localhost:8187`
- **Notification Service**: `http://localhost:8188`
- **Impact Service**: `http://localhost:8189`

View logs while testing:

```bash
docker compose logs -f --tail=100 api-gateway
docker compose logs -f user-service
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
