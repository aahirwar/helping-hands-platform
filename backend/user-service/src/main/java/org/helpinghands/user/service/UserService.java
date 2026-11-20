package org.helpinghands.user.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.helpinghands.user.model.ActivityLog;
import org.helpinghands.user.model.Address;
import org.helpinghands.user.model.AddressRequest;
import org.helpinghands.user.model.AdminAction;
import org.helpinghands.user.model.AdminReviewAction;
import org.helpinghands.user.model.AdminReviewRequest;
import org.helpinghands.user.model.CreateSessionRequest;
import org.helpinghands.user.model.CreateUserRequest;
import org.helpinghands.user.model.DomainEvent;
import org.helpinghands.user.model.KycDocument;
import org.helpinghands.user.model.KycDocumentType;
import org.helpinghands.user.model.KycStatus;
import org.helpinghands.user.model.OnboardingStatus;
import org.helpinghands.user.model.Preferences;
import org.helpinghands.user.model.PreferencesRequest;
import org.helpinghands.user.model.ReviewKycRequest;
import org.helpinghands.user.model.Role;
import org.helpinghands.user.model.SubmitKycDocumentRequest;
import org.helpinghands.user.model.TrustSignal;
import org.helpinghands.user.model.TrustSignalRequest;
import org.helpinghands.user.model.UpdateProfileRequest;
import org.helpinghands.user.model.UpdateRoleRequest;
import org.helpinghands.user.model.UserProfile;
import org.helpinghands.user.model.UserSession;
import org.helpinghands.user.model.UserSummary;
import org.helpinghands.user.model.VerifySessionRequest;
import org.helpinghands.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository repository;
    private final ObjectMapper objectMapper;

    public UserService(UserRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public UserSummary register(CreateUserRequest request) {
        Instant now = Instant.now();
        UserProfile user = new UserProfile(
                UUID.randomUUID(),
                request.role(),
                request.displayName(),
                request.phone(),
                request.email(),
                request.locality(),
                safeList(request.helpAreas()),
                initialTrustScore(request.role()),
                request.address() == null ? OnboardingStatus.REGISTERED : OnboardingStatus.PROFILE_COMPLETED,
                KycStatus.NOT_STARTED,
                now,
                now
        );
        repository.createUser(user);

        if (request.preferences() != null) {
            repository.savePreferences(toPreferences(user.id(), request.preferences(), now));
        }
        if (request.address() != null) {
            repository.saveAddress(toAddress(user.id(), request.address(), now));
        }

        audit(user.id(), user.id(), "USER_REGISTERED", "Registered as " + user.role());
        event(user.id(), "UserRegistered", Map.of("userId", user.id(), "role", user.role()));
        return getUser(user.id());
    }

    public List<UserProfile> listUsers() {
        return repository.listUsers();
    }

    public UserSummary getUser(UUID id) {
        UserProfile profile = requireUser(id);
        return new UserSummary(
                profile,
                repository.findPreferences(id).orElse(null),
                repository.findAddress(id).orElse(null),
                repository.listKycDocuments(id),
                repository.listTrustSignals(id)
        );
    }

    @Transactional
    public UserProfile updateProfile(UUID userId, UpdateProfileRequest request) {
        UserProfile existing = requireUser(userId);
        repository.updateProfile(userId, request, OnboardingStatus.PROFILE_COMPLETED, Instant.now());
        audit(userId, userId, "PROFILE_UPDATED", "Profile details updated");
        event(userId, "UserProfileUpdated", Map.of("userId", userId, "role", existing.role()));
        return requireUser(userId);
    }

    @Transactional
    public UserProfile updateRole(UUID userId, UpdateRoleRequest request) {
        requireUser(userId);
        repository.updateRole(userId, request.role(), Instant.now());
        audit(userId, userId, "ROLE_UPDATED", "Role changed to " + request.role());
        event(userId, "UserRoleChanged", Map.of("userId", userId, "role", request.role()));
        return requireUser(userId);
    }

    @Transactional
    public Preferences updatePreferences(UUID userId, PreferencesRequest request) {
        requireUser(userId);
        Preferences preferences = toPreferences(userId, request, Instant.now());
        repository.savePreferences(preferences);
        audit(userId, userId, "PREFERENCES_UPDATED", "Preferences and consent updated");
        event(userId, "UserConsentUpdated", Map.of(
                "userId", userId,
                "consentShareProfile", preferences.consentShareProfile(),
                "consentContact", preferences.consentContact(),
                "consentDataProcessing", preferences.consentDataProcessing()
        ));
        return preferences;
    }

    @Transactional
    public Address updateAddress(UUID userId, AddressRequest request) {
        requireUser(userId);
        Address address = toAddress(userId, request, Instant.now());
        repository.saveAddress(address);
        audit(userId, userId, "ADDRESS_UPDATED", "Address and geo profile updated");
        event(userId, "UserAddressUpdated", Map.of("userId", userId, "city", address.city(), "state", address.state()));
        return address;
    }

    @Transactional
    public KycDocument submitKycDocument(UUID userId, SubmitKycDocumentRequest request) {
        requireUser(userId);
        Instant now = Instant.now();
        KycDocument document = new KycDocument(
                UUID.randomUUID(),
                userId,
                request.documentType(),
                request.documentUri(),
                KycStatus.IN_REVIEW,
                null,
                null,
                now,
                null
        );
        repository.createKycDocument(document);
        repository.updateUserKycStatus(userId, KycStatus.IN_REVIEW, OnboardingStatus.KYC_PENDING, now);
        audit(userId, userId, "KYC_DOCUMENT_SUBMITTED", "Submitted " + request.documentType());
        event(userId, "KycVerificationRequested", Map.of("userId", userId, "documentId", document.id(), "documentType", document.documentType()));
        return document;
    }

    @Transactional
    public KycDocument reviewKycDocument(UUID documentId, ReviewKycRequest request) {
        KycDocument current = repository.findKycDocument(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "KYC document not found"));
        if (request.reviewerId() != null && !repository.userExists(request.reviewerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown reviewerId");
        }
        Instant now = Instant.now();
        KycDocument reviewed = new KycDocument(
                current.id(),
                current.userId(),
                current.documentType(),
                current.documentUri(),
                request.status(),
                request.reviewerId(),
                request.notes(),
                current.submittedAt(),
                now
        );
        repository.reviewKycDocument(reviewed);
        repository.updateUserKycStatus(
                reviewed.userId(),
                request.status(),
                request.status() == KycStatus.APPROVED ? OnboardingStatus.ACTIVE : OnboardingStatus.KYC_PENDING,
                now
        );
        audit(reviewed.userId(), request.reviewerId(), "KYC_REVIEWED", "KYC status changed to " + request.status());
        event(reviewed.userId(), "KycStatusChanged", Map.of("userId", reviewed.userId(), "documentId", reviewed.id(), "status", reviewed.status()));
        return reviewed;
    }

    @Transactional
    public TrustSignal addTrustSignal(UUID userId, TrustSignalRequest request) {
        requireUser(userId);
        Instant now = Instant.now();
        TrustSignal signal = new TrustSignal(
                UUID.randomUUID(),
                userId,
                request.signalType(),
                request.scoreDelta(),
                request.source(),
                request.notes(),
                now
        );
        repository.createTrustSignal(signal);
        repository.applyTrustDelta(userId, request.scoreDelta(), now);
        audit(userId, null, "TRUST_SIGNAL_ADDED", request.signalType() + " " + request.scoreDelta());
        event(userId, "TrustSignalRecorded", Map.of("userId", userId, "signalType", signal.signalType(), "scoreDelta", signal.scoreDelta()));
        return signal;
    }

    @Transactional
    public UserSession createSession(CreateSessionRequest request) {
        requireUser(request.userId());
        Instant now = Instant.now();
        UserSession session = new UserSession(
                UUID.randomUUID(),
                request.userId(),
                request.channel(),
                request.subject(),
                false,
                now.plus(10, ChronoUnit.MINUTES),
                now
        );
        repository.createSession(session);
        audit(request.userId(), request.userId(), "SESSION_CREATED", "Session created for " + request.channel());
        event(request.userId(), "OtpRequested", Map.of("userId", request.userId(), "channel", request.channel()));
        return session;
    }

    @Transactional
    public UserSession verifySession(UUID sessionId, VerifySessionRequest request) {
        UserSession current = repository.findSession(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        UserSession updated = new UserSession(
                current.id(),
                current.userId(),
                current.channel(),
                current.subject(),
                request.otpVerified(),
                current.expiresAt(),
                current.createdAt()
        );
        repository.updateSession(updated);
        audit(current.userId(), current.userId(), "SESSION_VERIFIED", "OTP verification changed to " + request.otpVerified());
        event(current.userId(), "SessionVerificationChanged", Map.of("userId", current.userId(), "sessionId", current.id(), "otpVerified", updated.otpVerified()));
        return updated;
    }

    public List<ActivityLog> listActivity(UUID userId) {
        requireUser(userId);
        return repository.listActivity(userId);
    }

    public List<DomainEvent> listDomainEvents() {
        return repository.listDomainEvents();
    }

    @Transactional
    public AdminReviewAction createAdminReview(UUID targetUserId, AdminReviewRequest request) {
        requireUser(targetUserId);
        if (request.adminId() != null && !repository.userExists(request.adminId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown adminId");
        }
        Instant now = Instant.now();
        AdminReviewAction action = new AdminReviewAction(UUID.randomUUID(), targetUserId, request.adminId(), request.action(), request.notes(), now);
        repository.createAdminReview(action);
        if (request.action() == AdminAction.SUSPEND) {
            UserProfile current = requireUser(targetUserId);
            repository.updateUserKycStatus(targetUserId, current.kycStatus(), OnboardingStatus.SUSPENDED, now);
        } else if (request.action() == AdminAction.REINSTATE) {
            UserProfile current = requireUser(targetUserId);
            repository.updateUserKycStatus(targetUserId, current.kycStatus(), OnboardingStatus.ACTIVE, now);
        }
        audit(targetUserId, request.adminId(), "ADMIN_REVIEW_ACTION", request.action().name());
        event(targetUserId, "AdminReviewActionRecorded", Map.of("userId", targetUserId, "action", request.action()));
        return action;
    }

    public List<AdminReviewAction> listAdminReviews(UUID userId) {
        requireUser(userId);
        return repository.listAdminReviews(userId);
    }

    private UserProfile requireUser(UUID id) {
        return repository.findUser(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Preferences toPreferences(UUID userId, PreferencesRequest request, Instant now) {
        return new Preferences(
                userId,
                blankToDefault(request.preferredLanguage(), "en"),
                safeList(request.notificationChannels()),
                request.consentShareProfile(),
                request.consentContact(),
                request.consentDataProcessing(),
                now
        );
    }

    private Address toAddress(UUID userId, AddressRequest request, Instant now) {
        return new Address(
                userId,
                request.line1(),
                request.line2(),
                request.city(),
                request.state(),
                request.postalCode(),
                blankToDefault(request.country(), "IN"),
                request.latitude(),
                request.longitude(),
                request.serviceRadiusKm(),
                now
        );
    }

    private void audit(UUID userId, UUID actorId, String action, String details) {
        repository.createActivity(new ActivityLog(UUID.randomUUID(), userId, actorId, action, details, Instant.now()));
    }

    private void event(UUID aggregateId, String eventType, Map<String, ?> payload) {
        repository.createDomainEvent(new DomainEvent(UUID.randomUUID(), aggregateId, eventType, payload(payload), false, Instant.now()));
    }

    private String payload(Map<String, ?> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize domain event payload", exception);
        }
    }

    private int initialTrustScore(Role role) {
        return role == Role.HELPER || role == Role.ORGANIZATION ? 50 : 0;
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
