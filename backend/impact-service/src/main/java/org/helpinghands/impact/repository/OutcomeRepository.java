package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.OutcomeRecord;
import org.helpinghands.impact.model.OutcomeStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class OutcomeRepository {
    private final JdbcTemplate jdbc;

    public OutcomeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, UUID aggregateId, String outcomeType, String status, UUID beneficiaryId,
                       String locality, String category, double value, String evidenceUri) {
        jdbc.update(
                "INSERT INTO impact_outcomes (id, aggregate_id, outcome_type, status, beneficiary_id, locality, category, value, evidence_uri) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, aggregateId, outcomeType, status, beneficiaryId, locality, category, value, evidenceUri
        );
    }

    public List<OutcomeRecord> findByLocalityAndCategory(String locality, String category) {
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

    public Long countByStatus(String status) {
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
