package org.helpinghands.gateway.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.helpinghands.gateway.client.NeedServiceClient;
import org.helpinghands.gateway.client.NotificationServiceClient;
import org.helpinghands.gateway.client.UserServiceClient;
import org.helpinghands.gateway.client.VerificationServiceClient;
import org.helpinghands.gateway.repository.PlatformRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
public class PlatformController {
    private static final Logger log = LoggerFactory.getLogger(PlatformController.class);
    private final PlatformRepository repository;
    private final UserServiceClient userServiceClient;
    private final NeedServiceClient needServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    private final VerificationServiceClient verificationServiceClient;

    public PlatformController(PlatformRepository repository,
                              UserServiceClient userServiceClient,
                              NeedServiceClient needServiceClient,
                              NotificationServiceClient notificationServiceClient,
                              VerificationServiceClient verificationServiceClient) {
        this.repository = repository;
        this.userServiceClient = userServiceClient;
        this.needServiceClient = needServiceClient;
        this.notificationServiceClient = notificationServiceClient;
        this.verificationServiceClient = verificationServiceClient;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "api-gateway");
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<JsonNode> createUser(@RequestBody JsonNode request) {
        log.info("Received CreateUser request {}", request);
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users", request);
    }

    @GetMapping("/users")
    public ResponseEntity<JsonNode> listUsers() {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users", null);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<JsonNode> getUser(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId, null);
    }

    @PatchMapping("/users/{userId}/profile")
    public ResponseEntity<JsonNode> updateProfile(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/users/" + userId + "/profile", request);
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<JsonNode> updateRole(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/role", request);
    }

    @PutMapping("/users/{userId}/preferences")
    public ResponseEntity<JsonNode> updatePreferences(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/preferences", request);
    }

    @PutMapping("/users/{userId}/address")
    public ResponseEntity<JsonNode> updateAddress(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PUT, "/api/v1/users/" + userId + "/address", request);
    }

    @PostMapping("/users/{userId}/kyc-documents")
    public ResponseEntity<JsonNode> submitKycDocument(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/kyc-documents", request);
    }

    @PatchMapping("/kyc-documents/{documentId}/review")
    public ResponseEntity<JsonNode> reviewKycDocument(@PathVariable("documentId") UUID documentId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/kyc-documents/" + documentId + "/review", request);
    }

    @PostMapping("/users/{userId}/trust-signals")
    public ResponseEntity<JsonNode> addTrustSignal(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/trust-signals", request);
    }

    @GetMapping("/users/{userId}/activity")
    public ResponseEntity<JsonNode> listUserActivity(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId + "/activity", null);
    }

    @PostMapping("/auth/sessions")
    public ResponseEntity<JsonNode> createSession(@RequestBody JsonNode request) {
        log.info("createSession {}", request);
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/auth/sessions", request);
    }

    @PatchMapping("/auth/sessions/{sessionId}")
    public ResponseEntity<JsonNode> verifySession(@PathVariable("sessionId") UUID sessionId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.PATCH, "/api/v1/auth/sessions/" + sessionId, request);
    }

    @PostMapping("/users/{userId}/admin-reviews")
    public ResponseEntity<JsonNode> createAdminReview(@PathVariable("userId") UUID userId, @RequestBody JsonNode request) {
        return userServiceClient.forward(HttpMethod.POST, "/api/v1/users/" + userId + "/admin-reviews", request);
    }

    @GetMapping("/users/{userId}/admin-reviews")
    public ResponseEntity<JsonNode> listAdminReviews(@PathVariable("userId") UUID userId) {
        return userServiceClient.forward(HttpMethod.GET, "/api/v1/users/" + userId + "/admin-reviews", null);
    }

    @GetMapping("/events")
    public ResponseEntity<JsonNode> listUserEvents() {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/events", null);
    }

    @PostMapping("/needs")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<JsonNode> createNeed(@RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs", request);
    }

    @GetMapping("/needs")
    public ResponseEntity<JsonNode> listNeeds() {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/needs", null);
    }

    @GetMapping("/needs/{needId}")
    public ResponseEntity<JsonNode> getNeed(@PathVariable("needId") UUID needId) {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/needs/" + needId, null);
    }

    @PatchMapping("/needs/{needId}/status")
    public ResponseEntity<JsonNode> updateNeedStatus(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.PATCH, "/api/v1/needs/" + needId + "/status", request);
    }

    @PostMapping("/needs/{needId}/assign")
    public ResponseEntity<JsonNode> assignNeed(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/assign", request);
    }

    @PostMapping("/needs/{needId}/evidence")
    public ResponseEntity<JsonNode> addNeedEvidence(@PathVariable("needId") UUID needId, @RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/evidence", request);
    }

    @PostMapping("/needs/{needId}/escalate")
    public ResponseEntity<JsonNode> escalateNeed(@PathVariable("needId") UUID needId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/escalate", request);
    }

    @PostMapping("/needs/{needId}/verify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<JsonNode> verifyNeed(@PathVariable("needId") UUID needId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/verify", request);
    }

    @PostMapping("/needs/{needId}/matches")
    public ResponseEntity<JsonNode> matchHelpers(@PathVariable("needId") UUID needId) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/needs/" + needId + "/matches", null);
    }

    @PostMapping("/commitments")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<JsonNode> createCommitment(@RequestBody JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/commitments", request);
    }

    @PostMapping("/fulfillments/{fulfillmentId}/confirm")
    public ResponseEntity<JsonNode> confirmFulfillment(@PathVariable("fulfillmentId") UUID fulfillmentId, @RequestBody(required = false) JsonNode request) {
        return needServiceClient.forward(HttpMethod.POST, "/api/v1/fulfillments/" + fulfillmentId + "/confirm", request);
    }

    @GetMapping("/impact/summary")
    public ResponseEntity<JsonNode> impactSummary() {
        return needServiceClient.forward(HttpMethod.GET, "/api/v1/impact/summary", null);
    }

    @PostMapping("/verifications")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<JsonNode> createVerification(@RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications", request);
    }

    @GetMapping("/verifications")
    public ResponseEntity<JsonNode> listVerifications(@RequestParam(name = "status", required = false) String status) {
        String query = status == null || status.isBlank() ? "" : "?status=" + status;
        return verificationServiceClient.forward(HttpMethod.GET, "/api/v1/verifications" + query, null);
    }

    @GetMapping("/verifications/{caseId}")
    public ResponseEntity<JsonNode> getVerification(@PathVariable("caseId") UUID caseId) {
        return verificationServiceClient.forward(HttpMethod.GET, "/api/v1/verifications/" + caseId, null);
    }

    @PostMapping("/verifications/{caseId}/documents")
    public ResponseEntity<JsonNode> addVerificationDocument(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/documents", request);
    }

    @PatchMapping("/verifications/{caseId}/documents/{documentId}")
    public ResponseEntity<JsonNode> reviewVerificationDocument(@PathVariable("caseId") UUID caseId,
                                                                @PathVariable("documentId") UUID documentId,
                                                                @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.PATCH,
                "/api/v1/verifications/" + caseId + "/documents/" + documentId, request);
    }

    @PostMapping("/verifications/{caseId}/assign")
    public ResponseEntity<JsonNode> assignVerifier(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/assign", request);
    }

    @PostMapping("/verifications/{caseId}/field-checks")
    public ResponseEntity<JsonNode> addFieldCheck(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/field-checks", request);
    }

    @PostMapping("/verifications/{caseId}/evidence")
    public ResponseEntity<JsonNode> addVerificationEvidence(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/evidence", request);
    }

    @PatchMapping("/verifications/{caseId}/decision")
    public ResponseEntity<JsonNode> decideVerification(@PathVariable("caseId") UUID caseId, @RequestBody JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.PATCH, "/api/v1/verifications/" + caseId + "/decision", request);
    }

    @PostMapping("/verifications/{caseId}/escalate")
    public ResponseEntity<JsonNode> escalateVerification(@PathVariable("caseId") UUID caseId,
                                                           @RequestBody(required = false) JsonNode request) {
        return verificationServiceClient.forward(HttpMethod.POST, "/api/v1/verifications/" + caseId + "/escalate", request);
    }

    @PostMapping("/notifications/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<JsonNode> ingestNotificationEvent(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/events", request);
    }

    @GetMapping("/notifications/events")
    public ResponseEntity<JsonNode> listNotificationEvents() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/events", null);
    }

    @PostMapping("/notifications/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<JsonNode> sendNotification(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/send", request);
    }

    @PostMapping("/notifications/process")
    public ResponseEntity<JsonNode> processNotifications(@RequestBody(required = false) JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/process", request);
    }

    @PostMapping("/notifications/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<JsonNode> registerNotificationDevice(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/devices", request);
    }

    @PostMapping("/notifications/webhooks/delivery")
    public ResponseEntity<JsonNode> notificationDeliveryWebhook(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/webhooks/delivery", request);
    }

    @PostMapping("/notifications/templates")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<JsonNode> upsertNotificationTemplate(@RequestBody JsonNode request) {
        return notificationServiceClient.forward(HttpMethod.POST, "/api/v1/notifications/templates", request);
    }

    @GetMapping("/notifications/templates")
    public ResponseEntity<JsonNode> listNotificationTemplates(@RequestParam(name = "templateKey", required = false) String templateKey) {
        String query = templateKey == null || templateKey.isBlank() ? "" : "?templateKey=" + templateKey;
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/templates" + query, null);
    }

    @GetMapping("/notifications/jobs")
    public ResponseEntity<JsonNode> listNotificationJobs(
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
    public ResponseEntity<JsonNode> listNotificationDeadLetters() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/dlq", null);
    }

    @GetMapping("/notifications/metrics")
    public ResponseEntity<JsonNode> notificationMetrics() {
        return notificationServiceClient.forward(HttpMethod.GET, "/api/v1/notifications/metrics", null);
    }

    @PatchMapping("/notifications/jobs/{jobId}/retry")
    public ResponseEntity<JsonNode> retryNotificationJob(@PathVariable("jobId") UUID jobId) {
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
