package org.helpinghands.impact.repository;

import org.helpinghands.impact.model.ContributionRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class ContributionRepository {
    private final JdbcTemplate jdbc;

    public ContributionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, UUID contributorId, UUID aggregateId, String contributionType,
                       String locality, String category, double value) {
        jdbc.update(
                "INSERT INTO impact_contributions (id, contributor_id, aggregate_id, contribution_type, locality, category, value) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                id, contributorId, aggregateId, contributionType, locality, category, value
        );
    }

    public List<ContributionRecord> findByContributorId(UUID contributorId) {
        return jdbc.query(
                "SELECT id, contributor_id, aggregate_id, contribution_type, locality, category, value, recorded_at " +
                        "FROM impact_contributions WHERE contributor_id = ? ORDER BY recorded_at DESC LIMIT 100",
                getRowMapper(),
                contributorId
        );
    }

    public List<ContributionRecord> findAll() {
        return jdbc.query(
                "SELECT id, contributor_id, aggregate_id, contribution_type, locality, category, value, recorded_at " +
                        "FROM impact_contributions ORDER BY recorded_at DESC LIMIT 100",
                getRowMapper()
        );
    }

    public Long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM impact_contributions", Long.class);
        return count != null ? count : 0L;
    }

    private RowMapper<ContributionRecord> getRowMapper() {
        return (rs, rowNum) -> new ContributionRecord(
                uuidOrNull(rs.getObject("id")),
                uuidOrNull(rs.getObject("contributor_id")),
                uuidOrNull(rs.getObject("aggregate_id")),
                rs.getString("contribution_type"),
                rs.getString("locality"),
                rs.getString("category"),
                rs.getDouble("value"),
                instantOrNull(rs.getTimestamp("recorded_at"))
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
