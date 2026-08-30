package org.helpinghands.impact;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Repository
class MetricCatalogRepository {
    private final JdbcTemplate jdbc;

    MetricCatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    MetricCatalogEntry findByMetricKey(String metricKey) {
        return jdbc.queryForObject(
                "SELECT metric_key, display_name, description, unit, source_event_types, active, updated_at " +
                        "FROM impact_metric_catalog WHERE metric_key = ?",
                getRowMapper(),
                metricKey
        );
    }

    List<MetricCatalogEntry> findAll() {
        return jdbc.query(
                "SELECT metric_key, display_name, description, unit, source_event_types, active, updated_at " +
                        "FROM impact_metric_catalog WHERE active = TRUE ORDER BY metric_key",
                getRowMapper()
        );
    }

    private RowMapper<MetricCatalogEntry> getRowMapper() {
        return (rs, rowNum) -> new MetricCatalogEntry(
                rs.getString("metric_key"),
                rs.getString("display_name"),
                rs.getString("description"),
                rs.getString("unit"),
                stringList(rs.getArray("source_event_types")),
                rs.getBoolean("active"),
                instantOrNull(rs.getTimestamp("updated_at"))
        );
    }

    private List<String> stringList(Array array) {
        if (array == null) {
            return List.of();
        }
        try {
            Object values = array.getArray();
            if (values instanceof String[] strings) {
                return List.of(strings);
            }
            if (values instanceof Object[] objects) {
                return Arrays.stream(objects).map(String::valueOf).toList();
            }
        } catch (SQLException ignored) {
        }
        return List.of();
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}

@Repository
class MetricSnapshotRepository {
    private final JdbcTemplate jdbc;

    MetricSnapshotRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(UUID id, String metricKey, String period, String locality, String category, double value) {
        jdbc.update(
                "INSERT INTO impact_metric_snapshots (id, metric_key, period, locality, category, value) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, metricKey, period, locality, category, value
        );
    }

    List<MetricSnapshot> findByPeriodAndLocalityAndCategory(String period, String locality, String category) {
        return findByPeriodAndLocalityAndCategory(period, locality, category, 100);
    }

    List<MetricSnapshot> findByPeriodAndLocalityAndCategory(String period, String locality, String category, Integer limit) {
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
