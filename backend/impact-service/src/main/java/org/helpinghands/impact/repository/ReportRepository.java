package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.ImpactReport;
import org.helpinghands.impact.model.Period;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class ReportRepository {
    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String title, String audience, String period, String locality, String content) {
        jdbc.update(
                "INSERT INTO impact_reports (id, title, audience, period, locality, content) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                id, title, audience, period, locality, content
        );
    }

    public List<ImpactReport> findByAudience(String audience) {
        String sql = "SELECT id, title, audience, period, locality, content, generated_at " +
                "FROM impact_reports";
        if (audience != null) {
            sql += " WHERE audience = ?";
            return jdbc.query(sql + " ORDER BY generated_at DESC LIMIT 50", getRowMapper(), audience);
        }
        return jdbc.query(sql + " ORDER BY generated_at DESC LIMIT 50", getRowMapper());
    }

    public Long count() {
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
