package org.helpinghands.verification.repository;

import org.helpinghands.verification.model.DocumentStatus;
import org.helpinghands.verification.model.FieldCheck;
import org.helpinghands.verification.model.FieldCheckOutcome;
import org.helpinghands.verification.model.VerificationAssignment;
import org.helpinghands.verification.model.VerificationAuditLog;
import org.helpinghands.verification.model.VerificationCase;
import org.helpinghands.verification.model.VerificationDocument;
import org.helpinghands.verification.model.VerificationDomainEvent;
import org.helpinghands.verification.model.VerificationEvidence;
import org.helpinghands.verification.model.VerificationPriority;
import org.helpinghands.verification.model.VerificationStatus;
import org.helpinghands.verification.model.VerificationType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VerificationRepository {
    private final JdbcTemplate jdbc;

    public VerificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void createCase(VerificationCase verificationCase) {
        jdbc.update("""
                INSERT INTO verification_cases
                    (id, subject_type, subject_id, verification_type, status, requested_by, reviewer_id,
                     priority, sla_due_at, trust_score, notes, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                verificationCase.id(), verificationCase.subjectType(), verificationCase.subjectId(),
                verificationCase.verificationType().name(), verificationCase.status().name(),
                verificationCase.requestedBy(), verificationCase.reviewerId(), verificationCase.priority().name(),
                timestamp(verificationCase.slaDueAt()), verificationCase.trustScore(), verificationCase.notes(),
                timestamp(verificationCase.createdAt()), timestamp(verificationCase.updatedAt()));
    }

    public void updateCase(VerificationCase verificationCase) {
        jdbc.update("""
                UPDATE verification_cases
                SET status = ?, reviewer_id = ?, priority = ?, sla_due_at = ?, trust_score = ?, notes = ?, updated_at = ?
                WHERE id = ?
                """,
                verificationCase.status().name(), verificationCase.reviewerId(), verificationCase.priority().name(),
                timestamp(verificationCase.slaDueAt()), verificationCase.trustScore(), verificationCase.notes(),
                timestamp(verificationCase.updatedAt()), verificationCase.id());
    }

    public Optional<VerificationCase> findCase(UUID id) {
        return jdbc.query("""
                SELECT id, subject_type, subject_id, verification_type, status, requested_by, reviewer_id,
                       priority, sla_due_at, trust_score, notes, created_at, updated_at
                FROM verification_cases WHERE id = ?
                """, caseMapper(), id).stream().findFirst();
    }

    public List<VerificationCase> listCases(VerificationStatus status) {
        if (status == null) {
            return jdbc.query("""
                    SELECT id, subject_type, subject_id, verification_type, status, requested_by, reviewer_id,
                           priority, sla_due_at, trust_score, notes, created_at, updated_at
                    FROM verification_cases ORDER BY created_at DESC LIMIT 200
                    """, caseMapper());
        }
        return jdbc.query("""
                SELECT id, subject_type, subject_id, verification_type, status, requested_by, reviewer_id,
                       priority, sla_due_at, trust_score, notes, created_at, updated_at
                FROM verification_cases WHERE status = ? ORDER BY created_at DESC LIMIT 200
                """, caseMapper(), status.name());
    }

    public void addDocument(VerificationDocument document) {
        jdbc.update("""
                INSERT INTO verification_documents
                    (id, case_id, document_type, document_uri, status, reviewer_id, notes, created_at, reviewed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, document.id(), document.caseId(), document.documentType(), document.documentUri(),
                document.status().name(), document.reviewerId(), document.notes(), timestamp(document.createdAt()),
                timestamp(document.reviewedAt()));
    }

    public void reviewDocument(UUID documentId, DocumentStatus status, UUID reviewerId, String notes, Instant reviewedAt) {
        jdbc.update("""
                UPDATE verification_documents
                SET status = ?, reviewer_id = ?, notes = ?, reviewed_at = ?
                WHERE id = ?
                """, status.name(), reviewerId, notes, timestamp(reviewedAt), documentId);
    }

    public void addAssignment(VerificationAssignment assignment) {
        jdbc.update("""
                INSERT INTO verification_assignments (id, case_id, verifier_id, assigned_at, completed_at)
                VALUES (?, ?, ?, ?, ?)
                """, assignment.id(), assignment.caseId(), assignment.verifierId(),
                timestamp(assignment.assignedAt()), timestamp(assignment.completedAt()));
    }

    public void addFieldCheck(FieldCheck check) {
        jdbc.update("""
                INSERT INTO verification_field_checks
                    (id, case_id, verifier_id, outcome, notes, location, checked_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, check.id(), check.caseId(), check.verifierId(), check.outcome().name(), check.notes(),
                check.location(), timestamp(check.checkedAt()));
    }

    public void addEvidence(VerificationEvidence evidence) {
        jdbc.update("""
                INSERT INTO verification_evidence
                    (id, case_id, evidence_type, evidence_uri, submitted_by, notes, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, evidence.id(), evidence.caseId(), evidence.evidenceType(), evidence.evidenceUri(),
                evidence.submittedBy(), evidence.notes(), timestamp(evidence.createdAt()));
    }

    public void addAudit(VerificationAuditLog audit) {
        jdbc.update("""
                INSERT INTO verification_audit_logs (id, case_id, actor_id, action, details, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """, audit.id(), audit.caseId(), audit.actorId(), audit.action(), audit.details(),
                timestamp(audit.createdAt()));
    }

    public void addEvent(VerificationDomainEvent event) {
        jdbc.update("""
                INSERT INTO verification_domain_events
                    (id, aggregate_id, event_type, payload, published, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """, event.id(), event.aggregateId(), event.eventType(), event.payload(), event.published(),
                timestamp(event.createdAt()));
    }

    public List<VerificationDocument> documents(UUID caseId) {
        return jdbc.query("SELECT * FROM verification_documents WHERE case_id = ? ORDER BY created_at", documentMapper(), caseId);
    }

    public List<VerificationAssignment> assignments(UUID caseId) {
        return jdbc.query("SELECT * FROM verification_assignments WHERE case_id = ? ORDER BY assigned_at", assignmentMapper(), caseId);
    }

    public List<FieldCheck> fieldChecks(UUID caseId) {
        return jdbc.query("SELECT * FROM verification_field_checks WHERE case_id = ? ORDER BY checked_at", fieldCheckMapper(), caseId);
    }

    public List<VerificationEvidence> evidence(UUID caseId) {
        return jdbc.query("SELECT * FROM verification_evidence WHERE case_id = ? ORDER BY created_at", evidenceMapper(), caseId);
    }

    public List<VerificationAuditLog> audits(UUID caseId) {
        return jdbc.query("SELECT * FROM verification_audit_logs WHERE case_id = ? ORDER BY created_at DESC", auditMapper(), caseId);
    }

    public List<VerificationDomainEvent> events(UUID caseId) {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, published, created_at
                FROM verification_domain_events WHERE aggregate_id = ? ORDER BY created_at DESC
                """, eventMapper(), caseId);
    }

    public List<VerificationDomainEvent> events() {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, published, created_at
                FROM verification_domain_events ORDER BY created_at DESC LIMIT 200
                """, eventMapper());
    }

    private RowMapper<VerificationCase> caseMapper() {
        return (rs, row) -> new VerificationCase(
                rs.getObject("id", UUID.class), rs.getString("subject_type"), rs.getObject("subject_id", UUID.class),
                VerificationType.valueOf(rs.getString("verification_type")), VerificationStatus.valueOf(rs.getString("status")),
                rs.getObject("requested_by", UUID.class), rs.getObject("reviewer_id", UUID.class),
                VerificationPriority.valueOf(rs.getString("priority")), instant(rs.getTimestamp("sla_due_at")),
                number(rs.getObject("trust_score")), rs.getString("notes"),
                instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("updated_at")));
    }

    private RowMapper<VerificationDocument> documentMapper() {
        return (rs, row) -> new VerificationDocument(
                rs.getObject("id", UUID.class), rs.getObject("case_id", UUID.class), rs.getString("document_type"),
                rs.getString("document_uri"), DocumentStatus.valueOf(rs.getString("status")),
                rs.getObject("reviewer_id", UUID.class), rs.getString("notes"),
                instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("reviewed_at")));
    }

    private RowMapper<VerificationAssignment> assignmentMapper() {
        return (rs, row) -> new VerificationAssignment(rs.getObject("id", UUID.class), rs.getObject("case_id", UUID.class),
                rs.getObject("verifier_id", UUID.class), instant(rs.getTimestamp("assigned_at")),
                instant(rs.getTimestamp("completed_at")));
    }

    private RowMapper<FieldCheck> fieldCheckMapper() {
        return (rs, row) -> new FieldCheck(rs.getObject("id", UUID.class), rs.getObject("case_id", UUID.class),
                rs.getObject("verifier_id", UUID.class), FieldCheckOutcome.valueOf(rs.getString("outcome")),
                rs.getString("notes"), rs.getString("location"), instant(rs.getTimestamp("checked_at")));
    }

    private RowMapper<VerificationEvidence> evidenceMapper() {
        return (rs, row) -> new VerificationEvidence(rs.getObject("id", UUID.class), rs.getObject("case_id", UUID.class),
                rs.getString("evidence_type"), rs.getString("evidence_uri"), rs.getObject("submitted_by", UUID.class),
                rs.getString("notes"), instant(rs.getTimestamp("created_at")));
    }

    private RowMapper<VerificationAuditLog> auditMapper() {
        return (rs, row) -> new VerificationAuditLog(rs.getObject("id", UUID.class), rs.getObject("case_id", UUID.class),
                rs.getObject("actor_id", UUID.class), rs.getString("action"), rs.getString("details"),
                instant(rs.getTimestamp("created_at")));
    }

    private RowMapper<VerificationDomainEvent> eventMapper() {
        return (rs, row) -> new VerificationDomainEvent(rs.getObject("id", UUID.class),
                rs.getObject("aggregate_id", UUID.class), rs.getString("event_type"), rs.getString("payload"),
                rs.getBoolean("published"), instant(rs.getTimestamp("created_at")));
    }

    private Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }

    private Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }

    private Integer number(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }
}
