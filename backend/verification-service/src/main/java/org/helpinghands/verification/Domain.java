package org.helpinghands.verification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

enum VerificationStatus { IN_REVIEW, APPROVED, REJECTED }
enum VerificationType { IDENTITY, DOCUMENT, COMMUNITY, NEED }
enum VerificationPriority { LOW, NORMAL, HIGH, CRITICAL }
enum DocumentStatus { PENDING, VALID, INVALID, NEEDS_MORE_INFO }
enum FieldCheckOutcome { PASSED, FAILED, INCONCLUSIVE }

record CreateVerificationRequest(
        @NotBlank String subjectType,
        @NotNull UUID subjectId,
        @NotNull VerificationType verificationType,
        UUID requestedBy,
        VerificationPriority priority,
        List<DocumentRequest> documents,
        String notes
) { }

record DocumentRequest(
        @NotBlank String documentType,
        @NotBlank String documentUri
) { }

record AddDocumentRequest(
        @NotBlank String documentType,
        @NotBlank String documentUri
) { }

record DocumentReviewRequest(
        @NotNull DocumentStatus status,
        UUID reviewerId,
        String notes
) { }

record AssignVerifierRequest(@NotNull UUID verifierId) { }

record FieldCheckRequest(
        UUID verifierId,
        @NotNull FieldCheckOutcome outcome,
        String notes,
        String location
) { }

record EvidenceRequest(
        @NotBlank String evidenceType,
        @NotBlank String evidenceUri,
        UUID submittedBy,
        String notes
) { }

record VerificationDecisionRequest(
        @NotNull VerificationStatus status,
        UUID reviewerId,
        String notes
) { }

record EscalateVerificationRequest(UUID actorId, String reason) { }

record VerificationCase(
        UUID id,
        String subjectType,
        UUID subjectId,
        VerificationType verificationType,
        VerificationStatus status,
        UUID requestedBy,
        UUID reviewerId,
        VerificationPriority priority,
        Instant slaDueAt,
        Integer trustScore,
        String notes,
        Instant createdAt,
        Instant updatedAt
) { }

record VerificationDocument(
        UUID id,
        UUID caseId,
        String documentType,
        String documentUri,
        DocumentStatus status,
        UUID reviewerId,
        String notes,
        Instant createdAt,
        Instant reviewedAt
) { }

record VerificationAssignment(UUID id, UUID caseId, UUID verifierId, Instant assignedAt, Instant completedAt) { }

record FieldCheck(
        UUID id,
        UUID caseId,
        UUID verifierId,
        FieldCheckOutcome outcome,
        String notes,
        String location,
        Instant checkedAt
) { }

record VerificationEvidence(
        UUID id,
        UUID caseId,
        String evidenceType,
        String evidenceUri,
        UUID submittedBy,
        String notes,
        Instant createdAt
) { }

record VerificationAuditLog(UUID id, UUID caseId, UUID actorId, String action, String details, Instant createdAt) { }

record VerificationDomainEvent(UUID id, UUID aggregateId, String eventType, String payload, boolean published, Instant createdAt) { }

record VerificationSummary(
        VerificationCase verificationCase,
        List<VerificationDocument> documents,
        List<VerificationAssignment> assignments,
        List<FieldCheck> fieldChecks,
        List<VerificationEvidence> evidence,
        List<VerificationAuditLog> auditLogs,
        List<VerificationDomainEvent> events
) { }
