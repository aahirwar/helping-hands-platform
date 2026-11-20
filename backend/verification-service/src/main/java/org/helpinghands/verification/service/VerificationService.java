package org.helpinghands.verification.service;

import org.helpinghands.verification.model.AddDocumentRequest;
import org.helpinghands.verification.model.AssignVerifierRequest;
import org.helpinghands.verification.model.CreateVerificationRequest;
import org.helpinghands.verification.model.DocumentReviewRequest;
import org.helpinghands.verification.model.DocumentStatus;
import org.helpinghands.verification.model.EscalateVerificationRequest;
import org.helpinghands.verification.model.EvidenceRequest;
import org.helpinghands.verification.model.FieldCheck;
import org.helpinghands.verification.model.FieldCheckRequest;
import org.helpinghands.verification.model.VerificationAssignment;
import org.helpinghands.verification.model.VerificationAuditLog;
import org.helpinghands.verification.model.VerificationCase;
import org.helpinghands.verification.model.VerificationDecisionRequest;
import org.helpinghands.verification.model.VerificationDocument;
import org.helpinghands.verification.model.VerificationDomainEvent;
import org.helpinghands.verification.model.VerificationEvidence;
import org.helpinghands.verification.model.VerificationPriority;
import org.helpinghands.verification.model.VerificationStatus;
import org.helpinghands.verification.model.VerificationSummary;
import org.helpinghands.verification.repository.VerificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class VerificationService {
    private final VerificationRepository repository;

    public VerificationService(VerificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public VerificationSummary create(CreateVerificationRequest request) {
        Instant now = Instant.now();
        VerificationPriority priority = request.priority() == null ? VerificationPriority.NORMAL : request.priority();
        VerificationCase verificationCase = new VerificationCase(
                UUID.randomUUID(),
                request.subjectType().trim().toUpperCase(),
                request.subjectId(),
                request.verificationType(),
                VerificationStatus.IN_REVIEW,
                request.requestedBy(),
                null,
                priority,
                now.plus(slaFor(priority)),
                null,
                clean(request.notes()),
                now,
                now
        );
        repository.createCase(verificationCase);
        audit(verificationCase.id(), request.requestedBy(), "VERIFICATION_REQUESTED", "Verification intake completed");
        event(verificationCase.id(), "VerificationRequested",
                "{\"subjectType\":\"" + escape(verificationCase.subjectType()) + "\",\"subjectId\":\"" + verificationCase.subjectId() + "\"}");

        if (request.documents() != null) {
            request.documents().forEach(document -> addDocument(verificationCase.id(),
                    new AddDocumentRequest(document.documentType(), document.documentUri())));
        }
        return get(verificationCase.id());
    }

    public VerificationSummary get(UUID caseId) {
        VerificationCase verificationCase = find(caseId);
        return new VerificationSummary(
                verificationCase,
                repository.documents(caseId),
                repository.assignments(caseId),
                repository.fieldChecks(caseId),
                repository.evidence(caseId),
                repository.audits(caseId),
                repository.events(caseId));
    }

    public List<VerificationCase> list(VerificationStatus status) {
        return repository.listCases(status);
    }

    @Transactional
    public VerificationDocument addDocument(UUID caseId, AddDocumentRequest request) {
        find(caseId);
        VerificationDocument document = new VerificationDocument(
                UUID.randomUUID(), caseId, request.documentType().trim(), request.documentUri().trim(),
                DocumentStatus.PENDING, null, null, Instant.now(), null);
        repository.addDocument(document);
        audit(caseId, null, "DOCUMENT_SUBMITTED", document.documentType());
        return document;
    }

    @Transactional
    public VerificationDocument reviewDocument(UUID caseId, UUID documentId, DocumentReviewRequest request) {
        find(caseId);
        VerificationDocument document = repository.documents(caseId).stream()
                .filter(candidate -> candidate.id().equals(documentId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verification document not found"));
        Instant reviewedAt = Instant.now();
        String notes = clean(request.notes());
        repository.reviewDocument(documentId, request.status(), request.reviewerId(), notes, reviewedAt);
        audit(caseId, request.reviewerId(), "DOCUMENT_REVIEWED", request.status().name());
        return new VerificationDocument(document.id(), document.caseId(), document.documentType(), document.documentUri(),
                request.status(), request.reviewerId(), notes, document.createdAt(), reviewedAt);
    }

    @Transactional
    public VerificationAssignment assign(UUID caseId, AssignVerifierRequest request) {
        VerificationCase current = find(caseId);
        VerificationAssignment assignment = new VerificationAssignment(
                UUID.randomUUID(), caseId, request.verifierId(), Instant.now(), null);
        repository.addAssignment(assignment);
        updateCase(current, current.status(), request.verifierId(), current.trustScore(), current.notes());
        audit(caseId, request.verifierId(), "VERIFIER_ASSIGNED", request.verifierId().toString());
        event(caseId, "VerificationAssigned", "{\"verifierId\":\"" + request.verifierId() + "\"}");
        return assignment;
    }

    @Transactional
    public FieldCheck addFieldCheck(UUID caseId, FieldCheckRequest request) {
        find(caseId);
        FieldCheck check = new FieldCheck(UUID.randomUUID(), caseId, request.verifierId(), request.outcome(),
                clean(request.notes()), clean(request.location()), Instant.now());
        repository.addFieldCheck(check);
        audit(caseId, request.verifierId(), "FIELD_CHECK_RECORDED", request.outcome().name());
        return check;
    }

    @Transactional
    public VerificationEvidence addEvidence(UUID caseId, EvidenceRequest request) {
        find(caseId);
        VerificationEvidence evidence = new VerificationEvidence(UUID.randomUUID(), caseId,
                request.evidenceType().trim(), request.evidenceUri().trim(), request.submittedBy(),
                clean(request.notes()), Instant.now());
        repository.addEvidence(evidence);
        audit(caseId, request.submittedBy(), "EVIDENCE_ADDED", evidence.evidenceType());
        return evidence;
    }

    @Transactional
    public VerificationSummary decide(UUID caseId, VerificationDecisionRequest request) {
        VerificationCase current = find(caseId);
        if (current.status() != VerificationStatus.IN_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Verification case is already decided");
        }
        if (request.status() == VerificationStatus.IN_REVIEW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision status must be APPROVED or REJECTED");
        }
        int trustScore = calculateTrustScore(request.status());
        VerificationCase updated = new VerificationCase(
                current.id(), current.subjectType(), current.subjectId(), current.verificationType(),
                request.status(), current.requestedBy(), request.reviewerId(), current.priority(),
                current.slaDueAt(), trustScore, clean(request.notes()), current.createdAt(), Instant.now());
        repository.updateCase(updated);
        audit(caseId, request.reviewerId(), "VERIFICATION_DECIDED", request.status().name() + details(request.notes()));
        String eventType = request.status() == VerificationStatus.APPROVED ? "NeedVerified" : "NeedRejected";
        event(caseId, eventType, "{\"status\":\"" + request.status() + "\",\"trustScore\":" + trustScore + "}");
        return get(caseId);
    }

    @Transactional
    public VerificationSummary escalate(UUID caseId, EscalateVerificationRequest request) {
        VerificationCase current = find(caseId);
        Instant now = Instant.now();
        VerificationCase escalated = new VerificationCase(current.id(), current.subjectType(), current.subjectId(),
                current.verificationType(), current.status(), current.requestedBy(), current.reviewerId(),
                VerificationPriority.CRITICAL, now.plus(Duration.ofHours(4)), current.trustScore(), current.notes(),
                current.createdAt(), now);
        repository.updateCase(escalated);
        audit(caseId, request == null ? null : request.actorId(), "VERIFICATION_ESCALATED",
                request == null || request.reason() == null ? "SLA escalation" : request.reason());
        event(caseId, "VerificationEscalated", "{\"priority\":\"CRITICAL\"}");
        return get(caseId);
    }

    public List<VerificationDomainEvent> events() {
        return repository.events();
    }

    private VerificationCase find(UUID caseId) {
        return repository.findCase(caseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verification case not found"));
    }

    private void updateCase(VerificationCase current, VerificationStatus status, UUID reviewerId,
                            Integer trustScore, String notes) {
        repository.updateCase(new VerificationCase(current.id(), current.subjectType(), current.subjectId(),
                current.verificationType(), status, current.requestedBy(), reviewerId, current.priority(),
                current.slaDueAt(), trustScore, notes, current.createdAt(), Instant.now()));
    }

    private void audit(UUID caseId, UUID actorId, String action, String details) {
        repository.addAudit(new VerificationAuditLog(UUID.randomUUID(), caseId, actorId, action, details, Instant.now()));
    }

    private void event(UUID caseId, String eventType, String payload) {
        repository.addEvent(new VerificationDomainEvent(UUID.randomUUID(), caseId, eventType, payload, false, Instant.now()));
    }

    private int calculateTrustScore(VerificationStatus status) {
        return switch (status) {
            case APPROVED -> 100;
            case IN_REVIEW -> 50;
            case REJECTED -> 0;
        };
    }

    private Duration slaFor(VerificationPriority priority) {
        return switch (priority) {
            case CRITICAL -> Duration.ofHours(4);
            case HIGH -> Duration.ofHours(24);
            case NORMAL -> Duration.ofDays(3);
            case LOW -> Duration.ofDays(7);
        };
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String details(String notes) {
        return notes == null || notes.isBlank() ? "" : ": " + notes.trim();
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
