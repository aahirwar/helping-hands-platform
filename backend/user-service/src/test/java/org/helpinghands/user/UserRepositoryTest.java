package org.helpinghands.user;

import org.helpinghands.user.model.KycDocument;
import org.helpinghands.user.model.KycDocumentType;
import org.helpinghands.user.model.KycStatus;
import org.helpinghands.user.model.OnboardingStatus;
import org.helpinghands.user.model.Preferences;
import org.helpinghands.user.model.Role;
import org.helpinghands.user.model.UserProfile;
import org.helpinghands.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Test
    @DisplayName("Should create and find user")
    void testCreateAndFindUser() {
        UUID userId = UUID.randomUUID();
        UserProfile user = new UserProfile(
                userId,
                Role.HELPER,
                "Helper User",
                "+15551234567",
                "helper@example.com",
                "Sector 4",
                List.of("EDUCATION", "MEDICAL"),
                15,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );

        repository.createUser(user);

        assertThat(repository.userExists(userId)).isTrue();
        Optional<UserProfile> found = repository.findUser(userId);
        assertThat(found).isPresent();
        assertThat(found.get().displayName()).isEqualTo("Helper User");
    }

    @Test
    @DisplayName("Should save and retrieve user preferences")
    void testSaveAndFindPreferences() {
        UUID userId = UUID.randomUUID();
        UserProfile user = new UserProfile(
                userId,
                Role.BENEFICIARY,
                "Beneficiary User",
                "+15551234568",
                "beneficiary@example.com",
                "Sector 5",
                List.of(),
                0,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );
        repository.createUser(user);

        Preferences preferences = new Preferences(
                userId,
                "es",
                List.of("EMAIL", "SMS"),
                true,
                false,
                true,
                Instant.now()
        );

        repository.savePreferences(preferences);

        Optional<Preferences> found = repository.findPreferences(userId);
        assertThat(found).isPresent();
        assertThat(found.get().preferredLanguage()).isEqualTo("es");
        assertThat(found.get().notificationChannels()).containsExactly("EMAIL", "SMS");
    }

    @Test
    @DisplayName("Should create and review KYC document")
    void testKycDocumentFlow() {
        UUID userId = UUID.randomUUID();
        UserProfile user = new UserProfile(
                userId,
                Role.HELPER,
                "KYC User",
                "+15551234569",
                "kyc@example.com",
                "Sector 6",
                List.of(),
                0,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );
        repository.createUser(user);

        UUID docId = UUID.randomUUID();
        KycDocument document = new KycDocument(
                docId,
                userId,
                KycDocumentType.AADHAAR,
                "s3://kyc/dl-user.pdf",
                KycStatus.IN_REVIEW,
                null,
                "Please verify identity document",
                Instant.now(),
                null
        );

        repository.createKycDocument(document);

        Optional<KycDocument> found = repository.findKycDocument(docId);
        assertThat(found).isPresent();
        assertThat(found.get().status()).isEqualTo(KycStatus.IN_REVIEW);

        KycDocument reviewed = new KycDocument(
                docId,
                userId,
                KycDocumentType.AADHAAR,
                "s3://kyc/dl-user.pdf",
                KycStatus.APPROVED,
                userId,
                "Approved after review",
                found.get().submittedAt(),
                Instant.now()
        );

        repository.reviewKycDocument(reviewed);

        Optional<KycDocument> updated = repository.findKycDocument(docId);
        assertThat(updated).isPresent();
        assertThat(updated.get().status()).isEqualTo(KycStatus.APPROVED);
    }
}
