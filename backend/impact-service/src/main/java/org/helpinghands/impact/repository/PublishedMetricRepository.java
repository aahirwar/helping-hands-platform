package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.PublishedMetric;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class PublishedMetricRepository {
    private final JdbcTemplate jdbc;

    public PublishedMetricRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String eventType, String metricKey, String payload) {
        jdbc.update(
                "INSERT INTO impact_published_metrics (id, event_type, metric_key, payload, published) " +
                        "VALUES (?, ?, ?, ?, TRUE)",
                id, eventType, metricKey, payload
        );
    }

    public List<PublishedMetric> findPublished() {
        return jdbc.query(
                "SELECT id, event_type, metric_key, payload, published, created_at " +
                        "FROM impact_published_metrics WHERE published = TRUE ORDER BY created_at DESC LIMIT 50",
                getRowMapper()
        );
    }

    public Long count() {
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
