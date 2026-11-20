package org.helpinghands.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.helpinghands.user.model.ActivityLog;
import org.helpinghands.user.model.CreateSessionRequest;
import org.helpinghands.user.model.CreateUserRequest;
import org.helpinghands.user.model.DomainEvent;
import org.helpinghands.user.model.KycDocument;
import org.helpinghands.user.model.KycDocumentType;
import org.helpinghands.user.model.KycStatus;
import org.helpinghands.user.model.OnboardingStatus;
import org.helpinghands.user.model.Preferences;
import org.helpinghands.user.model.Role;
import org.helpinghands.user.model.SessionChannel;
import org.helpinghands.user.model.SubmitKycDocumentRequest;
import org.helpinghands.user.model.UserProfile;
import org.helpinghands.user.model.UserSession;
import org.helpinghands.user.model.UserSummary;
import org.helpinghands.user.model.VerifySessionRequest;
import org.helpinghands.user.repository.UserRepository;
import org.helpinghands.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;

    private UserService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new UserService(repository, objectMapper);
    }

    @Test
    @DisplayName("Should successfully register a new user")
    void testRegisterUser() {
        CreateUserRequest request = new CreateUserRequest(
                Role.HELPER,
                "Jane Doe",
                "+12345678901",
                "jane.doe@example.com",
                "South District",
                List.of("FOOD_SHELTER"),
                null,
                null
        );

        when(repository.findUser(any())).thenAnswer(invocation -> {
            UUID id = invocation.getArgument(0);
            return Optional.of(new UserProfile(
                    id,
                    Role.HELPER,
                    "Jane Doe",
                    "+12345678901",
                    "jane.doe@example.com",
                    "South District",
                    List.of("FOOD_SHELTER"),
                    50,
                    OnboardingStatus.REGISTERED,
                    KycStatus.NOT_STARTED,
                    Instant.now(),
                    Instant.now()
            ));
        });
        when(repository.findPreferences(any())).thenReturn(Optional.empty());
        when(repository.findAddress(any())).thenReturn(Optional.empty());
        when(repository.listKycDocuments(any())).thenReturn(List.of());
        when(repository.listTrustSignals(any())).thenReturn(List.of());

        UserSummary summary = service.register(request);

        assertThat(summary).isNotNull();
        assertThat(summary.profile().displayName()).isEqualTo("Jane Doe");
        assertThat(summary.profile().role()).isEqualTo(Role.HELPER);
        assertThat(summary.profile().onboardingStatus()).isEqualTo(OnboardingStatus.REGISTERED);

        verify(repository).createUser(any(UserProfile.class));
        verify(repository).createActivity(any(ActivityLog.class));
        verify(repository).createDomainEvent(any(DomainEvent.class));
    }

    @Test
    @DisplayName("Should get user with preferences, address, and KYC documents")
    void testGetUser() {
        UUID userId = UUID.randomUUID();
        UserProfile profile = new UserProfile(
                userId,
                Role.HELPER,
                "Jane Doe",
                "+12345678901",
                "jane.doe@example.com",
                "South District",
                List.of("FOOD_SHELTER"),
                10,
                OnboardingStatus.ACTIVE,
                KycStatus.APPROVED,
                Instant.now(),
                Instant.now()
        );

        when(repository.findUser(userId)).thenReturn(Optional.of(profile));
        when(repository.findPreferences(userId)).thenReturn(Optional.of(new Preferences(
                userId, "en", List.of("SMS"), true, true, true, Instant.now()
        )));
        when(repository.findAddress(userId)).thenReturn(Optional.empty());
        when(repository.listKycDocuments(userId)).thenReturn(List.of());
        when(repository.listTrustSignals(userId)).thenReturn(List.of());

        UserSummary summary = service.getUser(userId);

        assertThat(summary).isNotNull();
        assertThat(summary.profile().id()).isEqualTo(userId);
        assertThat(summary.preferences()).isNotNull();
    }

    @Test
    @DisplayName("Should submit KYC document and update status")
    void testSubmitKycDocument() {
        UUID userId = UUID.randomUUID();
        UserProfile profile = new UserProfile(
                userId,
                Role.HELPER,
                "Jane Doe",
                "+12345678901",
                "jane.doe@example.com",
                "South District",
                List.of(),
                0,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );
        when(repository.findUser(userId)).thenReturn(Optional.of(profile));

        SubmitKycDocumentRequest request = new SubmitKycDocumentRequest(
                KycDocumentType.AADHAAR,
                "s3://kyc/aadhaar-123.jpg"
        );

        KycDocument document = service.submitKycDocument(userId, request);

        assertThat(document).isNotNull();
        assertThat(document.userId()).isEqualTo(userId);
        assertThat(document.status()).isEqualTo(KycStatus.IN_REVIEW);

        verify(repository).createKycDocument(any(KycDocument.class));
        verify(repository).updateUserKycStatus(eq(userId), eq(KycStatus.IN_REVIEW), eq(OnboardingStatus.KYC_PENDING), any());
    }

    @Test
    @DisplayName("Should create and verify session with OTP")
    void testCreateAndVerifySession() {
        UUID userId = UUID.randomUUID();
        UserProfile profile = new UserProfile(
                userId,
                Role.HELPER,
                "Jane Doe",
                "+12345678901",
                "jane.doe@example.com",
                "South District",
                List.of(),
                0,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );
        when(repository.findUser(userId)).thenReturn(Optional.of(profile));

        CreateSessionRequest sessionRequest = new CreateSessionRequest(
                userId,
                SessionChannel.SMS,
                "+12345678901"
        );

        UserSession session = service.createSession(sessionRequest);
        assertThat(session).isNotNull();
        assertThat(session.otpVerified()).isFalse();

        when(repository.findSession(session.id())).thenReturn(Optional.of(session));

        UserSession verifiedSession = service.verifySession(session.id(), new VerifySessionRequest(true));
        assertThat(verifiedSession.otpVerified()).isTrue();
        verify(repository).updateSession(any(UserSession.class));
    }
}
