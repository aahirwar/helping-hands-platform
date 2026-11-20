package org.helpinghands.needs.controller;

import jakarta.validation.Valid;
import org.helpinghands.needs.model.AssignNeedRequest;
import org.helpinghands.needs.model.Commitment;
import org.helpinghands.needs.model.ConfirmFulfillmentRequest;
import org.helpinghands.needs.model.CreateCommitmentRequest;
import org.helpinghands.needs.model.CreateNeedRequest;
import org.helpinghands.needs.model.EscalateNeedRequest;
import org.helpinghands.needs.model.EvidenceRequest;
import org.helpinghands.needs.model.FulfillmentRecord;
import org.helpinghands.needs.model.HelperMatch;
import org.helpinghands.needs.model.ImpactSummary;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedDomainEvent;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedSearch;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.NeedSummary;
import org.helpinghands.needs.model.UpdateNeedStatusRequest;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.model.VerificationCase;
import org.helpinghands.needs.model.VerificationRequest;
import org.helpinghands.needs.service.NeedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class NeedController {
    private static final Logger log = LoggerFactory.getLogger(NeedController.class);
    private final NeedService service;

    public NeedController(NeedService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "need-management-service");
    }

    @PostMapping("/needs")
    @ResponseStatus(HttpStatus.CREATED)
    public NeedRequest createNeed(@Valid @RequestBody CreateNeedRequest request) {
        log.info("Received CreateNeed request {}", request);
        return service.createNeed(request);
    }

    @GetMapping("/needs")
    public List<NeedRequest> listNeeds(
            @RequestParam(name = "status", required = false) NeedStatus status,
            @RequestParam(name = "category", required = false) NeedCategory category,
            @RequestParam(name = "urgency", required = false) Urgency urgency,
            @RequestParam(name = "locality", required = false) String locality,
            @RequestParam(name = "limit", required = false) Integer limit
    ) {
        return service.listNeeds(new NeedSearch(status, category, urgency, locality, limit));
    }

    @GetMapping("/needs/{needId}")
    public NeedSummary getNeed(@PathVariable("needId") UUID needId) {
        return service.getNeed(needId);
    }

    @PatchMapping("/needs/{needId}/status")
    public NeedRequest updateStatus(@PathVariable("needId") UUID needId, @Valid @RequestBody UpdateNeedStatusRequest request) {
        return service.updateStatus(needId, request);
    }

    @PostMapping("/needs/{needId}/assign")
    public NeedRequest assignNeed(@PathVariable("needId") UUID needId, @Valid @RequestBody AssignNeedRequest request) {
        return service.assignNeed(needId, request);
    }

    @PostMapping("/needs/{needId}/evidence")
    public NeedRequest addEvidence(@PathVariable("needId") UUID needId, @Valid @RequestBody EvidenceRequest request) {
        return service.addEvidence(needId, request);
    }

    @PostMapping("/needs/{needId}/escalate")
    public NeedRequest escalate(@PathVariable("needId") UUID needId, @RequestBody(required = false) EscalateNeedRequest request) {
        return service.escalate(needId, request == null ? new EscalateNeedRequest(null, null) : request);
    }

    @PostMapping("/needs/{needId}/verify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public VerificationCase verifyNeed(@PathVariable("needId") UUID needId, @Valid @RequestBody(required = false) VerificationRequest request) {
        log.info("Received VerifyNeed request {}", request);
        return service.verifyNeed(needId, request);
    }

    @PostMapping("/needs/{needId}/matches")
    public List<HelperMatch> matchHelpers(@PathVariable("needId") UUID needId) {
        return service.matchHelpers(needId);
    }

    @PostMapping("/commitments")
    @ResponseStatus(HttpStatus.CREATED)
    public Commitment createCommitment(@Valid @RequestBody CreateCommitmentRequest request) {
        return service.createCommitment(request);
    }

    @PostMapping("/fulfillments/{fulfillmentId}/confirm")
    public FulfillmentRecord confirmFulfillment(@PathVariable("fulfillmentId") UUID fulfillmentId, @Valid @RequestBody(required = false) ConfirmFulfillmentRequest request) {
        return service.confirmFulfillment(fulfillmentId, request);
    }

    @GetMapping("/events")
    public List<NeedDomainEvent> listEvents() {
        return service.listEvents();
    }

    @GetMapping("/impact/summary")
    public ImpactSummary impactSummary() {
        return service.impactSummary();
    }
}
