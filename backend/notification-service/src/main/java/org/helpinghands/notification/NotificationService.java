package org.helpinghands.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
class NotificationService {
    private static final int DEFAULT_MAX_ATTEMPTS = 3;
    private final NotificationRepository repository;
    private final ObjectMapper objectMapper;
    private final List<ChannelAdapter> adapters;

    NotificationService(NotificationRepository repository, ObjectMapper objectMapper, ExpoPushClient expoPushClient) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.adapters = List.of(new SmsAdapter(), new WhatsAppAdapter(), new PushAdapter(expoPushClient));
    }

    void registerDeviceToken(DeviceTokenRegistrationRequest request) {
        repository.registerDeviceToken(request);
    }

    @Transactional
    IngestResult ingestEvent(NotificationEventRequest request) {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        String payload = toJson(request);
        QueuedEvent event = new QueuedEvent(eventId, request.aggregateId(), request.eventType().trim(), payload, QueueStatus.RECEIVED, 0, now, null, now, now);
        repository.createQueuedEvent(event);
        try {
            List<NotificationJob> jobs = createJobs(eventId, request);
            repository.updateEventStatus(eventId, QueueStatus.PROCESSED, 1, null, now);
            return new IngestResult(eventId, QueueStatus.PROCESSED, jobs.size(), jobs.stream().map(NotificationJob::id).toList());
        } catch (RuntimeException exception) {
            repository.updateEventStatus(eventId, QueueStatus.FAILED, 1, exception.getMessage(), now.plus(Duration.ofMinutes(5)));
            repository.createDeadLetter(new DeadLetter(UUID.randomUUID(), eventId, "EVENT", request.eventType(), payload, exception.getMessage(), now));
            repository.updateEventStatus(eventId, QueueStatus.DLQ, 1, exception.getMessage(), now);
            return new IngestResult(eventId, QueueStatus.DLQ, 0, List.of());
        }
    }

    @Transactional
    IngestResult sendNotification(SendNotificationRequest request) {
        NotificationEventRequest eventRequest = new NotificationEventRequest(
                request.templateKey(),
                null,
                request.recipientUserId(),
                List.of(request.recipientUserId()),
                null,
                null,
                null,
                request.templateKey(),
                request.channels(),
                request.language(),
                request.scheduledAt(),
                request.attributes()
        );
        return ingestEvent(eventRequest);
    }

    @Transactional
    List<NotificationJob> processDueJobs(int limit) {
        List<NotificationJob> dueJobs = repository.findDueJobs(Math.min(limit, 100), Instant.now());
        List<NotificationJob> processed = new ArrayList<>();
        for (NotificationJob job : dueJobs) {
            processed.add(sendJob(job));
        }
        return processed;
    }

    @Transactional
    DeliveryLog recordDelivery(DeliveryWebhookRequest request) {
        NotificationJob job = repository.findJob(request.jobId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification job not found"));
        JobStatus status = request.status() == DeliveryStatus.FAILED ? JobStatus.FAILED : JobStatus.DELIVERED;
        repository.updateJobDelivery(job.id(), status, request.providerMessageId(), request.detail(), Instant.now());
        DeliveryLog log = new DeliveryLog(UUID.randomUUID(), job.id(), request.channel(), providerName(request.channel()), request.status(), request.providerMessageId(), request.detail(), Instant.now());
        repository.createDeliveryLog(log);
        return log;
    }

    @Transactional
    NotificationTemplate upsertTemplate(UpsertTemplateRequest request) {
        String language = language(request.language());
        NotificationTemplate existing = repository.findTemplate(request.templateKey(), request.channel(), language).orElse(null);
        NotificationTemplate template = new NotificationTemplate(
                existing == null ? UUID.randomUUID() : existing.id(),
                request.templateKey().trim(),
                request.channel(),
                language,
                blankToNull(request.subject()),
                request.body().trim(),
                request.active() == null || request.active(),
                existing == null ? Instant.now() : existing.createdAt(),
                Instant.now()
        );
        repository.upsertTemplate(template);
        return template;
    }

    List<NotificationTemplate> listTemplates(String templateKey) {
        return repository.listTemplates(blankToNull(templateKey));
    }

    List<NotificationJob> listJobs(JobStatus status, UUID recipientUserId) {
        return repository.listJobs(status, recipientUserId);
    }

    List<QueuedEvent> listEvents() {
        return repository.listEvents();
    }

    List<DeadLetter> listDeadLetters() {
        return repository.listDeadLetters();
    }

    NotificationSummary summary() {
        return repository.summary();
    }

    @Transactional
    NotificationJob retryJob(UUID jobId) {
        NotificationJob job = repository.findJob(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification job not found"));
        if (job.attempts() >= job.maxAttempts()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job exceeded max attempts and is in retry DLQ");
        }
        repository.scheduleRetry(job.id(), Instant.now(), null);
        return repository.findJob(job.id()).orElseThrow();
    }

    private List<NotificationJob> createJobs(UUID eventId, NotificationEventRequest request) {
        List<Recipient> recipients = resolveRecipients(request);
        if (recipients.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No eligible recipients after preference and consent checks");
        }
        List<NotificationJob> jobs = new ArrayList<>();
        String templateKey = blankToDefault(request.templateKey(), request.eventType());
        for (Recipient recipient : recipients) {
            List<Channel> channels = allowedChannels(request.channels(), recipient);
            for (Channel channel : channels) {
                NotificationTemplate template = repository.findTemplate(templateKey, channel, recipient.language())
                        .or(() -> repository.findTemplate(templateKey, channel, "en"))
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No active template for " + templateKey + " on " + channel));
                String message = render(template.body(), request, recipient);
                String subject = template.subject() == null ? null : render(template.subject(), request, recipient);
                Instant scheduledAt = schedule(request.scheduledAt(), recipient, channel);
                NotificationJob job = new NotificationJob(
                        UUID.randomUUID(),
                        eventId,
                        request.eventType(),
                        request.aggregateId(),
                        recipient.userId(),
                        recipient.phone(),
                        recipient.email(),
                        recipient.deviceToken(),
                        recipient.displayName(),
                        channel,
                        template.templateKey(),
                        template.language(),
                        subject,
                        message,
                        JobStatus.SCHEDULED,
                        scheduledAt,
                        0,
                        DEFAULT_MAX_ATTEMPTS,
                        null,
                        null,
                        Instant.now(),
                        Instant.now()
                );
                repository.createJob(job);
                jobs.add(job);
            }
        }
        return jobs;
    }

    private NotificationJob sendJob(NotificationJob job) {
        ChannelAdapter adapter = adapters.stream()
                .filter(candidate -> candidate.supports(job.channel()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported channel " + job.channel()));
        ProviderResult result = adapter.send(job);
        Instant now = Instant.now();
        repository.incrementAttempt(job.id(), result.success() ? JobStatus.SENT : JobStatus.FAILED, result.providerMessageId(), result.detail(), now);
        DeliveryLog log = new DeliveryLog(UUID.randomUUID(), job.id(), job.channel(), adapter.provider(), result.success() ? DeliveryStatus.SENT : DeliveryStatus.FAILED, result.providerMessageId(), result.detail(), now);
        repository.createDeliveryLog(log);
        NotificationJob updated = repository.findJob(job.id()).orElseThrow();
        if (!result.success() && updated.attempts() >= updated.maxAttempts()) {
            repository.createDeadLetter(new DeadLetter(UUID.randomUUID(), job.id(), "JOB", job.eventType(), job.message(), result.detail(), now));
        } else if (!result.success()) {
            repository.scheduleRetry(job.id(), now.plus(Duration.ofMinutes(5L * updated.attempts())), result.detail());
        }
        return repository.findJob(job.id()).orElseThrow();
    }

    private List<Recipient> resolveRecipients(NotificationEventRequest request) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (request.recipientUserId() != null) {
            ids.add(request.recipientUserId());
        }
        if (request.recipientUserIds() != null) {
            ids.addAll(request.recipientUserIds());
        }
        List<Recipient> recipients = new ArrayList<>();
        for (UUID id : ids) {
            repository.findRecipient(id).filter(recipient -> !recipient.allowedChannels().isEmpty()).ifPresent(recipients::add);
        }
        if (recipients.isEmpty() && (request.recipientPhone() != null || request.recipientDeviceToken() != null)) {
            recipients.add(new Recipient(null, "community member", request.recipientPhone(), request.recipientEmail(), request.recipientDeviceToken(), language(request.language()), channelsOrDefault(request.channels())));
        }
        return recipients;
    }

    private List<Channel> allowedChannels(List<Channel> requested, Recipient recipient) {
        List<Channel> wanted = channelsOrDefault(requested);
        return wanted.stream()
                .filter(recipient.allowedChannels()::contains)
                .filter(channel -> channel != Channel.SMS || hasText(recipient.phone()))
                .filter(channel -> channel != Channel.WHATSAPP || hasText(recipient.phone()))
                .filter(channel -> channel != Channel.PUSH || hasText(recipient.deviceToken()))
                .toList();
    }

    private Instant schedule(Instant requested, Recipient recipient, Channel channel) {
        Instant base = requested == null ? Instant.now() : requested;
        if (recipient.userId() == null) {
            return base;
        }
        long recent = repository.countRecentJobs(recipient.userId(), channel, Instant.now().minus(Duration.ofMinutes(1)));
        return recent >= 20 ? base.plus(Duration.ofMinutes(1)) : base;
    }

    private String render(String template, NotificationEventRequest request, Recipient recipient) {
        String rendered = template
                .replace("{{displayName}}", nullToDefault(recipient.displayName(), "community member"))
                .replace("{{aggregateId}}", request.aggregateId() == null ? "your case" : request.aggregateId().toString())
                .replace("{{eventType}}", request.eventType());
        if (request.attributes() != null) {
            for (Map.Entry<String, Object> entry : request.attributes().entrySet()) {
                rendered = rendered.replace("{{" + entry.getKey() + "}}", String.valueOf(entry.getValue()));
            }
        }
        return rendered;
    }

    private List<Channel> channelsOrDefault(List<Channel> channels) {
        return channels == null || channels.isEmpty() ? List.of(Channel.SMS, Channel.WHATSAPP, Channel.PUSH) : channels;
    }

    private String providerName(Channel channel) {
        return switch (channel) {
            case SMS -> "local-sms-provider";
            case WHATSAPP -> "local-whatsapp-provider";
            case PUSH -> "local-push-provider";
        };
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to serialize notification event");
        }
    }

    private String language(String language) {
        return blankToDefault(language, "en").toLowerCase(Locale.ROOT);
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String nullToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

record ProviderResult(boolean success, String providerMessageId, String detail) { }

interface ChannelAdapter {
    boolean supports(Channel channel);
    String provider();
    ProviderResult send(NotificationJob job);
}

class SmsAdapter implements ChannelAdapter {
    public boolean supports(Channel channel) {
        return channel == Channel.SMS;
    }

    public String provider() {
        return "local-sms-provider";
    }

    public ProviderResult send(NotificationJob job) {
        if (job.recipientPhone() == null || job.recipientPhone().isBlank()) {
            return new ProviderResult(false, null, "Missing SMS phone number");
        }
        return new ProviderResult(true, "sms-" + UUID.randomUUID(), "SMS accepted for delivery");
    }
}

class WhatsAppAdapter implements ChannelAdapter {
    public boolean supports(Channel channel) {
        return channel == Channel.WHATSAPP;
    }

    public String provider() {
        return "local-whatsapp-provider";
    }

    public ProviderResult send(NotificationJob job) {
        if (job.recipientPhone() == null || job.recipientPhone().isBlank()) {
            return new ProviderResult(false, null, "Missing WhatsApp phone number");
        }
        return new ProviderResult(true, "wa-" + UUID.randomUUID(), "WhatsApp message accepted for delivery");
    }
}

class PushAdapter implements ChannelAdapter {
    private final ExpoPushClient client;

    PushAdapter(ExpoPushClient client) {
        this.client = client;
    }

    public boolean supports(Channel channel) {
        return channel == Channel.PUSH;
    }

    public String provider() {
        return "expo";
    }

    public ProviderResult send(NotificationJob job) {
        if (job.recipientDeviceToken() == null || job.recipientDeviceToken().isBlank()) {
            return new ProviderResult(false, null, "Missing push device token");
        }
        return client.send(job);
    }
}
