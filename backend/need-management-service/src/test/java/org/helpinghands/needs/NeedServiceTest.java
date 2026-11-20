package org.helpinghands.needs;

import org.helpinghands.needs.model.Commitment;
import org.helpinghands.needs.model.CommitmentStatus;
import org.helpinghands.needs.model.CreateCommitmentRequest;
import org.helpinghands.needs.model.CreateNeedRequest;
import org.helpinghands.needs.model.FulfillmentRecord;
import org.helpinghands.needs.model.HelperMatch;
import org.helpinghands.needs.model.NeedAuditLog;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedDomainEvent;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.Role;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.model.UserProfile;
import org.helpinghands.needs.repository.NeedRepository;
import org.helpinghands.needs.service.NeedService;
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
class NeedServiceTest {

    @Mock
    private NeedRepository repository;

    private NeedService service;

    @BeforeEach
    void setUp() {
        service = new NeedService(repository);
    }

    @Test
    @DisplayName("Should successfully create need request")
    void testCreateNeed() {
        UUID beneficiaryId = UUID.randomUUID();
        System.out.println("BeneficiaryId: " + beneficiaryId);
        when(repository.findUser(beneficiaryId)).thenReturn(Optional.of(new UserProfile(
                beneficiaryId,
                Role.BENEFICIARY,
                "Asha",
                "+911234567890",
                "asha@example.com",
                "North Zone",
                List.of(),
                80
        )));

        System.out.println("BeneficiaryId: " + beneficiaryId);
        CreateNeedRequest request = new CreateNeedRequest(
                beneficiaryId,
                NeedCategory.FOOD_SHELTER,
                "Food packets needed for 5 families",
                Urgency.HIGH,
                "North Zone",
                List.of("proof.png"),
                28.61,
                77.20,
                Instant.now()
        );

        NeedRequest created = service.createNeed(request);

        assertThat(created).isNotNull();
        assertThat(created.beneficiaryId()).isEqualTo(beneficiaryId);
        assertThat(created.category()).isEqualTo(NeedCategory.FOOD_SHELTER);
        assertThat(created.status()).isEqualTo(NeedStatus.SUBMITTED);
        assertThat(created.priorityScore()).isGreaterThan(0);

        verify(repository).createNeed(any(NeedRequest.class));
        verify(repository).createAudit(any(NeedAuditLog.class));
        verify(repository).createEvent(any(NeedDomainEvent.class));
    }

    @Test
    @DisplayName("Should match helpers based on locality and help area")
    void testMatchHelpers() {
        UUID needId = UUID.randomUUID();
        UUID beneficiaryId = UUID.randomUUID();
        NeedRequest need = new NeedRequest(
                needId,
                beneficiaryId,
                NeedCategory.MEDICAL,
                "Oxygen cylinders required",
                Urgency.CRITICAL,
                "Central City",
                NeedStatus.VERIFIED,
                List.of(),
                100,
                "MedicalTeam",
                null,
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        UUID helperId = UUID.randomUUID();
        UserProfile helper = new UserProfile(
                helperId,
                Role.HELPER,
                "Dr. John",
                "+1234567890",
                "drjohn@example.com",
                "Central City",
                List.of("MEDICAL"),
                90
        );

        when(repository.findNeed(needId)).thenReturn(Optional.of(need));
        when(repository.listHelpers()).thenReturn(List.of(helper));

        List<HelperMatch> matches = service.matchHelpers(needId);

        System.out.println("matches: " + matches);
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).helperId()).isEqualTo(helperId);
        assertThat(matches.get(0).score()).isGreaterThan(50);
    }

    @Test
    @DisplayName("Should create commitment for need")
    void testCreateCommitment() {
        UUID needId = UUID.randomUUID();
        UUID helperId = UUID.randomUUID();
        UUID beneficiaryId = UUID.randomUUID();

        NeedRequest need = new NeedRequest(
                needId,
                beneficiaryId,
                NeedCategory.EDUCATION,
                "Books for school kids",
                Urgency.MEDIUM,
                "West Zone",
                NeedStatus.VERIFIED,
                List.of(),
                50,
                null,
                null,
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        when(repository.needExists(needId)).thenReturn(true);
        when(repository.findUser(helperId)).thenReturn(Optional.of(new UserProfile(
                helperId,
                Role.HELPER,
                "Helper One",
                "+911111111111",
                "helper@example.com",
                "West Zone",
                List.of("EDUCATION"),
                70
        )));

        CreateCommitmentRequest request = new CreateCommitmentRequest(
                needId,
                helperId,
                "BOOK_DONATION"
        );

        Commitment commitment = service.createCommitment(request);

        assertThat(commitment).isNotNull();
        assertThat(commitment.needId()).isEqualTo(needId);
        assertThat(commitment.helperId()).isEqualTo(helperId);
        assertThat(commitment.status()).isEqualTo(CommitmentStatus.ACTIVE);

        verify(repository).createCommitment(any(Commitment.class));
        verify(repository).createFulfillment(any(FulfillmentRecord.class));
        verify(repository).updateNeedStatus(eq(needId), eq(NeedStatus.MATCHED), any(Instant.class));
    }
}
