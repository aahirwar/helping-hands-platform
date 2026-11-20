package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.AuditEntry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class AuditRepository {
    private final JdbcTemplate jdbc;

    public AuditRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, UUID actorId, UUID aggregateId, String action, String details, boolean anomaly) {
        jdbc.update(
                "INSERT INTO impact_audit_entries (id, actor_id, aggregate_id, action, details, anomaly) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, actorId, aggregateId, action, details, anomaly
        );
    }

    public List<AuditEntry> findByAnomaly(Boolean anomaly) {
        String sql = "SELECT id, actor_id, aggregate_id, action, details, anomaly, created_at FROM impact_audit_entries";
        if (anomaly != null) {
            sql += " WHERE anomaly = ?";
            return jdbc.query(sql + " ORDER BY created_at DESC LIMIT 100", getRowMapper(), anomaly);
        }
        return jdbc.query(sql + " ORDER BY created_at DESC LIMIT 100", getRowMapper());
    }

    public Long countAnomalies() {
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
