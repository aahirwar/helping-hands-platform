package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.ImpactGoal;
import org.helpinghands.impact.model.Period;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class GoalRepository {
    private final JdbcTemplate jdbc;

    public GoalRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String metricKey, double targetValue, String period, String locality, Instant dueAt) {
        jdbc.update(
                "INSERT INTO impact_goals (id, metric_key, target_value, period, locality, due_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, metricKey, targetValue, period, locality, dueAt != null ? Timestamp.from(dueAt) : null
        );
    }

    public List<ImpactGoal> findActive() {
        return jdbc.query(
                "SELECT id, metric_key, target_value, period, locality, due_at, active, created_at " +
                        "FROM impact_goals WHERE active = TRUE ORDER BY created_at DESC",
                getRowMapper()
        );
    }

    public Long countActive() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_goals WHERE active = TRUE", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<ImpactGoal> getRowMapper() {
        return (rs, rowNum) -> new ImpactGoal(
                uuidOrNull(rs.getObject("id")),
                rs.getString("metric_key"),
                rs.getDouble("target_value"),
                periodOrNull(rs.getString("period")),
                rs.getString("locality"),
                instantOrNull(rs.getTimestamp("due_at")),
                rs.getBoolean("active"),
                instantOrNull(rs.getTimestamp("created_at"))
        );
    }

    private UUID uuidOrNull(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(value.toString());
    }

    private Period periodOrNull(String period) {
        if (period == null) return Period.MONTHLY;
        try {
            return Period.valueOf(period);
        } catch (IllegalArgumentException e) {
            return Period.MONTHLY;
        }
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
