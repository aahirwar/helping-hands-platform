package org.helpinghands.verification.model;

import java.util.List;

public record VerificationSummary(
        VerificationCase verificationCase,
        List<VerificationDocument> documents,
        List<VerificationAssignment> assignments,
        List<FieldCheck> fieldChecks,
        List<VerificationEvidence> evidence,
        List<VerificationAuditLog> auditLogs,
        List<VerificationDomainEvent> events
) { }
