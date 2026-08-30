package org.helpinghands.impact;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
class OutcomeRepository {
    private final JdbcTemplate jdbc;

    OutcomeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, UUID aggregateId, String outcomeType, String status, UUID beneficiaryId,
                String locality, String category, double value, String evidenceUri) {
        jdbc.update(
                "INSERT INTO impact_outcomes (id, aggregate_id, outcome_type, status, beneficiary_id, locality, category, value, evidence_uri) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, aggregateId, outcomeType, status, beneficiaryId, locality, category, value, evidenceUri
        );
    }

    List<OutcomeRecord> findByLocalityAndCategory(String locality, String category) {
        String sql = "SELECT id, aggregate_id, outcome_type, status, beneficiary_id, locality, category, value, evidence_uri, recorded_at " +
                "FROM impact_outcomes WHERE 1=1";
        int paramCount = 0;

        if (locality != null) {
            sql += " AND locality = ?";
            paramCount++;
        }
        if (category != null) {
            sql += " AND category = ?";
            paramCount++;
        }

        sql += " ORDER BY recorded_at DESC LIMIT 100";

        Object[] finalParams = new Object[paramCount];
        int idx = 0;
        if (locality != null) finalParams[idx++] = locality;
        if (category != null) finalParams[idx] = category;

        return jdbc.query(sql, getRowMapper(), finalParams);
    }

    Long countByStatus(String status) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM impact_outcomes WHERE status = ?",
                Long.class,
                status
        );
        return count != null ? count : 0L;
    }

    private RowMapper<OutcomeRecord> getRowMapper() {
        return (rs, rowNum) -> new OutcomeRecord(
                uuidOrNull(rs.getObject("id")),
                uuidOrNull(rs.getObject("aggregate_id")),
                rs.getString("outcome_type"),
                statusOrNull(rs.getString("status")),
                uuidOrNull(rs.getObject("beneficiary_id")),
                rs.getString("locality"),
                rs.getString("category"),
                rs.getDouble("value"),
                rs.getString("evidence_uri"),
                instantOrNull(rs.getTimestamp("recorded_at"))
        );
    }

    private UUID uuidOrNull(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(value.toString());
    }

    private OutcomeStatus statusOrNull(String status) {
        if (status == null) return OutcomeStatus.IN_PROGRESS;
        try {
            return OutcomeStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            return OutcomeStatus.IN_PROGRESS;
        }
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}

@Repository
class ContributionRepository {
    private final JdbcTemplate jdbc;

    ContributionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, UUID contributorId, UUID aggregateId, String contributionType,
                String locality, String category, double value) {
        jdbc.update(
                "INSERT INTO impact_contributions (id, contributor_id, aggregate_id, contribution_type, locality, category, value) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                id, contributorId, aggregateId, contributionType, locality, category, value
        );
    }

    List<ContributionRecord> findByContributorId(UUID contributorId) {
        return jdbc.query(
                "SELECT id, contributor_id, aggregate_id, contribution_type, locality, category, value, recorded_at " +
                        "FROM impact_contributions WHERE contributor_id = ? ORDER BY recorded_at DESC LIMIT 100",
                getRowMapper(),
                contributorId
        );
    }

    List<ContributionRecord> findAll() {
        return jdbc.query(
                "SELECT id, contributor_id, aggregate_id, contribution_type, locality, category, value, recorded_at " +
                        "FROM impact_contributions ORDER BY recorded_at DESC LIMIT 100",
                getRowMapper()
        );
    }

    Long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_contributions", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<ContributionRecord> getRowMapper() {
        return (rs, rowNum) -> new ContributionRecord(
                uuidOrNull(rs.getObject("id")),
                uuidOrNull(rs.getObject("contributor_id")),
                uuidOrNull(rs.getObject("aggregate_id")),
                rs.getString("contribution_type"),
                rs.getString("locality"),
                rs.getString("category"),
                rs.getDouble("value"),
                instantOrNull(rs.getTimestamp("recorded_at"))
        );
    }

    private UUID uuidOrNull(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(value.toString());
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}

@Repository
class AuditRepository {
    private final JdbcTemplate jdbc;

    AuditRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, UUID actorId, UUID aggregateId, String action, String details, boolean anomaly) {
        jdbc.update(
                "INSERT INTO impact_audit_entries (id, actor_id, aggregate_id, action, details, anomaly) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, actorId, aggregateId, action, details, anomaly
        );
    }

    List<AuditEntry> findByAnomaly(Boolean anomaly) {
        String sql = "SELECT id, actor_id, aggregate_id, action, details, anomaly, created_at FROM impact_audit_entries";
        if (anomaly != null) {
            sql += " WHERE anomaly = ?";
            return jdbc.query(sql + " ORDER BY created_at DESC LIMIT 100", getRowMapper(), anomaly);
        }
        return jdbc.query(sql + " ORDER BY created_at DESC LIMIT 100", getRowMapper());
    }

    Long countAnomalies() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_audit_entries WHERE anomaly = TRUE", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<AuditEntry> getRowMapper() {
        return (rs, rowNum) -> new AuditEntry(
                uuidOrNull(rs.getObject("id")),
                uuidOrNull(rs.getObject("actor_id")),
                uuidOrNull(rs.getObject("aggregate_id")),
                rs.getString("action"),
                rs.getString("details"),
                rs.getBoolean("anomaly"),
                instantOrNull(rs.getTimestamp("created_at"))
        );
    }

    private UUID uuidOrNull(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(value.toString());
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
