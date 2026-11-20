package org.helpinghands.needs.repository;

import org.helpinghands.needs.model.Commitment;
import org.helpinghands.needs.model.CommitmentStatus;
import org.helpinghands.needs.model.FulfillmentRecord;
import org.helpinghands.needs.model.FulfillmentStatus;
import org.helpinghands.needs.model.ImpactSummary;
import org.helpinghands.needs.model.NeedAuditLog;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedDomainEvent;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedSearch;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.Role;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.model.UserProfile;
import org.helpinghands.needs.model.VerificationCase;
import org.helpinghands.needs.model.VerificationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class NeedRepository {
    private static final Logger log = LoggerFactory.getLogger(NeedRepository.class);
    private final JdbcTemplate jdbc;

    public NeedRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void createNeed(NeedRequest need) {
        log.info("Inside NeedRepository createNeed request {}", need);
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO need_requests (
                        id, beneficiary_id, category, description, urgency, locality, status, documents,
                        priority_score, assigned_team, latitude, longitude, available_from, sla_due_at, created_at, updated_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """);
            statement.setObject(1, need.id());
            statement.setObject(2, need.beneficiaryId());
            statement.setString(3, need.category().name());
            statement.setString(4, need.description());
            statement.setString(5, need.urgency().name());
            statement.setString(6, need.locality());
            statement.setString(7, need.status().name());
            statement.setArray(8, connection.createArrayOf("text", need.documents().toArray(String[]::new)));
            statement.setInt(9, need.priorityScore());
            statement.setString(10, need.assignedTeam());
            statement.setObject(11, need.latitude());
            statement.setObject(12, need.longitude());
            statement.setTimestamp(13, timestampOrNull(need.availableFrom()));
            statement.setTimestamp(14, timestampOrNull(need.slaDueAt()));
            statement.setTimestamp(15, Timestamp.from(need.createdAt()));
            statement.setTimestamp(16, Timestamp.from(need.updatedAt()));
            return statement;
        });
    }

    public List<NeedRequest> listNeeds(NeedSearch search) {
        int limit = search.limit() == null ? 100 : search.limit();
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT id, beneficiary_id, category, description, urgency, locality, status, documents,
                       priority_score, assigned_team, latitude, longitude, available_from, sla_due_at, created_at, updated_at
                FROM need_requests
                WHERE TRUE
                """);
        if (search.status() != null) {
            sql.append(" AND status = ?");
            params.add(search.status().name());
        }
        if (search.category() != null) {
            sql.append(" AND category = ?");
            params.add(search.category().name());
        }
        if (search.urgency() != null) {
            sql.append(" AND urgency = ?");
            params.add(search.urgency().name());
        }
        if (search.locality() != null && !search.locality().isBlank()) {
            sql.append(" AND lower(locality) = lower(?)");
            params.add(search.locality());
        }
        sql.append(" ORDER BY priority_score DESC, created_at DESC LIMIT ?");
        params.add(limit);
        return jdbc.query(sql.toString(), needMapper(), params.toArray());
    }

    public Optional<NeedRequest> findNeed(UUID id) {
        return jdbc.query("""
                SELECT id, beneficiary_id, category, description, urgency, locality, status, documents,
                       priority_score, assigned_team, latitude, longitude, available_from, sla_due_at, created_at, updated_at
                FROM need_requests
                WHERE id = ?
                """, needMapper(), id).stream().findFirst();
    }

    public boolean needExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT COUNT(*) > 0 FROM need_requests WHERE id = ?", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public Optional<UserProfile> findUser(UUID id) {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score
                FROM users
                WHERE id = ?
                """, userMapper(), id).stream().findFirst();
    }

    public boolean userExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT COUNT(*) > 0 FROM users WHERE id = ?", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public List<UserProfile> listHelpers() {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score
                FROM users
                WHERE role IN ('HELPER', 'ORGANIZATION')
                ORDER BY trust_score DESC, display_name ASC
                """, userMapper());
    }

    public void updateNeedStatus(UUID id, NeedStatus status, Instant updatedAt) {
        jdbc.update("""
                UPDATE need_requests
                SET status = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), Timestamp.from(updatedAt), id);
    }

    public void assignNeed(UUID id, String assignedTeam, NeedStatus status, Instant updatedAt) {
        jdbc.update("""
                UPDATE need_requests
                SET assigned_team = ?, status = ?, updated_at = ?
                WHERE id = ?
                """, assignedTeam, status.name(), Timestamp.from(updatedAt), id);
    }

    public void appendDocument(UUID id, List<String> documents, Instant updatedAt) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    UPDATE need_requests
                    SET documents = ?, updated_at = ?
                    WHERE id = ?
                    """);
            statement.setArray(1, connection.createArrayOf("text", documents.toArray(String[]::new)));
            statement.setTimestamp(2, Timestamp.from(updatedAt));
            statement.setObject(3, id);
            return statement;
        });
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

    public void createAudit(NeedAuditLog audit) {
        jdbc.update("""
                INSERT INTO need_audit_logs (id, need_id, actor_id, action, details, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                audit.id(),
                audit.needId(),
                audit.actorId(),
                audit.action(),
                audit.details(),
                Timestamp.from(audit.createdAt()));
    }

    public List<NeedAuditLog> listAudit(UUID needId) {
        return jdbc.query("""
                SELECT id, need_id, actor_id, action, details, created_at
                FROM need_audit_logs
                WHERE need_id = ?
                ORDER BY created_at DESC
                """, auditMapper(), needId);
    }

    public void createEvent(NeedDomainEvent event) {
        jdbc.update("""
                INSERT INTO need_domain_events (id, aggregate_id, event_type, payload, published, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                event.id(),
                event.aggregateId(),
                event.eventType(),
                event.payload(),
                event.published(),
                Timestamp.from(event.createdAt()));
    }

    public List<NeedDomainEvent> listEvents(UUID aggregateId) {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, published, created_at
                FROM need_domain_events
                WHERE aggregate_id = ?
                ORDER BY created_at DESC
                """, eventMapper(), aggregateId);
    }

    public List<NeedDomainEvent> listEvents() {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, published, created_at
                FROM need_domain_events
                ORDER BY created_at DESC
                LIMIT 100
                """, eventMapper());
    }

    public ImpactSummary impactSummary() {
        Long totalUsers = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        Long totalNeeds = jdbc.queryForObject("SELECT COUNT(*) FROM need_requests", Long.class);
        Long verifiedNeeds = jdbc.queryForObject("""
                SELECT COUNT(*) FROM need_requests
                WHERE status IN ('VERIFIED', 'MATCHED', 'ESCALATED', 'CLOSED')
                """, Long.class);
        Long commitments = jdbc.queryForObject("SELECT COUNT(*) FROM commitments", Long.class);
        Long closedCases = jdbc.queryForObject("SELECT COUNT(*) FROM need_requests WHERE status = 'CLOSED'", Long.class);
        return new ImpactSummary(zero(totalUsers), zero(totalNeeds), zero(verifiedNeeds), zero(commitments), zero(closedCases));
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
                resultSet.getInt("priority_score"),
                resultSet.getString("assigned_team"),
                nullableDouble(resultSet.getObject("latitude")),
                nullableDouble(resultSet.getObject("longitude")),
                instantOrNull(resultSet.getTimestamp("available_from")),
                instantOrNull(resultSet.getTimestamp("sla_due_at")),
                resultSet.getTimestamp("created_at").toInstant(),
                resultSet.getTimestamp("updated_at").toInstant()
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
                resultSet.getInt("trust_score")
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

    private RowMapper<NeedAuditLog> auditMapper() {
        return (resultSet, rowNum) -> new NeedAuditLog(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("need_id", UUID.class),
                resultSet.getObject("actor_id", UUID.class),
                resultSet.getString("action"),
                resultSet.getString("details"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<NeedDomainEvent> eventMapper() {
        return (resultSet, rowNum) -> new NeedDomainEvent(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("aggregate_id", UUID.class),
                resultSet.getString("event_type"),
                resultSet.getString("payload"),
                resultSet.getBoolean("published"),
                resultSet.getTimestamp("created_at").toInstant()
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

    private Timestamp timestampOrNull(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private Double nullableDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : null;
    }

    private long zero(Long value) {
        return value == null ? 0 : value;
    }
}
