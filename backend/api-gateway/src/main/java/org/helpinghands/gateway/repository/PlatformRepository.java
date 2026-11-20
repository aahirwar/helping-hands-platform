package org.helpinghands.gateway.repository;

import org.helpinghands.gateway.model.Commitment;
import org.helpinghands.gateway.model.CommitmentStatus;
import org.helpinghands.gateway.model.FulfillmentRecord;
import org.helpinghands.gateway.model.FulfillmentStatus;
import org.helpinghands.gateway.model.ImpactSummary;
import org.helpinghands.gateway.model.NeedCategory;
import org.helpinghands.gateway.model.NeedRequest;
import org.helpinghands.gateway.model.NeedStatus;
import org.helpinghands.gateway.model.Role;
import org.helpinghands.gateway.model.Urgency;
import org.helpinghands.gateway.model.UserProfile;
import org.helpinghands.gateway.model.VerificationCase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PlatformRepository {
    private final JdbcTemplate jdbc;

    public PlatformRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void createUser(UserProfile user) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO users (id, role, display_name, phone, email, locality, help_areas, trust_score, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """);
            statement.setObject(1, user.id());
            statement.setString(2, user.role().name());
            statement.setString(3, user.displayName());
            statement.setString(4, user.phone());
            statement.setString(5, user.email());
            statement.setString(6, user.locality());
            statement.setArray(7, connection.createArrayOf("text", user.helpAreas().toArray(String[]::new)));
            statement.setInt(8, user.trustScore());
            statement.setTimestamp(9, Timestamp.from(user.createdAt()));
            return statement;
        });
    }

    public List<UserProfile> listUsers() {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score, created_at
                FROM users
                ORDER BY created_at DESC
                """, userMapper());
    }

    public boolean userExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT COUNT(*) > 0 FROM users WHERE id = ?", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public void createNeed(NeedRequest need) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO need_requests (id, beneficiary_id, category, description, urgency, locality, status, documents, latitude, longitude, available_from, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """);
            statement.setObject(1, need.id());
            statement.setObject(2, need.beneficiaryId());
            statement.setString(3, need.category().name());
            statement.setString(4, need.description());
            statement.setString(5, need.urgency().name());
            statement.setString(6, need.locality());
            statement.setString(7, need.status().name());
            statement.setArray(8, connection.createArrayOf("text", need.documents().toArray(String[]::new)));
            statement.setObject(9, need.latitude());
            statement.setObject(10, need.longitude());
            statement.setTimestamp(11, need.availableFrom() == null ? null : Timestamp.from(need.availableFrom()));
            statement.setTimestamp(12, Timestamp.from(need.createdAt()));
            return statement;
        });
    }

    public List<NeedRequest> listNeeds() {
        return jdbc.query("""
                SELECT id, beneficiary_id, category, description, urgency, locality, status, documents,
                       latitude, longitude, available_from, created_at
                FROM need_requests
                ORDER BY created_at DESC
                """, needMapper());
    }

    public Optional<NeedRequest> findNeed(UUID id) {
        return jdbc.query("""
                SELECT id, beneficiary_id, category, description, urgency, locality, status, documents,
                       latitude, longitude, available_from, created_at
                FROM need_requests
                WHERE id = ?
                """, needMapper(), id).stream().findFirst();
    }

    public boolean needExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT COUNT(*) > 0 FROM need_requests WHERE id = ?", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public void updateNeedStatus(UUID id, NeedStatus status) {
        jdbc.update("UPDATE need_requests SET status = ? WHERE id = ?", status.name(), id);
    }

    public void createVerificationCase(VerificationCase verificationCase) {
        jdbc.update("""
                INSERT INTO verification_cases (id, subject_type, subject_id, status, reviewer_id, notes, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                verificationCase.id(),
                verificationCase.subjectType(),
                verificationCase.subjectId(),
                verificationCase.status().name(),
                verificationCase.reviewerId(),
                verificationCase.notes(),
                Timestamp.from(verificationCase.createdAt()));
    }

    public void createCommitment(Commitment commitment) {
        jdbc.update("""
                INSERT INTO commitments (id, need_id, helper_id, commitment_type, status, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                commitment.id(),
                commitment.needId(),
                commitment.helperId(),
                commitment.commitmentType(),
                commitment.status().name(),
                Timestamp.from(commitment.createdAt()));
    }

    public List<UserProfile> listHelpers() {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score, created_at
                FROM users
                WHERE role IN ('HELPER', 'ORGANIZATION')
                """, userMapper());
    }

    public Optional<Commitment> findCommitment(UUID id) {
        return jdbc.query("""
                SELECT id, need_id, helper_id, commitment_type, status, created_at
                FROM commitments
                WHERE id = ?
                """, commitmentMapper(), id).stream().findFirst();
    }

    public void createFulfillment(FulfillmentRecord fulfillment) {
        jdbc.update("""
                INSERT INTO fulfillment_records (id, commitment_id, proof_uri, beneficiary_confirmed, status, closed_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                fulfillment.id(),
                fulfillment.commitmentId(),
                fulfillment.proofUri(),
                fulfillment.beneficiaryConfirmed(),
                fulfillment.status().name(),
                timestampOrNull(fulfillment.closedAt()));
    }

    public Optional<FulfillmentRecord> findFulfillment(UUID id) {
        return jdbc.query("""
                SELECT id, commitment_id, proof_uri, beneficiary_confirmed, status, closed_at
                FROM fulfillment_records
                WHERE id = ?
                """, fulfillmentMapper(), id).stream().findFirst();
    }

    public void updateFulfillment(FulfillmentRecord fulfillment) {
        jdbc.update("""
                UPDATE fulfillment_records
                SET proof_uri = ?, beneficiary_confirmed = ?, status = ?, closed_at = ?
                WHERE id = ?
                """,
                fulfillment.proofUri(),
                fulfillment.beneficiaryConfirmed(),
                fulfillment.status().name(),
                timestampOrNull(fulfillment.closedAt()),
                fulfillment.id());
    }

    public ImpactSummary impactSummary() {
        Long totalUsers = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        Long totalNeeds = jdbc.queryForObject("SELECT COUNT(*) FROM need_requests", Long.class);
        Long verifiedNeeds = jdbc.queryForObject("""
                SELECT COUNT(*) FROM need_requests
                WHERE status IN ('VERIFIED', 'MATCHED', 'CLOSED')
                """, Long.class);
        Long commitments = jdbc.queryForObject("SELECT COUNT(*) FROM commitments", Long.class);
        Long closedCases = jdbc.queryForObject("SELECT COUNT(*) FROM need_requests WHERE status = 'CLOSED'", Long.class);
        return new ImpactSummary(
                zeroIfNull(totalUsers),
                zeroIfNull(totalNeeds),
                zeroIfNull(verifiedNeeds),
                zeroIfNull(commitments),
                zeroIfNull(closedCases)
        );
    }

    private RowMapper<UserProfile> userMapper() {
        return (resultSet, rowNum) -> new UserProfile(
                resultSet.getObject("id", UUID.class),
                Role.valueOf(resultSet.getString("role")),
                resultSet.getString("display_name"),
                resultSet.getString("phone"),
                resultSet.getString("email"),
                resultSet.getString("locality"),
                stringList(resultSet.getArray("help_areas")),
                resultSet.getInt("trust_score"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<NeedRequest> needMapper() {
        return (resultSet, rowNum) -> new NeedRequest(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("beneficiary_id", UUID.class),
                NeedCategory.valueOf(resultSet.getString("category")),
                resultSet.getString("description"),
                Urgency.valueOf(resultSet.getString("urgency")),
                resultSet.getString("locality"),
                NeedStatus.valueOf(resultSet.getString("status")),
                stringList(resultSet.getArray("documents")),
                nullableDouble(resultSet.getObject("latitude")),
                nullableDouble(resultSet.getObject("longitude")),
                resultSet.getTimestamp("available_from") == null ? null : resultSet.getTimestamp("available_from").toInstant(),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<Commitment> commitmentMapper() {
        return (resultSet, rowNum) -> new Commitment(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("need_id", UUID.class),
                resultSet.getObject("helper_id", UUID.class),
                resultSet.getString("commitment_type"),
                CommitmentStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<FulfillmentRecord> fulfillmentMapper() {
        return (resultSet, rowNum) -> new FulfillmentRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("commitment_id", UUID.class),
                resultSet.getString("proof_uri"),
                resultSet.getBoolean("beneficiary_confirmed"),
                FulfillmentStatus.valueOf(resultSet.getString("status")),
                instantOrNull(resultSet.getTimestamp("closed_at"))
        );
    }

    private List<String> stringList(Array array) throws java.sql.SQLException {
        if (array == null) {
            return List.of();
        }
        Object values = array.getArray();
        if (values instanceof String[] strings) {
            return List.of(strings);
        }
        if (values instanceof Object[] objects) {
            return Arrays.stream(objects).map(String::valueOf).toList();
        }
        return List.of();
    }

    private Double nullableDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : null;
    }

    private Timestamp timestampOrNull(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private long zeroIfNull(Long value) {
        return value == null ? 0 : value;
    }
}
