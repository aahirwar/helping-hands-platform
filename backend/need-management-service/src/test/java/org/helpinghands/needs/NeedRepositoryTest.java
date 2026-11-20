package org.helpinghands.needs;

import org.helpinghands.needs.model.Commitment;
import org.helpinghands.needs.model.CommitmentStatus;
import org.helpinghands.needs.model.FulfillmentRecord;
import org.helpinghands.needs.model.FulfillmentStatus;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.Role;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.repository.NeedRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class NeedRepositoryTest {

    @Autowired
    private NeedRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID createTestUser(Role role) {
        UUID userId = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO users (id, role, display_name, phone, email, locality, trust_score, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                userId, role.name(), "Test User", "+1" + System.nanoTime() % 10000000000L, "test@example.com", "Central", 10, Timestamp.from(Instant.now())
        );
        return userId;
    }

    @Test
    @DisplayName("Should create, find, and update need request")
    void testCreateAndFindNeed() {
        UUID beneficiaryId = createTestUser(Role.BENEFICIARY);
        UUID needId = UUID.randomUUID();

        NeedRequest need = new NeedRequest(
                needId,
                beneficiaryId,
                NeedCategory.FOOD_SHELTER,
                "Food supply request",
                Urgency.HIGH,
                "Central",
                NeedStatus.SUBMITTED,
                List.of("doc.png"),
                20,
                "TeamA",
                28.6,
                77.2,
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Instant.now(),
                Instant.now()
        );

        repository.createNeed(need);

        assertThat(repository.needExists(needId)).isTrue();
        Optional<NeedRequest> found = repository.findNeed(needId);
        assertThat(found).isPresent();
        assertThat(found.get().category()).isEqualTo(NeedCategory.FOOD_SHELTER);
        assertThat(found.get().description()).isEqualTo("Food supply request");

        repository.updateNeedStatus(needId, NeedStatus.VERIFIED, Instant.now());
        Optional<NeedRequest> updated = repository.findNeed(needId);
        assertThat(updated).isPresent();
        assertThat(updated.get().status()).isEqualTo(NeedStatus.VERIFIED);
    }

    @Test
    @DisplayName("Should create commitment and fulfillment records")
    void testCommitmentAndFulfillment() {
        UUID beneficiaryId = createTestUser(Role.BENEFICIARY);
        UUID helperId = createTestUser(Role.HELPER);
        UUID needId = UUID.randomUUID();

        NeedRequest need = new NeedRequest(
                needId,
                beneficiaryId,
                NeedCategory.MEDICAL,
                "Medicine needed",
                Urgency.MEDIUM,
                "Central",
                NeedStatus.VERIFIED,
                List.of(),
                10,
                null,
                null,
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );
        repository.createNeed(need);

        UUID commitmentId = UUID.randomUUID();
        Commitment commitment = new Commitment(
                commitmentId,
                needId,
                helperId,
                "MEDICINE_SUPPLY",
                CommitmentStatus.ACTIVE,
                Instant.now()
        );
        repository.createCommitment(commitment);

        Optional<Commitment> foundCommitment = repository.findCommitment(commitmentId);
        assertThat(foundCommitment).isPresent();
        assertThat(foundCommitment.get().status()).isEqualTo(CommitmentStatus.ACTIVE);

        UUID fulfillmentId = UUID.randomUUID();
        FulfillmentRecord fulfillment = new FulfillmentRecord(
                fulfillmentId,
                commitmentId,
                "s3://proof/medicine.jpg",
                false,
                FulfillmentStatus.IN_PROGRESS,
                null
        );
        repository.createFulfillment(fulfillment);

        Optional<FulfillmentRecord> foundFulfillment = repository.findFulfillment(fulfillmentId);
        assertThat(foundFulfillment).isPresent();
        assertThat(foundFulfillment.get().proofUri()).isEqualTo("s3://proof/medicine.jpg");
    }
}
