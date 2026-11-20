package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.MetricCatalogEntry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Repository
public class MetricCatalogRepository {
    private final JdbcTemplate jdbc;

    public MetricCatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public MetricCatalogEntry findByMetricKey(String metricKey) {
        return jdbc.queryForObject(
                "SELECT metric_key, display_name, description, unit, source_event_types, active, updated_at " +
                        "FROM impact_metric_catalog WHERE metric_key = ?",
                getRowMapper(),
                metricKey
        );
    }

    public List<MetricCatalogEntry> findAll() {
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
