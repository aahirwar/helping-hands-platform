package org.helpinghands.needs.service;

import org.helpinghands.needs.model.AssignNeedRequest;
import org.helpinghands.needs.model.Commitment;
import org.helpinghands.needs.model.CommitmentStatus;
import org.helpinghands.needs.model.ConfirmFulfillmentRequest;
import org.helpinghands.needs.model.CreateCommitmentRequest;
import org.helpinghands.needs.model.CreateNeedRequest;
import org.helpinghands.needs.model.EscalateNeedRequest;
import org.helpinghands.needs.model.EvidenceRequest;
import org.helpinghands.needs.model.FulfillmentRecord;
import org.helpinghands.needs.model.FulfillmentStatus;
import org.helpinghands.needs.model.HelperMatch;
import org.helpinghands.needs.model.ImpactSummary;
import org.helpinghands.needs.model.NeedAuditLog;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedDomainEvent;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedSearch;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.NeedSummary;
import org.helpinghands.needs.model.Role;
import org.helpinghands.needs.model.UpdateNeedStatusRequest;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.model.UserProfile;
import org.helpinghands.needs.model.VerificationCase;
import org.helpinghands.needs.model.VerificationRequest;
import org.helpinghands.needs.model.VerificationStatus;
import org.helpinghands.needs.repository.NeedRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class NeedService {
    private static final Logger log = LoggerFactory.getLogger(NeedService.class);
    private final NeedRepository repository;

    public NeedService(NeedRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public NeedRequest createNeed(CreateNeedRequest request) {
        log.info("Creating Need for request {}, ", request);
        UserProfile beneficiary = repository.findUser(request.beneficiaryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown beneficiaryId"));
        log.info("Beneficiary Role: {}", beneficiary.role());
        if (beneficiary.role() != Role.BENEFICIARY && beneficiary.role() != Role.ADMIN && beneficiary.role() != Role.VERIFIER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Need beneficiary must have BENEFICIARY role");
        }

        Instant now = Instant.now();
        NeedCategory category = classify(request.category(), request.description());
        int priorityScore = priorityScore(request.urgency(), category, request.documents(), beneficiary);
        NeedRequest need = new NeedRequest(
                UUID.randomUUID(),
                request.beneficiaryId(),
                category,
                request.description().trim(),
                request.urgency(),
                request.locality().trim(),
                NeedStatus.SUBMITTED,
                safeList(request.documents()),
                priorityScore,
                routeTeam(category, request.locality()),
                request.latitude(),
                request.longitude(),
                request.availableFrom(),
                now.plus(slaDuration(request.urgency())),
                now,
                now
        );
        repository.createNeed(need);
        audit(need.id(), request.beneficiaryId(), "NEED_SUBMITTED", "Need intake completed");
        event(need.id(), "NeedSubmitted", payload(need));
        return need;
    }

    public List<NeedRequest> listNeeds(NeedSearch search) {
        return repository.listNeeds(search);
    }

    public NeedSummary getNeed(UUID needId) {
        NeedRequest need = findNeed(needId);
        return new NeedSummary(need, repository.listAudit(needId), repository.listEvents(needId));
    }

    @Transactional
    public NeedRequest updateStatus(UUID needId, UpdateNeedStatusRequest request) {
        NeedRequest current = findNeed(needId);
        Instant now = Instant.now();
        repository.updateNeedStatus(needId, request.status(), now);
        audit(needId, request.actorId(), "STATUS_CHANGED", "Status changed from " + current.status() + " to " + request.status() + detailsSuffix(request.notes()));
        event(needId, "NeedStatusChanged", "{\"status\":\"" + request.status() + "\"}");
        return findNeed(needId);
    }

    @Transactional
    public NeedRequest assignNeed(UUID needId, AssignNeedRequest request) {
        findNeed(needId);
        Instant now = Instant.now();
        repository.assignNeed(needId, request.assignedTeam().trim(), NeedStatus.MATCHED, now);
        audit(needId, request.actorId(), "NEED_ASSIGNED", "Assigned to " + request.assignedTeam() + detailsSuffix(request.notes()));
        event(needId, "NeedAssigned", "{\"assignedTeam\":\"" + escape(request.assignedTeam()) + "\"}");
        return findNeed(needId);
    }

    @Transactional
    public NeedRequest addEvidence(UUID needId, EvidenceRequest request) {
        NeedRequest current = findNeed(needId);
        Set<String> documents = new LinkedHashSet<>(current.documents());
        documents.add(request.documentUri().trim());
        Instant now = Instant.now();
        repository.appendDocument(needId, List.copyOf(documents), now);
        audit(needId, request.actorId(), "EVIDENCE_ADDED", "Added evidence " + request.documentUri() + detailsSuffix(request.notes()));
        event(needId, "NeedEvidenceAdded", "{\"documentUri\":\"" + escape(request.documentUri()) + "\"}");
        return findNeed(needId);
    }

    @Transactional
    public NeedRequest escalate(UUID needId, EscalateNeedRequest request) {
        NeedRequest current = findNeed(needId);
        Instant now = Instant.now();
        repository.updateNeedStatus(needId, NeedStatus.ESCALATED, now);
        audit(needId, request.actorId(), "NEED_ESCALATED", request.reason() == null ? "SLA escalation" : request.reason());
        event(needId, "NeedEscalated", "{\"previousStatus\":\"" + current.status() + "\"}");
        return findNeed(needId);
    }

    @Transactional
    public VerificationCase verifyNeed(UUID needId, VerificationRequest request) {
        findNeed(needId);
        log.info("Need {} found", request.status());
        VerificationStatus status = request == null || request.status() == null ? VerificationStatus.IN_REVIEW : request.status();
        Instant now = Instant.now();
        VerificationCase verificationCase = new VerificationCase(
                UUID.randomUUID(),
                "NEED",
                needId,
                status,
                request == null ? null : request.reviewerId(),
                request == null ? null : request.notes(),
                now
        );
        repository.createVerificationCase(verificationCase);
        log.info("Verification case {} created", verificationCase);
        NeedStatus nextStatus = status == VerificationStatus.APPROVED ? NeedStatus.VERIFIED : NeedStatus.UNDER_REVIEW;
        repository.updateNeedStatus(needId, nextStatus, now);
        audit(needId, verificationCase.reviewerId(), "NEED_VERIFICATION_RECORDED", status.name() + detailsSuffix(verificationCase.notes()));
        event(needId, "NeedVerificationRecorded", "{\"status\":\"" + status + "\"}");
        return verificationCase;
    }

    public List<HelperMatch> matchHelpers(UUID needId) {
        NeedRequest need = findNeed(needId);
        return repository.listHelpers().stream()
                .map(user -> new HelperMatch(user.id(), user.displayName(), score(user, need), reason(user, need)))
                .sorted(Comparator.comparingInt(HelperMatch::score).reversed())
                .limit(10)
                .toList();
    }

    @Transactional
    public Commitment createCommitment(CreateCommitmentRequest request) {
        if (!repository.needExists(request.needId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown needId");
        }
        UserProfile helper = repository.findUser(request.helperId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown helperId"));
        if (helper.role() != Role.HELPER && helper.role() != Role.ORGANIZATION && helper.role() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Commitment helper must have HELPER or ORGANIZATION role");
        }
        Instant now = Instant.now();
        Commitment commitment = new Commitment(UUID.randomUUID(), request.needId(), request.helperId(), request.commitmentType(), CommitmentStatus.ACTIVE, now);
        repository.createCommitment(commitment);
        repository.createFulfillment(new FulfillmentRecord(UUID.randomUUID(), commitment.id(), null, false, FulfillmentStatus.IN_PROGRESS, null));
        repository.updateNeedStatus(request.needId(), NeedStatus.MATCHED, now);
        audit(request.needId(), request.helperId(), "COMMITMENT_CREATED", request.commitmentType());
        event(request.needId(), "NeedCommitmentCreated", "{\"helperId\":\"" + request.helperId() + "\"}");
        return commitment;
    }

    @Transactional
    public FulfillmentRecord confirmFulfillment(UUID fulfillmentId, ConfirmFulfillmentRequest request) {
        FulfillmentRecord current = repository.findFulfillment(fulfillmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fulfillment not found"));
        FulfillmentRecord updated = new FulfillmentRecord(
                current.id(),
                current.commitmentId(),
                request == null ? current.proofUri() : request.proofUri(),
                true,
                FulfillmentStatus.CONFIRMED,
                Instant.now()
        );
        repository.updateFulfillment(updated);
        repository.findCommitment(updated.commitmentId()).ifPresent(commitment -> {
            repository.updateNeedStatus(commitment.needId(), NeedStatus.CLOSED, Instant.now());
            audit(commitment.needId(), null, "FULFILLMENT_CONFIRMED", "Fulfillment " + fulfillmentId + " confirmed");
            event(commitment.needId(), "NeedClosed", "{\"fulfillmentId\":\"" + fulfillmentId + "\"}");
        });
        return updated;
    }

    public ImpactSummary impactSummary() {
        return repository.impactSummary();
    }

    public List<NeedDomainEvent> listEvents() {
        return repository.listEvents();
    }

    private NeedRequest findNeed(UUID needId) {
        return repository.findNeed(needId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Need not found"));
    }

    private NeedCategory classify(NeedCategory requested, String description) {
        String lower = description == null ? "" : description.toLowerCase();
        if (lower.contains("medicine") || lower.contains("hospital") || lower.contains("doctor")) {
            return NeedCategory.MEDICAL;
        }
        if (lower.contains("food") || lower.contains("rent") || lower.contains("shelter")) {
            return NeedCategory.FOOD_SHELTER;
        }
        if (lower.contains("school") || lower.contains("tuition") || lower.contains("book")) {
            return NeedCategory.EDUCATION;
        }
        if (lower.contains("legal") || lower.contains("lawyer") || lower.contains("court")) {
            return NeedCategory.LEGAL;
        }
        if (lower.contains("job") || lower.contains("income") || lower.contains("livelihood")) {
            return NeedCategory.LIVELIHOOD;
        }
        return requested;
    }

    private int priorityScore(Urgency urgency, NeedCategory category, List<String> documents, UserProfile beneficiary) {
        int urgencyScore = switch (urgency) {
            case CRITICAL -> 60;
            case HIGH -> 45;
            case MEDIUM -> 30;
            case LOW -> 15;
        };
        int categoryScore = category == NeedCategory.MEDICAL || category == NeedCategory.FOOD_SHELTER ? 20 : 10;
        int evidenceScore = documents == null || documents.isEmpty() ? 0 : 10;
        int trustScore = Math.min(10, Math.max(0, beneficiary.trustScore() / 10));
        return Math.min(100, urgencyScore + categoryScore + evidenceScore + trustScore);
    }

    private Duration slaDuration(Urgency urgency) {
        return switch (urgency) {
            case CRITICAL -> Duration.ofHours(4);
            case HIGH -> Duration.ofHours(24);
            case MEDIUM -> Duration.ofDays(3);
            case LOW -> Duration.ofDays(7);
        };
    }

    private String routeTeam(NeedCategory category, String locality) {
        return category.name().toLowerCase().replace('_', '-') + "-" + locality.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }

    private int score(UserProfile user, NeedRequest need) {
        int localityScore = user.locality().equalsIgnoreCase(need.locality()) ? 45 : 10;
        int skillScore = user.helpAreas().stream().anyMatch(area -> area.equalsIgnoreCase(need.category().name())) ? 35 : 10;
        int urgencyScore = switch (need.urgency()) {
            case CRITICAL -> 20;
            case HIGH -> 15;
            case MEDIUM -> 10;
            case LOW -> 5;
        };
        return Math.min(100, localityScore + skillScore + urgencyScore + user.trustScore() / 10);
    }

    private String reason(UserProfile user, NeedRequest need) {
        List<String> reasons = new ArrayList<>();
        if (user.locality().equalsIgnoreCase(need.locality())) {
            reasons.add("same locality");
        }
        if (user.helpAreas().stream().anyMatch(area -> area.equalsIgnoreCase(need.category().name()))) {
            reasons.add("category fit");
        }
        if (reasons.isEmpty()) {
            reasons.add("available helper");
        }
        return String.join(", ", reasons);
    }

    private void audit(UUID needId, UUID actorId, String action, String details) {
        repository.createAudit(new NeedAuditLog(UUID.randomUUID(), needId, actorId, action, details, Instant.now()));
    }

    private void event(UUID aggregateId, String eventType, String payload) {
        repository.createEvent(new NeedDomainEvent(UUID.randomUUID(), aggregateId, eventType, payload, false, Instant.now()));
    }

    private String payload(NeedRequest need) {
        return "{\"id\":\"" + need.id() + "\",\"status\":\"" + need.status() + "\",\"priorityScore\":" + need.priorityScore() + "}";
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values.stream().filter(value -> value != null && !value.isBlank()).map(String::trim).toList();
    }

    private String detailsSuffix(String notes) {
        return notes == null || notes.isBlank() ? "" : ": " + notes;
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
