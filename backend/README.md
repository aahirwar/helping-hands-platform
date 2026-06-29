# Backend Services

Each backend folder represents one bounded context from the architecture. The `service.yaml` files describe ownership and responsibilities before framework-specific code is added.

Recommended first implementation choices:

- API style: REST through the API gateway, documented in OpenAPI.
- Internal communication: domain events plus direct calls only where latency requires it.
- Database: PostgreSQL for transactional records.
- Cache/session state: Redis.
- Document storage: object storage with short-lived signed URLs.
