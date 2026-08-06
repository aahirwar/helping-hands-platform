package org.helpinghands.needs;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

enum Role { HELPER, BENEFICIARY, VERIFIER, ORGANIZATION, ADMIN }
enum NeedCategory { MEDICAL, FOOD_SHELTER, EDUCATION, LEGAL, LIVELIHOOD }
enum Urgency { LOW, MEDIUM, HIGH, CRITICAL }
enum NeedStatus { SUBMITTED, UNDER_REVIEW, VERIFIED, MATCHED, ESCALATED, CLOSED, CANCELLED }
enum VerificationStatus { IN_REVIEW, APPROVED, REJECTED }
enum CommitmentStatus { ACTIVE, CANCELLED, COMPLETED }
enum FulfillmentStatus { IN_PROGRESS, CONFIRMED }

record CreateNeedRequest(
        @NotNull UUID beneficiaryId,
        @NotNull NeedCategory category,
        @NotBlank String description,
        @NotNull Urgency urgency,
        @NotBlank String locality,
        List<String> documents,
        Double latitude,
        Double longitude,
        Instant availableFrom
) { }

record UpdateNeedStatusRequest(@NotNull NeedStatus status, UUID actorId, String notes) { }

record AssignNeedRequest(@NotBlank String assignedTeam, UUID actorId, String notes) { }

record EvidenceRequest(@NotBlank String documentUri, UUID actorId, String notes) { }

record EscalateNeedRequest(UUID actorId, String reason) { }

record VerificationRequest(VerificationStatus status, UUID reviewerId, String notes) { }

record CreateCommitmentRequest(@NotNull UUID needId, @NotNull UUID helperId, @NotBlank String commitmentType) { }

record ConfirmFulfillmentRequest(String proofUri) { }

record NeedRequest(
        UUID id,
        UUID beneficiaryId,
        NeedCategory category,
        String description,
        Urgency urgency,
        String locality,
        NeedStatus status,
        List<String> documents,
        int priorityScore,
        String assignedTeam,
        Double latitude,
        Double longitude,
        Instant availableFrom,
        Instant slaDueAt,
        Instant createdAt,
        Instant updatedAt
) { }

record UserProfile(
        UUID id,
        Role role,
        String displayName,
        String phone,
        String email,
        String locality,
        List<String> helpAreas,
        int trustScore
) { }

record VerificationCase(UUID id, String subjectType, UUID subjectId, VerificationStatus status, UUID reviewerId, String notes, Instant createdAt) { }

record HelperMatch(UUID helperId, String displayName, int score, String reason) { }

record Commitment(UUID id, UUID needId, UUID helperId, String commitmentType, CommitmentStatus status, Instant createdAt) { }

record FulfillmentRecord(UUID id, UUID commitmentId, String proofUri, boolean beneficiaryConfirmed, FulfillmentStatus status, Instant closedAt) { }

record NeedAuditLog(UUID id, UUID needId, UUID actorId, String action, String details, Instant createdAt) { }

record NeedDomainEvent(UUID id, UUID aggregateId, String eventType, String payload, boolean published, Instant createdAt) { }

record NeedSummary(
        NeedRequest need,
        List<NeedAuditLog> auditLogs,
        List<NeedDomainEvent> events
) { }

record ImpactSummary(long totalUsers, long totalNeeds, long verifiedNeeds, long commitments, long closedCases) { }

record NeedSearch(
        NeedStatus status,
        NeedCategory category,
        Urgency urgency,
        String locality,
        @Min(1) @Max(200) Integer limit
) { }
