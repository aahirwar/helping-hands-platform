package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.ImpactEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class ImpactEventRepository {
    private final JdbcTemplate jdbc;

    public ImpactEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String sourceService, String eventType, UUID aggregateId, UUID actorId,
                       String locality, String category, Double numericValue, String payload, Instant occurredAt) {
        jdbc.update(
                "INSERT INTO impact_events (id, source_service, event_type, aggregate_id, actor_id, locality, category, numeric_value, payload, occurred_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                sourceService,
                eventType,
                aggregateId,
                actorId,
                locality,
                category,
                numericValue != null ? numericValue : 1.0,
                payload != null ? payload : "{}",
                occurredAt != null ? Timestamp.from(occurredAt) : Timestamp.from(Instant.now())
        );
    }

    public List<ImpactEvent> findBySourceServiceAndEventType(String sourceService, String eventType) {
        String sql = "SELECT id, source_service, event_type, aggregate_id, actor_id, locality, category, numeric_value, payload, occurred_at, collected_at " +
                "FROM impact_events WHERE 1=1";
        int paramCount = 0;

        if (sourceService != null) {
            sql += " AND source_service = ?";
            paramCount++;
        }
        if (eventType != null) {
            sql += " AND event_type = ?";
            paramCount++;
        }

        sql += " ORDER BY occurred_at DESC LIMIT 100";

        Object[] finalParams = new Object[paramCount];
        int idx = 0;
        if (sourceService != null) finalParams[idx++] = sourceService;
        if (eventType != null) finalParams[idx] = eventType;

        return jdbc.query(sql, getEventRowMapper(), finalParams);
    }

    public long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_events", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<ImpactEvent> getEventRowMapper() {
        return (rs, rowNum) -> new ImpactEvent(
                uuidOrNull(rs.getObject("id")),
                rs.getString("source_service"),
                rs.getString("event_type"),
                uuidOrNull(rs.getObject("aggregate_id")),
                uuidOrNull(rs.getObject("actor_id")),
                rs.getString("locality"),
                rs.getString("category"),
                rs.getDouble("numeric_value"),
                rs.getString("payload"),
                instantOrNull(rs.getTimestamp("occurred_at")),
                instantOrNull(rs.getTimestamp("collected_at"))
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
