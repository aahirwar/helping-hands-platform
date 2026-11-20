package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.MetricSnapshot;
import org.helpinghands.impact.model.Period;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class MetricSnapshotRepository {
    private final JdbcTemplate jdbc;

    public MetricSnapshotRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String metricKey, String period, String locality, String category, double value) {
        jdbc.update(
                "INSERT INTO impact_metric_snapshots (id, metric_key, period, locality, category, value) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, metricKey, period, locality, category, value
        );
    }

    public List<MetricSnapshot> findByPeriodAndLocalityAndCategory(String period, String locality, String category) {
        return findByPeriodAndLocalityAndCategory(period, locality, category, 100);
    }

    public List<MetricSnapshot> findByPeriodAndLocalityAndCategory(String period, String locality, String category, Integer limit) {
        String sql = "SELECT id, metric_key, period, locality, category, value, computed_at " +
                "FROM impact_metric_snapshots WHERE 1=1";
        int paramCount = 0;

        if (period != null) {
            sql += " AND period = ?";
            paramCount++;
        }
        if (locality != null) {
            sql += " AND locality = ?";
            paramCount++;
        }
        if (category != null) {
            sql += " AND category = ?";
            paramCount++;
        }

        int queryLimit = (limit != null && limit > 0) ? Math.min(limit, 200) : 100;
        sql += " ORDER BY computed_at DESC LIMIT " + queryLimit;

        Object[] finalParams = new Object[paramCount];
        int idx = 0;
        if (period != null) finalParams[idx++] = period;
        if (locality != null) finalParams[idx++] = locality;
        if (category != null) finalParams[idx] = category;

        return jdbc.query(sql, getRowMapper(), finalParams);
    }

    private RowMapper<MetricSnapshot> getRowMapper() {
        return (rs, rowNum) -> new MetricSnapshot(
                uuidOrNull(rs.getObject("id")),
                rs.getString("metric_key"),
                periodOrNull(rs.getString("period")),
                rs.getString("locality"),
                rs.getString("category"),
                rs.getDouble("value"),
                instantOrNull(rs.getTimestamp("computed_at"))
        );
    }

    private UUID uuidOrNull(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(value.toString());
    }

    private Period periodOrNull(String period) {
        if (period == null) return Period.DAILY;
        try {
            return Period.valueOf(period);
        } catch (IllegalArgumentException e) {
            return Period.DAILY;
        }
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
