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
import org.springframework.web.bind.annotation.RequestParam;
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
    private final NeedServiceClient needServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    private final VerificationServiceClient verificationServiceClient;

    PlatformController(PlatformRepository repository, UserServiceClient userServiceClient, NeedServiceClient needServiceClient,
                      NotificationServiceClient notificationServiceClient, VerificationServiceClient verificationServiceClient) {
        this.repository = repository;
        this.userServiceClient = userServiceClient;
        this.needServiceClient = needServiceClient;
        this.notificationServiceClient = notificationServiceClient;
        this.verificationServiceClient = verificationServiceClient;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "api-gateway");
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> createUser(@RequestBody JsonNode request) {
        log.info("Received CreateUser request {}", request);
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
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/events", null);
    }

    @PostMapping("/needs")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> createNeed(@RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs", request);
    }

    @GetMapping("/needs")
    ResponseEntity<JsonNode> listNeeds() {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/needs", null);
    }

    @GetMapping("/needs/{needId}")
    ResponseEntity<JsonNode> getNeed(@PathVariable("needId") UUID needId) {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/needs/" + needId, null);
    }

    @PatchMapping("/needs/{needId}/status")
    ResponseEntity<JsonNode> updateNeedStatus(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.PATCH, "/api/v1/needs/" + needId + "/status", request);
    }

    @PostMapping("/needs/{needId}/assign")
    ResponseEntity<JsonNode> assignNeed(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/assign", request);
    }

    @PostMapping("/needs/{needId}/evidence")
    ResponseEntity<JsonNode> addNeedEvidence(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/evidence", request);
    }

    @PostMapping("/needs/{needId}/escalate")
    ResponseEntity<JsonNode> escalateNeed(@PathVariable("needId") UUID needId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/escalate", request);
    }

    @PostMapping("/needs/{needId}/verify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ResponseEntity<JsonNode> verifyNeed(@PathVariable("needId") UUID needId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/verify", request);
    }

    @PostMapping("/needs/{needId}/matches")
    ResponseEntity<JsonNode> matchHelpers(@PathVariable("needId") UUID needId) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/matches", null);
    }

    @PostMapping("/commitments")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> createCommitment(@RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/commitments", request);
    }

    @PostMapping("/fulfillments/{fulfillmentId}/confirm")
    ResponseEntity<JsonNode> confirmFulfillment(@PathVariable("fulfillmentId") UUID fulfillmentId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/fulfillments/" + fulfillmentId + "/confirm", request);
    }

    @GetMapping("/impact/summary")
    ResponseEntity<JsonNode> impactSummary() {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/impact/summary", null);
    }

    @PostMapping("/verifications")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> createVerification(@RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications", request);
    }

    @GetMapping("/verifications")
    ResponseEntity<JsonNode> listVerifications(@RequestParam(name = "status", required = false) String status) {
        String query = status == null || status.isBlank() ? "" : "?status=" + status;
        return verificationServiceClient.forward(HttpMethod.GET, "/api/v1/verifications" + query, null);
    }

    @GetMapping("/verifications/{caseId}")
    ResponseEntity<JsonNode> getVerification(@PathVariable("caseId") UUID caseId) {
        return verificationServiceClient.forward(HttpMethod.GET, "/api/v1/verifications/" + caseId, null);
    }

    @PostMapping("/verifications/{caseId}/documents")
    ResponseEntity<JsonNode> addVerificationDocument(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/documents", request);
    }

    @PatchMapping("/verifications/{caseId}/documents/{documentId}")
    ResponseEntity<JsonNode> reviewVerificationDocument(@PathVariable("caseId") UUID caseId,
                                                        @PathVariable("documentId") UUID documentId,
                                                        @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.PATCH,
                "/api/v1/verifications/" + caseId + "/documents/" + documentId, request);
    }

    @PostMapping("/verifications/{caseId}/assign")
    ResponseEntity<JsonNode> assignVerifier(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/assign", request);
    }

    @PostMapping("/verifications/{caseId}/field-checks")
    ResponseEntity<JsonNode> addFieldCheck(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/field-checks", request);
    }

    @PostMapping("/verifications/{caseId}/evidence")
    ResponseEntity<JsonNode> addVerificationEvidence(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/evidence", request);
    }

    @PatchMapping("/verifications/{caseId}/decision")
    ResponseEntity<JsonNode> decideVerification(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.PATCH, "/api/v1/verifications/" + caseId + "/decision", request);
    }

    @PostMapping("/verifications/{caseId}/escalate")
    ResponseEntity<JsonNode> escalateVerification(@PathVariable("caseId") UUID caseId,
                                                   @RequestBody(required = false) JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/escalate", request);
    }

    @PostMapping("/notifications/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ResponseEntity<JsonNode> ingestNotificationEvent(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/events", request);
    }

    @GetMapping("/notifications/events")
    ResponseEntity<JsonNode> listNotificationEvents() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/events", null);
    }

    @PostMapping("/notifications/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ResponseEntity<JsonNode> sendNotification(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/send", request);
    }

    @PostMapping("/notifications/process")
    ResponseEntity<JsonNode> processNotifications(@RequestBody(required = false) JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/process", request);
    }

    @PostMapping("/notifications/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    ResponseEntity<JsonNode> registerNotificationDevice(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/devices", request);
    }

    @PostMapping("/notifications/webhooks/delivery")
    ResponseEntity<JsonNode> notificationDeliveryWebhook(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/webhooks/delivery", request);
    }

    @PostMapping("/notifications/templates")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<JsonNode> upsertNotificationTemplate(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/templates", request);
    }

    @GetMapping("/notifications/templates")
    ResponseEntity<JsonNode> listNotificationTemplates(@RequestParam(name = "templateKey", required = false) String templateKey) {
        String query = templateKey == null || templateKey.isBlank() ? "" : "?templateKey=" + templateKey;
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/templates" + query, null);
    }

    @GetMapping("/notifications/jobs")
    ResponseEntity<JsonNode> listNotificationJobs(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "recipientUserId", required = false) UUID recipientUserId
    ) {
        String query = queryString(
                status == null || status.isBlank() ? null : "status=" + status,
                recipientUserId == null ? null : "recipientUserId=" + recipientUserId
        );
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/jobs" + query, null);
    }

    @GetMapping("/notifications/dlq")
    ResponseEntity<JsonNode> listNotificationDeadLetters() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/dlq", null);
    }

    @GetMapping("/notifications/metrics")
    ResponseEntity<JsonNode> notificationMetrics() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/metrics", null);
    }

    @PatchMapping("/notifications/jobs/{jobId}/retry")
    ResponseEntity<JsonNode> retryNotificationJob(@PathVariable("jobId") UUID jobId) {
        return notificationServiceClient.forward(HttpMethod.PATCH, "/api/v1/notifications/jobs/" + jobId + "/retry", null);
    }

    private String queryString(String... parts) {
        List<String> values = new ArrayList<>();
        for (String part : parts) {
            if (part != null) {
                values.add(part);
            }
        }
        return values.isEmpty() ? "" : "?" + String.join("&", values);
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
                         @NotNull Urgency urgency, @NotBlank String locality, List<String> documents,
                         Double latitude, Double longitude, Instant availableFrom) { }

record NeedRequest(UUID id, UUID beneficiaryId, NeedCategory category, String description, Urgency urgency,
                   String locality, NeedStatus status, List<String> documents, Double latitude, Double longitude,
                   Instant availableFrom, Instant createdAt) {
    NeedRequest withStatus(NeedStatus nextStatus) {
        return new NeedRequest(id, beneficiaryId, category, description, urgency, locality, nextStatus, documents,
                latitude, longitude, availableFrom, createdAt);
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
    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);
    private final RestClient restClient;

    UserServiceClient(@Value("${services.user-service.base-url}") String baseUrl, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        log.info("forwarding Request to Path: {}, with method: {}, and body: {}", path, method, body);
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

@Component
class NeedServiceClient {
    private static final Logger log = LoggerFactory.getLogger(NeedServiceClient.class);
    private final RestClient restClient;

    NeedServiceClient(@Value("${services.need-management-service.base-url}") String baseUrl, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        log.info("forwarding request to need-management path: {}, method: {}, body: {}", path, method, body);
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

@Component
class NotificationServiceClient {
    private static final Logger log = LoggerFactory.getLogger(NotificationServiceClient.class);
    private final RestClient restClient;

    NotificationServiceClient(@Value("${services.notification-service.base-url}") String baseUrl, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        log.info("forwarding request to notification-service path: {}, method: {}, body: {}", path, method, body);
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

@Component
class VerificationServiceClient {
    private static final Logger log = LoggerFactory.getLogger(VerificationServiceClient.class);
    private final RestClient restClient;

    VerificationServiceClient(@Value("${services.verification-service.base-url}") String baseUrl, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        log.info("forwarding request to verification-service path: {}, method: {}, body: {}", path, method, body);
        if (body == null) {
            return restClient.method(method).uri(path).exchange((request, response) -> {
                JsonNode responseBody = response.bodyTo(JsonNode.class);
                return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders()).body(responseBody);
            });
        }
        return restClient.method(method).uri(path).body(body).exchange((request, response) -> {
            JsonNode responseBody = response.bodyTo(JsonNode.class);
            return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders()).body(responseBody);
        });
    }
}
