package org.helpinghands.impact;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
class ReportRepository {
    private final JdbcTemplate jdbc;

    ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, String title, String audience, String period, String locality, String content) {
        jdbc.update(
                "INSERT INTO impact_reports (id, title, audience, period, locality, content) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, title, audience, period, locality, content
        );
    }

    List<ImpactReport> findByAudience(String audience) {
        String sql = "SELECT id, title, audience, period, locality, content, generated_at " +
                "FROM impact_reports";
        if (audience != null) {
            sql += " WHERE audience = ?";
            return jdbc.query(sql + " ORDER BY generated_at DESC LIMIT 50", getRowMapper(), audience);
        }
        return jdbc.query(sql + " ORDER BY generated_at DESC LIMIT 50", getRowMapper());
    }

    Long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_reports", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<ImpactReport> getRowMapper() {
        return (rs, rowNum) -> new ImpactReport(
                uuidOrNull(rs.getObject("id")),
                rs.getString("title"),
                rs.getString("audience"),
                periodOrNull(rs.getString("period")),
                rs.getString("locality"),
                rs.getString("content"),
                instantOrNull(rs.getTimestamp("generated_at"))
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

@Repository
class GoalRepository {
    private final JdbcTemplate jdbc;

    GoalRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, String metricKey, double targetValue, String period, String locality, Instant dueAt) {
        jdbc.update(
                "INSERT INTO impact_goals (id, metric_key, target_value, period, locality, due_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, metricKey, targetValue, period, locality, dueAt != null ? Timestamp.from(dueAt) : null
        );
    }

    List<ImpactGoal> findActive() {
        return jdbc.query(
                "SELECT id, metric_key, target_value, period, locality, due_at, active, created_at " +
                        "FROM impact_goals WHERE active = TRUE ORDER BY created_at DESC",
                getRowMapper()
        );
    }

    Long countActive() {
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

@Repository
class PublishedMetricRepository {
    private final JdbcTemplate jdbc;

    PublishedMetricRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, String eventType, String metricKey, String payload) {
        jdbc.update(
                "INSERT INTO impact_published_metrics (id, event_type, metric_key, payload, published) " +
                        "VALUES (?, ?, ?, ?, TRUE)",
                id, eventType, metricKey, payload
        );
    }

    List<PublishedMetric> findPublished() {
        return jdbc.query(
                "SELECT id, event_type, metric_key, payload, published, created_at " +
                        "FROM impact_published_metrics WHERE published = TRUE ORDER BY created_at DESC LIMIT 50",
                getRowMapper()
        );
    }

    Long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_published_metrics WHERE published = TRUE", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<PublishedMetric> getRowMapper() {
        return (rs, rowNum) -> new PublishedMetric(
                uuidOrNull(rs.getObject("id")),
                rs.getString("event_type"),
                rs.getString("metric_key"),
                rs.getString("payload"),
                rs.getBoolean("published"),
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
