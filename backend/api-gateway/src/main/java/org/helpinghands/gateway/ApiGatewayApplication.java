package org.helpinghands.gateway;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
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
    private static final Logger log = LoggerFactory.getLogger(PlatformController.class);
    private final PlatformRepository repository;
    private final UserServiceClient userServiceClient;

    PlatformController(PlatformRepository repository, UserServiceClient userServiceClient) {
        this.repository = repository;
        this.userServiceClient = userServiceClient;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "api-gateway");
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> createUser(@RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users", request);
    }

    @GetMapping("/users")
    ResponseEntity<JsonNode> listUsers() {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users", null);
    }

    @GetMapping("/users/{userId}")
    ResponseEntity<JsonNode> getUser(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId, null);
    }

    @PatchMapping("/users/{userId}/profile")
    ResponseEntity<JsonNode> updateProfile(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/users/" + userId + "/profile", request);
    }

    @PutMapping("/users/{userId}/role")
    ResponseEntity<JsonNode> updateRole(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/role", request);
    }

    @PutMapping("/users/{userId}/preferences")
    ResponseEntity<JsonNode> updatePreferences(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/preferences", request);
    }

    @PutMapping("/users/{userId}/address")
    ResponseEntity<JsonNode> updateAddress(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/address", request);
    }

    @PostMapping("/users/{userId}/kyc-documents")
    ResponseEntity<JsonNode> submitKycDocument(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/kyc-documents", request);
    }

    @PatchMapping("/kyc-documents/{documentId}/review")
    ResponseEntity<JsonNode> reviewKycDocument(@PathVariable("documentId") UUID documentId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/kyc-documents/" + documentId + "/review", request);
    }

    @PostMapping("/users/{userId}/trust-signals")
    ResponseEntity<JsonNode> addTrustSignal(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/trust-signals", request);
    }

    @GetMapping("/users/{userId}/activity")
    ResponseEntity<JsonNode> listUserActivity(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId + "/activity", null);
    }

    @PostMapping("/auth/sessions")
    ResponseEntity<JsonNode> createSession(@RequestBody JsonNode request) {
        log.info("createSession {}", request);
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/auth/sessions", request);
    }

    @PatchMapping("/auth/sessions/{sessionId}")
    ResponseEntity<JsonNode> verifySession(@PathVariable("sessionId") UUID sessionId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/auth/sessions/" + sessionId, request);
    }

    @PostMapping("/users/{userId}/admin-reviews")
    ResponseEntity<JsonNode> createAdminReview(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/admin-reviews", request);
    }

    @GetMapping("/users/{userId}/admin-reviews")
    ResponseEntity<JsonNode> listAdminReviews(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId + "/admin-reviews", null);
    }

    @GetMapping("/events")
    ResponseEntity<JsonNode> listUserEvents() {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/events", null);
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

record CreateUserRequest(@NotNull Role role, @NotBlank String displayName, @NotBlank String phone, @Email String email,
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

@Component
class UserServiceClient {
    private final RestClient restClient;

    UserServiceClient(@Value("${services.user-service.base-url}") String baseUrl, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        if (body == null) {
            return restClient.method(method)
                    .uri(path)
                    .exchange((request, response) -> {
                        JsonNode responseBody = response.bodyTo(JsonNode.class);
                        return ResponseEntity.status(response.getStatusCode())
                                .headers(response.getHeaders())
                                .body(responseBody);
                    });
        }
        return restClient.method(method)
                .uri(path)
                .body(body)
                .exchange((request, response) -> {
                    JsonNode responseBody = response.bodyTo(JsonNode.class);
                    return ResponseEntity.status(response.getStatusCode())
                            .headers(response.getHeaders())
                            .body(responseBody);
                });
    }
}
