# Initial Data Model

## Core Entities

| Entity | Purpose |
| --- | --- |
| User | Common account record for helpers, beneficiaries, verifiers, admins, and organizations. |
| HelperProfile | Skills, categories, service locality, availability, and impact history. |
| BeneficiaryProfile | Contact preferences, locality, and verified identity status. |
| NeedRequest | Category, description, urgency, location, requested amount/resources, and lifecycle status. |
| VerificationCase | Identity/document/community checks tied to a user or need. |
| MatchRecommendation | Ranked helper candidates with score breakdown and decision state. |
| Commitment | Helper offer to fulfill a need with expected time, resource, or payment details. |
| FulfillmentRecord | Delivery status, proof metadata, beneficiary confirmation, and closure notes. |
| TrustScore | Score, confidence level, contributing signals, and review status. |
| AuditLog | Security-sensitive action trail for compliance and dispute review. |

## Storage Split

- PostgreSQL stores transactional data: users, needs, matches, commitments, transactions, and audit logs.
- Object storage stores documents, images, videos, receipts, proofs, and verification artifacts.
- Analytics storage stores aggregate reports, operational dashboards, and long-retention logs.
- Redis stores sessions, rate-limit counters, OTP state, and short-lived workflow locks.

