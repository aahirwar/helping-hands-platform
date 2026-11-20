package org.helpinghands.verification.controller;

import jakarta.validation.Valid;
import org.helpinghands.verification.model.AddDocumentRequest;
import org.helpinghands.verification.model.AssignVerifierRequest;
import org.helpinghands.verification.model.CreateVerificationRequest;
import org.helpinghands.verification.model.DocumentReviewRequest;
import org.helpinghands.verification.model.EscalateVerificationRequest;
import org.helpinghands.verification.model.EvidenceRequest;
import org.helpinghands.verification.model.FieldCheck;
import org.helpinghands.verification.model.FieldCheckRequest;
import org.helpinghands.verification.model.VerificationAssignment;
import org.helpinghands.verification.model.VerificationCase;
import org.helpinghands.verification.model.VerificationDecisionRequest;
import org.helpinghands.verification.model.VerificationDocument;
import org.helpinghands.verification.model.VerificationDomainEvent;
import org.helpinghands.verification.model.VerificationEvidence;
import org.helpinghands.verification.model.VerificationStatus;
import org.helpinghands.verification.model.VerificationSummary;
import org.helpinghands.verification.service.VerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
public class VerificationController {
    private final VerificationService service;

    public VerificationController(VerificationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "verification-service");
    }

    @PostMapping("/verifications")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationSummary create(@Valid @RequestBody CreateVerificationRequest request) {
        return service.create(request);
    }

    @GetMapping("/verifications")
    public List<VerificationCase> list(@RequestParam(name = "status", required = false) VerificationStatus status) {
        return service.list(status);
    }

    @GetMapping("/verifications/{caseId}")
    public VerificationSummary get(@PathVariable UUID caseId) {
        return service.get(caseId);
    }

    @PostMapping("/verifications/{caseId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationDocument addDocument(@PathVariable UUID caseId, @Valid @RequestBody AddDocumentRequest request) {
        return service.addDocument(caseId, request);
    }

    @PatchMapping("/verifications/{caseId}/documents/{documentId}")
    public VerificationDocument reviewDocument(@PathVariable UUID caseId, @PathVariable UUID documentId,
                                        @Valid @RequestBody DocumentReviewRequest request) {
        return service.reviewDocument(caseId, documentId, request);
    }

    @PostMapping("/verifications/{caseId}/assign")
    public VerificationAssignment assign(@PathVariable UUID caseId, @Valid @RequestBody AssignVerifierRequest request) {
        return service.assign(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/field-checks")
    public FieldCheck addFieldCheck(@PathVariable UUID caseId, @Valid @RequestBody FieldCheckRequest request) {
        return service.addFieldCheck(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/evidence")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationEvidence addEvidence(@PathVariable UUID caseId, @Valid @RequestBody EvidenceRequest request) {
        return service.addEvidence(caseId, request);
    }

    @PatchMapping("/verifications/{caseId}/decision")
    public VerificationSummary decide(@PathVariable UUID caseId, @Valid @RequestBody VerificationDecisionRequest request) {
        return service.decide(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/escalate")
    public VerificationSummary escalate(@PathVariable UUID caseId,
                                 @RequestBody(required = false) EscalateVerificationRequest request) {
        return service.escalate(caseId, request);
    }

    @GetMapping("/events")
    public List<VerificationDomainEvent> events() {
        return service.events();
    }
}
