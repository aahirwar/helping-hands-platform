package org.helpinghands.notification.repository;

import org.helpinghands.notification.model.Channel;
import org.helpinghands.notification.model.DeadLetter;
import org.helpinghands.notification.model.DeliveryLog;
import org.helpinghands.notification.model.DeviceTokenRegistrationRequest;
import org.helpinghands.notification.model.JobStatus;
import org.helpinghands.notification.model.NotificationJob;
import org.helpinghands.notification.model.NotificationSummary;
import org.helpinghands.notification.model.NotificationTemplate;
import org.helpinghands.notification.model.QueueStatus;
import org.helpinghands.notification.model.QueuedEvent;
import org.helpinghands.notification.model.Recipient;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void createQueuedEvent(QueuedEvent event) {
        jdbc.update("""
                INSERT INTO notification_event_queue (id, aggregate_id, event_type, payload, status, attempts, next_attempt_at, failure_reason, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                event.id(), event.aggregateId(), event.eventType(), event.payload(), event.status().name(), event.attempts(),
                Timestamp.from(event.nextAttemptAt()), event.failureReason(), Timestamp.from(event.createdAt()), Timestamp.from(event.updatedAt()));
    }

    public void updateEventStatus(UUID id, QueueStatus status, int attempts, String failureReason, Instant nextAttemptAt) {
        jdbc.update("""
                UPDATE notification_event_queue
                SET status = ?, attempts = ?, failure_reason = ?, next_attempt_at = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), attempts, failureReason, Timestamp.from(nextAttemptAt), Timestamp.from(Instant.now()), id);
    }

    public Optional<Recipient> findRecipient(UUID userId) {
        return jdbc.query("""
                SELECT u.id, u.display_name, u.phone, u.email, d.token AS device_token,
                       p.preferred_language, p.notification_channels, p.consent_contact
                FROM users u
                LEFT JOIN user_preferences p ON p.user_id = u.id
                LEFT JOIN LATERAL (\n                    SELECT token
                    FROM notification_device_tokens
                    WHERE user_id = u.id AND active = TRUE
                    ORDER BY updated_at DESC
                    LIMIT 1
                ) d ON TRUE
                WHERE u.id = ?
                """, recipientMapper(), userId).stream().findFirst();
    }

    public void registerDeviceToken(DeviceTokenRegistrationRequest request) {
        jdbc.update("""
                INSERT INTO notification_device_tokens (user_id, token, platform, active, created_at, updated_at)
                VALUES (?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                ON CONFLICT (user_id, token)
                DO UPDATE SET platform = EXCLUDED.platform, active = TRUE, updated_at = CURRENT_TIMESTAMP
                """, request.userId(), request.token().trim(), request.platform().trim().toUpperCase());
    }

    public Optional<NotificationTemplate> findTemplate(String templateKey, Channel channel, String language) {
        return jdbc.query("""
                SELECT id, template_key, channel, language, subject, body, active, created_at, updated_at
                FROM notification_templates
                WHERE template_key = ? AND channel = ? AND language = ? AND active = TRUE
                """, templateMapper(), templateKey, channel.name(), language).stream().findFirst();
    }

    public void upsertTemplate(NotificationTemplate template) {
        jdbc.update("""
                INSERT INTO notification_templates (id, template_key, channel, language, subject, body, active, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (template_key, channel, language)
                DO UPDATE SET subject = EXCLUDED.subject, body = EXCLUDED.body, active = EXCLUDED.active, updated_at = EXCLUDED.updated_at
                """,
                template.id(), template.templateKey(), template.channel().name(), template.language(), template.subject(), template.body(), template.active(),
                Timestamp.from(template.createdAt()), Timestamp.from(template.updatedAt()));
    }

    public List<NotificationTemplate> listTemplates(String templateKey) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT id, template_key, channel, language, subject, body, active, created_at, updated_at
                FROM notification_templates
                WHERE TRUE
                """);
        if (templateKey != null && !templateKey.isBlank()) {
            sql.append(" AND template_key = ?");
            params.add(templateKey);
        }
        sql.append(" ORDER BY template_key ASC, channel ASC, language ASC");
        return jdbc.query(sql.toString(), templateMapper(), params.toArray());
    }

    public void createJob(NotificationJob job) {
        jdbc.update("""
                INSERT INTO notification_jobs (
                    id, source_event_id, event_type, aggregate_id, recipient_user_id, recipient_phone, recipient_email,
                    recipient_device_token, recipient_display_name, channel, template_key, language, subject, message,
                    status, scheduled_at, attempts, max_attempts, provider_message_id, failure_reason, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                job.id(), job.sourceEventId(), job.eventType(), job.aggregateId(), job.recipientUserId(), job.recipientPhone(), job.recipientEmail(),
                job.recipientDeviceToken(), job.recipientDisplayName(), job.channel().name(), job.templateKey(), job.language(), job.subject(), job.message(),
                job.status().name(), Timestamp.from(job.scheduledAt()), job.attempts(), job.maxAttempts(), job.providerMessageId(), job.failureReason(),
                Timestamp.from(job.createdAt()), Timestamp.from(job.updatedAt()));
    }

    public Optional<NotificationJob> findJob(UUID jobId) {
        return jdbc.query(jobSelect() + " WHERE id = ?", jobMapper(), jobId).stream().findFirst();
    }

    public List<NotificationJob> findDueJobs(int limit, Instant now) {
        return jdbc.query(jobSelect() + """
                WHERE status = 'SCHEDULED' AND scheduled_at <= ?
                ORDER BY scheduled_at ASC, created_at ASC
                LIMIT ?
                """, jobMapper(), Timestamp.from(now), limit);
    }

    public List<NotificationJob> listJobs(JobStatus status, UUID recipientUserId) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder(jobSelect()).append(" WHERE TRUE");
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        if (recipientUserId != null) {
            sql.append(" AND recipient_user_id = ?");
            params.add(recipientUserId);
        }
        sql.append(" ORDER BY created_at DESC LIMIT 200");
        return jdbc.query(sql.toString(), jobMapper(), params.toArray());
    }

    public void incrementAttempt(UUID jobId, JobStatus status, String providerMessageId, String failureReason, Instant updatedAt) {
        jdbc.update("""
                UPDATE notification_jobs
                SET attempts = attempts + 1, status = ?, provider_message_id = ?, failure_reason = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), providerMessageId, failureReason, Timestamp.from(updatedAt), jobId);
    }

    public void scheduleRetry(UUID jobId, Instant scheduledAt, String failureReason) {
        jdbc.update("""
                UPDATE notification_jobs
                SET status = 'SCHEDULED', scheduled_at = ?, failure_reason = ?, updated_at = ?
                WHERE id = ?
                """, Timestamp.from(scheduledAt), failureReason, Timestamp.from(Instant.now()), jobId);
    }

    public void updateJobDelivery(UUID jobId, JobStatus status, String providerMessageId, String detail, Instant updatedAt) {
        jdbc.update("""
                UPDATE notification_jobs
                SET status = ?, provider_message_id = COALESCE(?, provider_message_id), failure_reason = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), providerMessageId, detail, Timestamp.from(updatedAt), jobId);
    }

    public void createDeliveryLog(DeliveryLog log) {
        jdbc.update("""
                INSERT INTO notification_delivery_logs (id, job_id, channel, provider, status, provider_message_id, detail, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                log.id(), log.jobId(), log.channel().name(), log.provider(), log.status().name(), log.providerMessageId(), log.detail(), Timestamp.from(log.createdAt()));
    }

    public void createDeadLetter(DeadLetter deadLetter) {
        jdbc.update("""
                INSERT INTO notification_dlq (id, source_id, source_type, event_type, payload, reason, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                deadLetter.id(), deadLetter.sourceId(), deadLetter.sourceType(), deadLetter.eventType(), deadLetter.payload(), deadLetter.reason(),
                Timestamp.from(deadLetter.createdAt()));
    }

    public List<QueuedEvent> listEvents() {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, status, attempts, next_attempt_at, failure_reason, created_at, updated_at
                FROM notification_event_queue
                ORDER BY created_at DESC
                LIMIT 100
                """, eventMapper());
    }

    public List<DeadLetter> listDeadLetters() {
        return jdbc.query("""
                SELECT id, source_id, source_type, event_type, payload, reason, created_at
                FROM notification_dlq
                ORDER BY created_at DESC
                LIMIT 100
                """, deadLetterMapper());
    }

    public long countRecentJobs(UUID recipientUserId, Channel channel, Instant since) {
        Long count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM notification_jobs
                WHERE recipient_user_id = ? AND channel = ? AND created_at >= ?
                """, Long.class, recipientUserId, channel.name(), Timestamp.from(since));
        return count == null ? 0 : count;
    }

    public NotificationSummary summary() {
        return new NotificationSummary(
                count("notification_event_queue", "status IN ('RECEIVED', 'FAILED')"),
                count("notification_jobs", "status = 'SCHEDULED'"),
                count("notification_jobs", "status = 'SENT'"),
                count("notification_jobs", "status = 'DELIVERED'"),
                count("notification_jobs", "status = 'FAILED'"),
                count("notification_dlq", "TRUE")
        );
    }

    private long count(String table, String predicate) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE " + predicate, Long.class);
        return count == null ? 0 : count;
    }

    private String jobSelect() {
        return """
                SELECT id, source_event_id, event_type, aggregate_id, recipient_user_id, recipient_phone, recipient_email,
                       recipient_device_token, recipient_display_name, channel, template_key, language, subject, message,
                       status, scheduled_at, attempts, max_attempts, provider_message_id, failure_reason, created_at, updated_at
                FROM notification_jobs
                """;
    }

    private RowMapper<Recipient> recipientMapper() {
        return (rs, rowNum) -> {
            boolean consent = rs.getObject("consent_contact") == null || rs.getBoolean("consent_contact");
            List<Channel> channels = consent ? channels(rs.getArray("notification_channels")) : List.of();
            if (channels.isEmpty() && consent) {
                channels = List.of(Channel.SMS, Channel.WHATSAPP, Channel.PUSH);
            }
            return new Recipient(
                    rs.getObject("id", UUID.class),
                    rs.getString("display_name"),
                    rs.getString("phone"),
                    rs.getString("email"),
                    rs.getString("device_token"),
                    rs.getString("preferred_language") == null ? "en" : rs.getString("preferred_language"),
                    channels
            );
        };
    }

    private RowMapper<NotificationTemplate> templateMapper() {
        return (rs, rowNum) -> new NotificationTemplate(
                rs.getObject("id", UUID.class),
                rs.getString("template_key"),
                Channel.valueOf(rs.getString("channel")),
                rs.getString("language"),
                rs.getString("subject"),
                rs.getString("body"),
                rs.getBoolean("active"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<NotificationJob> jobMapper() {
        return (rs, rowNum) -> new NotificationJob(
                rs.getObject("id", UUID.class),
                rs.getObject("source_event_id", UUID.class),
                rs.getString("event_type"),
                rs.getObject("aggregate_id", UUID.class),
                rs.getObject("recipient_user_id", UUID.class),
                rs.getString("recipient_phone"),
                rs.getString("recipient_email"),
                rs.getString("recipient_device_token"),
                rs.getString("recipient_display_name"),
                Channel.valueOf(rs.getString("channel")),
                rs.getString("template_key"),
                rs.getString("language"),
                rs.getString("subject"),
                rs.getString("message"),
                JobStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("scheduled_at").toInstant(),
                rs.getInt("attempts"),
                rs.getInt("max_attempts"),
                rs.getString("provider_message_id"),
                rs.getString("failure_reason"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<QueuedEvent> eventMapper() {
        return (rs, rowNum) -> new QueuedEvent(
                rs.getObject("id", UUID.class),
                rs.getObject("aggregate_id", UUID.class),
                rs.getString("event_type"),
                rs.getString("payload"),
                QueueStatus.valueOf(rs.getString("status")),
                rs.getInt("attempts"),
                rs.getTimestamp("next_attempt_at").toInstant(),
                rs.getString("failure_reason"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<DeadLetter> deadLetterMapper() {
        return (rs, rowNum) -> new DeadLetter(
                rs.getObject("id", UUID.class),
                rs.getObject("source_id", UUID.class),
                rs.getString("source_type"),
                rs.getString("event_type"),
                rs.getString("payload"),
                rs.getString("reason"),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private List<Channel> channels(Array array) throws java.sql.SQLException {
        if (array == null) {
            return List.of();
        }
        Object values = array.getArray();
        Object[] objects = values instanceof Object[] objectArray ? objectArray : new Object[0];
        return Arrays.stream(objects)
                .map(String::valueOf)
                .map(value -> value.trim().toUpperCase().replace("-", "_"))
                .map(this::supportedChannel)
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<Channel> supportedChannel(String value) {
        try {
            return Optional.of(Channel.valueOf(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
