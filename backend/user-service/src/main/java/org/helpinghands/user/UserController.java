package org.helpinghands.user;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private final UserService service;

    UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "user-service");
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    UserSummary register(@Valid @RequestBody CreateUserRequest request) {
        log.info("Received CreateUser request {}", request);
        return service.register(request);
    }

    @GetMapping("/users")
    List<UserProfile> listUsers() {
        return service.listUsers();
    }

    @GetMapping("/users/{userId}")
    UserSummary getUser(@PathVariable("userId") UUID userId) {
        return service.getUser(userId);
    }

    @PatchMapping("/users/{userId}/profile")
    UserProfile updateProfile(@PathVariable("userId") UUID userId, @Valid @RequestBody UpdateProfileRequest request) {
        return service.updateProfile(userId, request);
    }

    @PutMapping("/users/{userId}/role")
    UserProfile updateRole(@PathVariable("userId") UUID userId, @Valid @RequestBody UpdateRoleRequest request) {
        return service.updateRole(userId, request);
    }

    @PutMapping("/users/{userId}/preferences")
    Preferences updatePreferences(@PathVariable("userId") UUID userId, @Valid @RequestBody PreferencesRequest request) {
        return service.updatePreferences(userId, request);
    }

    @PutMapping("/users/{userId}/address")
    Address updateAddress(@PathVariable("userId") UUID userId, @Valid @RequestBody AddressRequest request) {
        return service.updateAddress(userId, request);
    }

    @PostMapping("/users/{userId}/kyc-documents")
    @ResponseStatus(HttpStatus.CREATED)
    KycDocument submitKycDocument(@PathVariable("userId") UUID userId, @Valid @RequestBody SubmitKycDocumentRequest request) {
        return service.submitKycDocument(userId, request);
    }

    @PatchMapping("/kyc-documents/{documentId}/review")
    KycDocument reviewKycDocument(@PathVariable("documentId") UUID documentId, @Valid @RequestBody ReviewKycRequest request) {
        return service.reviewKycDocument(documentId, request);
    }

    @PostMapping("/users/{userId}/trust-signals")
    @ResponseStatus(HttpStatus.CREATED)
    TrustSignal addTrustSignal(@PathVariable("userId") UUID userId, @Valid @RequestBody TrustSignalRequest request) {
        return service.addTrustSignal(userId, request);
    }

    @GetMapping("/users/{userId}/activity")
    List<ActivityLog> listActivity(@PathVariable("userId") UUID userId) {
        return service.listActivity(userId);
    }

    @PostMapping("/auth/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    UserSession createSession(@Valid @RequestBody CreateSessionRequest request) {
        log.info("Create session {}", request);
        return service.createSession(request);
    }

    @PatchMapping("/auth/sessions/{sessionId}")
    UserSession verifySession(@PathVariable("sessionId") UUID sessionId, @Valid @RequestBody VerifySessionRequest request) {
        return service.verifySession(sessionId, request);
    }

    @PostMapping("/users/{userId}/admin-reviews")
    @ResponseStatus(HttpStatus.CREATED)
    AdminReviewAction createAdminReview(@PathVariable("userId") UUID userId, @Valid @RequestBody AdminReviewRequest request) {
        return service.createAdminReview(userId, request);
    }

    @GetMapping("/users/{userId}/admin-reviews")
    List<AdminReviewAction> listAdminReviews(@PathVariable("userId") UUID userId) {
        return service.listAdminReviews(userId);
    }

    @GetMapping("/events")
    List<DomainEvent> listDomainEvents() {
        return service.listDomainEvents();
    }
}
