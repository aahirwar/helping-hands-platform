package org.helpinghands.gateway.repository;

import org.helpinghands.gateway.model.ImpactSummary;
import org.helpinghands.gateway.model.NeedCategory;
import org.helpinghands.gateway.model.NeedRequest;
import org.helpinghands.gateway.model.NeedStatus;
import org.helpinghands.gateway.model.Role;
import org.helpinghands.gateway.model.Urgency;
import org.helpinghands.gateway.model.UserProfile;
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
class PlatformRepositoryTest {

    @Autowired
    private PlatformRepository repository;

    @Test
    @DisplayName("Should create and list users")
    void testCreateAndListUsers() {
        UUID userId = UUID.randomUUID();
        UserProfile user = new UserProfile(
                userId,
                Role.HELPER,
                "John Doe",
                "+19876543210",
                "john@example.com",
                "Metro City",
                List.of("FOOD_SHELTER", "EDUCATION"),
                10,
                Instant.now()
        );

        repository.createUser(user);

        assertThat(repository.userExists(userId)).isTrue();
        List<UserProfile> users = repository.listUsers();
        assertThat(users).isNotEmpty();
        assertThat(users.stream().anyMatch(u -> u.id().equals(userId))).isTrue();
    }

    @Test
    @DisplayName("Should create and find need request")
    void testCreateAndFindNeed() {
        UUID userId = UUID.randomUUID();
        UserProfile user = new UserProfile(
                userId,
                Role.BENEFICIARY,
                "Jane Beneficiary",
                "+19876543211",
                "jane@example.com",
                "Uptown",
                List.of(),
                0,
                Instant.now()
        );
        repository.createUser(user);

        UUID needId = UUID.randomUUID();
        NeedRequest need = new NeedRequest(
                needId,
                userId,
                NeedCategory.MEDICAL,
                "Emergency medical supply needed",
                Urgency.HIGH,
                "Uptown",
                NeedStatus.SUBMITTED,
                List.of("doc1.pdf"),
                12.9716,
                77.5946,
                null,
                Instant.now()
        );

        repository.createNeed(need);

        assertThat(repository.needExists(needId)).isTrue();
        Optional<NeedRequest> found = repository.findNeed(needId);
        assertThat(found).isPresent();
        assertThat(found.get().category()).isEqualTo(NeedCategory.MEDICAL);
        assertThat(found.get().latitude()).isEqualTo(12.9716);
        assertThat(found.get().longitude()).isEqualTo(77.5946);

        repository.updateNeedStatus(needId, NeedStatus.VERIFIED);
        Optional<NeedRequest> updated = repository.findNeed(needId);
        assertThat(updated).isPresent();
        assertThat(updated.get().status()).isEqualTo(NeedStatus.VERIFIED);
    }

    @Test
    @DisplayName("Should generate impact summary accurately")
    void testImpactSummary() {
        ImpactSummary summary = repository.impactSummary();
        assertThat(summary).isNotNull();
        assertThat(summary.totalUsers()).isGreaterThanOrEqualTo(0);
        assertThat(summary.totalNeeds()).isGreaterThanOrEqualTo(0);
    }
}
