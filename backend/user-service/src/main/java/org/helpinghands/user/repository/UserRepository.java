package org.helpinghands.user.repository;

import org.helpinghands.user.model.ActivityLog;
import org.helpinghands.user.model.Address;
import org.helpinghands.user.model.AdminAction;
import org.helpinghands.user.model.AdminReviewAction;
import org.helpinghands.user.model.DomainEvent;
import org.helpinghands.user.model.KycDocument;
import org.helpinghands.user.model.KycDocumentType;
import org.helpinghands.user.model.KycStatus;
import org.helpinghands.user.model.OnboardingStatus;
import org.helpinghands.user.model.Preferences;
import org.helpinghands.user.model.Role;
import org.helpinghands.user.model.SessionChannel;
import org.helpinghands.user.model.TrustSignal;
import org.helpinghands.user.model.UpdateProfileRequest;
import org.helpinghands.user.model.UserProfile;
import org.helpinghands.user.model.UserSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void createUser(UserProfile user) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO users (id, role, display_name, phone, email, locality, help_areas, trust_score, onboarding_status, kyc_status, created_at, updated_at)\n                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """);
            statement.setObject(1, user.id());
            statement.setString(2, user.role().name());
            statement.setString(3, user.displayName());
            statement.setString(4, user.phone());
            statement.setString(5, user.email());
            statement.setString(6, user.locality());
            statement.setArray(7, connection.createArrayOf("text", user.helpAreas().toArray(String[]::new)));
            statement.setInt(8, user.trustScore());
            statement.setString(9, user.onboardingStatus().name());
            statement.setString(10, user.kycStatus().name());
            statement.setTimestamp(11, Timestamp.from(user.createdAt()));
            statement.setTimestamp(12, Timestamp.from(user.updatedAt()));
            return statement;
        });
    }

    public List<UserProfile> listUsers() {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score, onboarding_status, kyc_status, created_at, updated_at
                FROM users
                ORDER BY created_at DESC
                """, userMapper());
    }

    public Optional<UserProfile> findUser(UUID id) {
        return jdbc.query("""
                SELECT id, role, display_name, phone, email, locality, help_areas, trust_score, onboarding_status, kyc_status, created_at, updated_at
                FROM users
                WHERE id = ?
                """, userMapper(), id).stream().findFirst();
    }

    public boolean userExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT COUNT(*) > 0 FROM users WHERE id = ?", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public void updateProfile(UUID id, UpdateProfileRequest request, OnboardingStatus onboardingStatus, Instant updatedAt) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    UPDATE users
                    SET display_name = ?, email = ?, locality = ?, help_areas = ?, onboarding_status = ?, updated_at = ?
                    WHERE id = ?
                    """);
            statement.setString(1, request.displayName());
            statement.setString(2, request.email());
            statement.setString(3, request.locality());
            statement.setArray(4, connection.createArrayOf("text", safeList(request.helpAreas()).toArray(String[]::new)));
            statement.setString(5, onboardingStatus.name());
            statement.setTimestamp(6, Timestamp.from(updatedAt));
            statement.setObject(7, id);
            return statement;
        });
    }

    public void updateRole(UUID id, Role role, Instant updatedAt) {
        jdbc.update("""
                UPDATE users
                SET role = ?, updated_at = ?
                WHERE id = ?
                """, role.name(), Timestamp.from(updatedAt), id);
    }

    public void updateUserKycStatus(UUID id, KycStatus status, OnboardingStatus onboardingStatus, Instant updatedAt) {
        jdbc.update("""
                UPDATE users
                SET kyc_status = ?, onboarding_status = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), onboardingStatus.name(), Timestamp.from(updatedAt), id);
    }

    public void applyTrustDelta(UUID id, int delta, Instant updatedAt) {
        jdbc.update("""
                UPDATE users
                SET trust_score = GREATEST(0, LEAST(100, trust_score + ?)), updated_at = ?
                WHERE id = ?
                """, delta, Timestamp.from(updatedAt), id);
    }

    public void savePreferences(Preferences preferences) {
        int updated = jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    UPDATE user_preferences
                    SET preferred_language = ?, notification_channels = ?, consent_share_profile = ?, consent_contact = ?, consent_data_processing = ?, updated_at = ?
                    WHERE user_id = ?
                    """);
            statement.setString(1, preferences.preferredLanguage());
            statement.setArray(2, connection.createArrayOf("text", preferences.notificationChannels().toArray(String[]::new)));
            statement.setBoolean(3, preferences.consentShareProfile());
            statement.setBoolean(4, preferences.consentContact());
            statement.setBoolean(5, preferences.consentDataProcessing());
            statement.setTimestamp(6, Timestamp.from(preferences.updatedAt()));
            statement.setObject(7, preferences.userId());
            return statement;
        });
        if (updated == 0) {
            jdbc.update(connection -> {
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO user_preferences (user_id, preferred_language, notification_channels, consent_share_profile, consent_contact, consent_data_processing, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """);
                statement.setObject(1, preferences.userId());
                statement.setString(2, preferences.preferredLanguage());
                statement.setArray(3, connection.createArrayOf("text", preferences.notificationChannels().toArray(String[]::new)));
                statement.setBoolean(4, preferences.consentShareProfile());
                statement.setBoolean(5, preferences.consentContact());
                statement.setBoolean(6, preferences.consentDataProcessing());
                statement.setTimestamp(7, Timestamp.from(preferences.updatedAt()));
                return statement;
            });
        }
    }

    public Optional<Preferences> findPreferences(UUID userId) {
        return jdbc.query("""
                SELECT user_id, preferred_language, notification_channels, consent_share_profile, consent_contact, consent_data_processing, updated_at
                FROM user_preferences
                WHERE user_id = ?
                """, preferencesMapper(), userId).stream().findFirst();
    }

    public void saveAddress(Address address) {
        int updated = jdbc.update("""
                UPDATE user_addresses
                SET line1 = ?, line2 = ?, city = ?, state = ?, postal_code = ?, country = ?, latitude = ?, longitude = ?, service_radius_km = ?, updated_at = ?
                WHERE user_id = ?
                """,
                address.line1(),
                address.line2(),
                address.city(),
                address.state(),
                address.postalCode(),
                address.country(),
                address.latitude(),
                address.longitude(),
                address.serviceRadiusKm(),
                Timestamp.from(address.updatedAt()),
                address.userId());
        if (updated == 0) {
            jdbc.update("""
                    INSERT INTO user_addresses (user_id, line1, line2, city, state, postal_code, country, latitude, longitude, service_radius_km, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    address.userId(),
                    address.line1(),
                    address.line2(),
                    address.city(),
                    address.state(),
                    address.postalCode(),
                    address.country(),
                    address.latitude(),
                    address.longitude(),
                    address.serviceRadiusKm(),
                    Timestamp.from(address.updatedAt()));
        }
    }

    public Optional<Address> findAddress(UUID userId) {
        return jdbc.query("""
                SELECT user_id, line1, line2, city, state, postal_code, country, latitude, longitude, service_radius_km, updated_at
                FROM user_addresses
                WHERE user_id = ?
                """, addressMapper(), userId).stream().findFirst();
    }

    public void createKycDocument(KycDocument document) {
        jdbc.update("""
                INSERT INTO kyc_documents (id, user_id, document_type, document_uri, status, reviewer_id, notes, submitted_at, reviewed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                document.id(),
                document.userId(),
                document.documentType().name(),
                document.documentUri(),
                document.status().name(),
                document.reviewerId(),
                document.notes(),
                Timestamp.from(document.submittedAt()),
                timestampOrNull(document.reviewedAt()));
    }

    public Optional<KycDocument> findKycDocument(UUID documentId) {
        return jdbc.query("""
                SELECT id, user_id, document_type, document_uri, status, reviewer_id, notes, submitted_at, reviewed_at
                FROM kyc_documents
                WHERE id = ?
                """, kycDocumentMapper(), documentId).stream().findFirst();
    }

    public List<KycDocument> listKycDocuments(UUID userId) {
        return jdbc.query("""
                SELECT id, user_id, document_type, document_uri, status, reviewer_id, notes, submitted_at, reviewed_at
                FROM kyc_documents
                WHERE user_id = ?
                ORDER BY submitted_at DESC
                """, kycDocumentMapper(), userId);
    }

    public void reviewKycDocument(KycDocument document) {
        jdbc.update("""
                UPDATE kyc_documents
                SET status = ?, reviewer_id = ?, notes = ?, reviewed_at = ?
                WHERE id = ?
                """,
                document.status().name(),
                document.reviewerId(),
                document.notes(),
                timestampOrNull(document.reviewedAt()),
                document.id());
    }

    public void createTrustSignal(TrustSignal signal) {
        jdbc.update("""
                INSERT INTO trust_signals (id, user_id, signal_type, score_delta, source, notes, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                signal.id(),
                signal.userId(),
                signal.signalType(),
                signal.scoreDelta(),
                signal.source(),
                signal.notes(),
                Timestamp.from(signal.createdAt()));
    }

    public List<TrustSignal> listTrustSignals(UUID userId) {
        return jdbc.query("""
                SELECT id, user_id, signal_type, score_delta, source, notes, created_at
                FROM trust_signals
                WHERE user_id = ?
                ORDER BY created_at DESC
                """, trustSignalMapper(), userId);
    }

    public void createActivity(ActivityLog activity) {
        jdbc.update("""
                INSERT INTO user_activity_logs (id, user_id, actor_id, action, details, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                activity.id(),
                activity.userId(),
                activity.actorId(),
                activity.action(),
                activity.details(),
                Timestamp.from(activity.createdAt()));
    }

    public List<ActivityLog> listActivity(UUID userId) {
        return jdbc.query("""
                SELECT id, user_id, actor_id, action, details, created_at
                FROM user_activity_logs
                WHERE user_id = ?
                ORDER BY created_at DESC
                """, activityMapper(), userId);
    }

    public void createDomainEvent(DomainEvent event) {
        jdbc.update("""
                INSERT INTO user_domain_events (id, aggregate_id, event_type, payload, published, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                event.id(),
                event.aggregateId(),
                event.eventType(),
                event.payload(),
                event.published(),
                Timestamp.from(event.createdAt()));
    }

    public List<DomainEvent> listDomainEvents() {
        return jdbc.query("""
                SELECT id, aggregate_id, event_type, payload, published, created_at
                FROM user_domain_events
                ORDER BY created_at DESC
                LIMIT 100
                """, domainEventMapper());
    }

    public void createSession(UserSession session) {
        jdbc.update("""
                INSERT INTO user_sessions (id, user_id, channel, subject, otp_verified, expires_at, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                session.id(),
                session.userId(),
                session.channel().name(),
                session.subject(),
                session.otpVerified(),
                Timestamp.from(session.expiresAt()),
                Timestamp.from(session.createdAt()));
    }

    public Optional<UserSession> findSession(UUID sessionId) {
        return jdbc.query("""
                SELECT id, user_id, channel, subject, otp_verified, expires_at, created_at
                FROM user_sessions
                WHERE id = ?
                """, sessionMapper(), sessionId).stream().findFirst();
    }

    public void updateSession(UserSession session) {
        jdbc.update("""
                UPDATE user_sessions
                SET otp_verified = ?
                WHERE id = ?
                """, session.otpVerified(), session.id());
    }

    public void createAdminReview(AdminReviewAction action) {
        jdbc.update("""
                INSERT INTO admin_review_actions (id, target_user_id, admin_id, action, notes, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                action.id(),
                action.targetUserId(),
                action.adminId(),
                action.action().name(),
                action.notes(),
                Timestamp.from(action.createdAt()));
    }

    public List<AdminReviewAction> listAdminReviews(UUID userId) {
        return jdbc.query("""
                SELECT id, target_user_id, admin_id, action, notes, created_at
                FROM admin_review_actions
                WHERE target_user_id = ?
                ORDER BY created_at DESC
                """, adminReviewMapper(), userId);
    }

    private RowMapper<UserProfile> userMapper() {
        return (resultSet, rowNum) -> new UserProfile(
                resultSet.getObject("id", UUID.class),
                Role.valueOf(resultSet.getString("role")),
                resultSet.getString("display_name"),
                resultSet.getString("phone"),
                resultSet.getString("email"),
                resultSet.getString("locality"),
                stringList(resultSet.getArray("help_areas")),
                resultSet.getInt("trust_score"),
                OnboardingStatus.valueOf(resultSet.getString("onboarding_status")),
                KycStatus.valueOf(resultSet.getString("kyc_status")),
                resultSet.getTimestamp("created_at").toInstant(),
                resultSet.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<Preferences> preferencesMapper() {
        return (resultSet, rowNum) -> new Preferences(
                resultSet.getObject("user_id", UUID.class),
                resultSet.getString("preferred_language"),
                stringList(resultSet.getArray("notification_channels")),
                resultSet.getBoolean("consent_share_profile"),
                resultSet.getBoolean("consent_contact"),
                resultSet.getBoolean("consent_data_processing"),
                resultSet.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<Address> addressMapper() {
        return (resultSet, rowNum) -> new Address(
                resultSet.getObject("user_id", UUID.class),
                resultSet.getString("line1"),
                resultSet.getString("line2"),
                resultSet.getString("city"),
                resultSet.getString("state"),
                resultSet.getString("postal_code"),
                resultSet.getString("country"),
                nullableDouble(resultSet.getObject("latitude")),
                nullableDouble(resultSet.getObject("longitude")),
                nullableInteger(resultSet.getObject("service_radius_km")),
                resultSet.getTimestamp("updated_at").toInstant()
        );
    }

    private RowMapper<KycDocument> kycDocumentMapper() {
        return (resultSet, rowNum) -> new KycDocument(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                KycDocumentType.valueOf(resultSet.getString("document_type")),
                resultSet.getString("document_uri"),
                KycStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("reviewer_id", UUID.class),
                resultSet.getString("notes"),
                resultSet.getTimestamp("submitted_at").toInstant(),
                instantOrNull(resultSet.getTimestamp("reviewed_at"))
        );
    }

    private RowMapper<TrustSignal> trustSignalMapper() {
        return (resultSet, rowNum) -> new TrustSignal(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                resultSet.getString("signal_type"),
                resultSet.getInt("score_delta"),
                resultSet.getString("source"),
                resultSet.getString("notes"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<ActivityLog> activityMapper() {
        return (resultSet, rowNum) -> new ActivityLog(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                resultSet.getObject("actor_id", UUID.class),
                resultSet.getString("action"),
                resultSet.getString("details"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<DomainEvent> domainEventMapper() {
        return (resultSet, rowNum) -> new DomainEvent(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("aggregate_id", UUID.class),
                resultSet.getString("event_type"),
                resultSet.getString("payload"),
                resultSet.getBoolean("published"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<UserSession> sessionMapper() {
        return (resultSet, rowNum) -> new UserSession(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                SessionChannel.valueOf(resultSet.getString("channel")),
                resultSet.getString("subject"),
                resultSet.getBoolean("otp_verified"),
                resultSet.getTimestamp("expires_at").toInstant(),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private RowMapper<AdminReviewAction> adminReviewMapper() {
        return (resultSet, rowNum) -> new AdminReviewAction(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("target_user_id", UUID.class),
                resultSet.getObject("admin_id", UUID.class),
                AdminAction.valueOf(resultSet.getString("action")),
                resultSet.getString("notes"),
                resultSet.getTimestamp("created_at").toInstant()
        );
    }

    private List<String> stringList(Array array) throws java.sql.SQLException {
        if (array == null) {
            return List.of();
        }
        Object values = array.getArray();
        if (values instanceof String[] strings) {
            return List.of(strings);
        }
        if (values instanceof Object[] objects) {
            return Arrays.stream(objects).map(String::valueOf).toList();
        }
        return List.of();
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private Timestamp timestampOrNull(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private Instant instantOrNull(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private Double nullableDouble(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    private Integer nullableInteger(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }
}
