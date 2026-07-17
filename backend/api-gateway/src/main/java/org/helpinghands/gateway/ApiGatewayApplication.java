package org.helpinghands.gateway;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
class PlatformController {
    private final PlatformRepository repository;

    PlatformController(PlatformRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "api-gateway");
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    UserProfile createUser(@Valid @RequestBody CreateUserRequest request) {
        UUID id = UUID.randomUUID();
        UserProfile user = new UserProfile(
                id,
                request.role(),
                request.displayName(),
                request.phone(),
                request.email(),
                request.locality(),
                request.helpAreas() == null ? List.of() : List.copyOf(request.helpAreas()),
                request.role() == Role.HELPER || request.role() == Role.ORGANIZATION ? 50 : 0,
                Instant.now()
        );
        repository.createUser(user);
        return user;
    }

    @GetMapping("/users")
    List<UserProfile> listUsers() {
        return repository.listUsers();
    }

    @PostMapping("/needs")
    @ResponseStatus(HttpStatus.CREATED)
    NeedRequest createNeed(@Valid @RequestBody CreateNeedRequest request) {
        if (!repository.userExists(request.beneficiaryId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown beneficiaryId");
        }
        UUID id = UUID.randomUUID();
        NeedRequest need = new NeedRequest(
                id,
                request.beneficiaryId(),
                request.category(),
                request.description(),
                request.urgency(),
                request.locality(),
                NeedStatus.SUBMITTED,
                request.documents() == null ? List.of() : List.copyOf(request.documents()),
                Instant.now()
        );
        repository.createNeed(need);
        return need;
    }

    @GetMapping("/needs")
    List<NeedRequest> listNeeds() {
        return repository.listNeeds();
    }

    @PostMapping("/needs/{needId}/verify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Transactional
    VerificationCase verifyNeed(@PathVariable("needId") UUID needId, @Valid @RequestBody(required = false) VerificationRequest request) {
        if (repository.findNeed(needId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Need not found");
        }
        VerificationStatus status = request == null || request.status() == null ? VerificationStatus.IN_REVIEW : request.status();
        VerificationCase verificationCase = new VerificationCase(
                UUID.randomUUID(),
                "NEED",
                needId,
                status,
                request == null ? null : request.reviewerId(),
                request == null ? null : request.notes(),
                Instant.now()
        );
        repository.createVerificationCase(verificationCase);
        repository.updateNeedStatus(needId, status == VerificationStatus.APPROVED ? NeedStatus.VERIFIED : NeedStatus.UNDER_REVIEW);
        return verificationCase;
    }

    @PostMapping("/needs/{needId}/matches")
    List<HelperMatch> matchHelpers(@PathVariable("needId") UUID needId) {
        NeedRequest need = repository.findNeed(needId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Need not found"));
        return repository.listHelpers().stream()
                .map(user -> new HelperMatch(user.id(), user.displayName(), score(user, need), reason(user, need)))
                .sorted(Comparator.comparingInt(HelperMatch::score).reversed())
                .limit(10)
                .toList();
    }

    @PostMapping("/commitments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    Commitment createCommitment(@Valid @RequestBody CreateCommitmentRequest request) {
        if (!repository.needExists(request.needId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown needId");
        }
        if (!repository.userExists(request.helperId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown helperId");
        }
        Commitment commitment = new Commitment(UUID.randomUUID(), request.needId(), request.helperId(), request.commitmentType(), CommitmentStatus.ACTIVE, Instant.now());
        repository.createCommitment(commitment);
        FulfillmentRecord fulfillment = new FulfillmentRecord(UUID.randomUUID(), commitment.id(), null, false, FulfillmentStatus.IN_PROGRESS, null);
        repository.createFulfillment(fulfillment);
        repository.updateNeedStatus(request.needId(), NeedStatus.MATCHED);
        return commitment;
    }

    @PostMapping("/fulfillments/{fulfillmentId}/confirm")
    @Transactional
    FulfillmentRecord confirmFulfillment(@PathVariable("fulfillmentId") UUID fulfillmentId, @Valid @RequestBody(required = false) ConfirmFulfillmentRequest request) {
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
        repository.findCommitment(updated.commitmentId())
                .ifPresent(commitment -> repository.updateNeedStatus(commitment.needId(), NeedStatus.CLOSED));
        return updated;
    }

    @GetMapping("/impact/summary")
    ImpactSummary impactSummary() {
        return repository.impactSummary();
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
}

enum Role { HELPER, BENEFICIARY, VERIFIER, ORGANIZATION, ADMIN }
enum NeedCategory { MEDICAL, FOOD_SHELTER, EDUCATION, LEGAL, LIVELIHOOD }
enum Urgency { LOW, MEDIUM, HIGH, CRITICAL }
enum NeedStatus { SUBMITTED, UNDER_REVIEW, VERIFIED, MATCHED, CLOSED }
enum VerificationStatus { IN_REVIEW, APPROVED, REJECTED }
enum CommitmentStatus { ACTIVE, CANCELLED, COMPLETED }
enum FulfillmentStatus { IN_PROGRESS, CONFIRMED }

record CreateUserRequest(@NotNull Role role, @NotBlank String displayName, @NotBlank String phone, String email,
                         @NotBlank String locality, List<String> helpAreas) { }

record UserProfile(UUID id, Role role, String displayName, String phone, String email, String locality,
                   List<String> helpAreas, int trustScore, Instant createdAt) { }

record CreateNeedRequest(@NotNull UUID beneficiaryId, @NotNull NeedCategory category, @NotBlank String description,
                         @NotNull Urgency urgency, @NotBlank String locality, List<String> documents) { }

record NeedRequest(UUID id, UUID beneficiaryId, NeedCategory category, String description, Urgency urgency,
                   String locality, NeedStatus status, List<String> documents, Instant createdAt) {
    NeedRequest withStatus(NeedStatus nextStatus) {
        return new NeedRequest(id, beneficiaryId, category, description, urgency, locality, nextStatus, documents, createdAt);
    }
}

record VerificationRequest(VerificationStatus status, UUID reviewerId, String notes) { }
record VerificationCase(UUID id, String subjectType, UUID subjectId, VerificationStatus status, UUID reviewerId, String notes, Instant createdAt) { }
record HelperMatch(UUID helperId, String displayName, int score, String reason) { }
record CreateCommitmentRequest(@NotNull UUID needId, @NotNull UUID helperId, @NotBlank String commitmentType) { }
record Commitment(UUID id, UUID needId, UUID helperId, String commitmentType, CommitmentStatus status, Instant createdAt) { }
record ConfirmFulfillmentRequest(String proofUri) { }
record FulfillmentRecord(UUID id, UUID commitmentId, String proofUri, boolean beneficiaryConfirmed, FulfillmentStatus status, Instant closedAt) { }
record ImpactSummary(long totalUsers, long totalNeeds, long verifiedNeeds, long commitments, long closedCases) { }
