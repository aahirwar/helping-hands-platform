package org.helpinghands.verification;

import jakarta.validation.Valid;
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
class VerificationController {
    private final VerificationService service;

    VerificationController(VerificationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "verification-service");
    }

    @PostMapping("/verifications")
    @ResponseStatus(HttpStatus.CREATED)
    VerificationSummary create(@Valid @RequestBody CreateVerificationRequest request) {
        return service.create(request);
    }

    @GetMapping("/verifications")
    List<VerificationCase> list(@RequestParam(name = "status", required = false) VerificationStatus status) {
        return service.list(status);
    }

    @GetMapping("/verifications/{caseId}")
    VerificationSummary get(@PathVariable UUID caseId) {
        return service.get(caseId);
    }

    @PostMapping("/verifications/{caseId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    VerificationDocument addDocument(@PathVariable UUID caseId, @Valid @RequestBody AddDocumentRequest request) {
        return service.addDocument(caseId, request);
    }

    @PatchMapping("/verifications/{caseId}/documents/{documentId}")
    VerificationDocument reviewDocument(@PathVariable UUID caseId, @PathVariable UUID documentId,
                                        @Valid @RequestBody DocumentReviewRequest request) {
        return service.reviewDocument(caseId, documentId, request);
    }

    @PostMapping("/verifications/{caseId}/assign")
    VerificationAssignment assign(@PathVariable UUID caseId, @Valid @RequestBody AssignVerifierRequest request) {
        return service.assign(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/field-checks")
    FieldCheck addFieldCheck(@PathVariable UUID caseId, @Valid @RequestBody FieldCheckRequest request) {
        return service.addFieldCheck(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/evidence")
    @ResponseStatus(HttpStatus.CREATED)
    VerificationEvidence addEvidence(@PathVariable UUID caseId, @Valid @RequestBody EvidenceRequest request) {
        return service.addEvidence(caseId, request);
    }

    @PatchMapping("/verifications/{caseId}/decision")
    VerificationSummary decide(@PathVariable UUID caseId, @Valid @RequestBody VerificationDecisionRequest request) {
        return service.decide(caseId, request);
    }

    @PostMapping("/verifications/{caseId}/escalate")
    VerificationSummary escalate(@PathVariable UUID caseId,
                                 @RequestBody(required = false) EscalateVerificationRequest request) {
        return service.escalate(caseId, request);
    }

    @GetMapping("/events")
    List<VerificationDomainEvent> events() {
        return service.events();
    }
}
