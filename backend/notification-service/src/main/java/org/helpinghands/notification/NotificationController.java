package org.helpinghands.notification;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/api/v1")
class NotificationController {
    private final NotificationService service;

    NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "notification-service");
    }

    @PostMapping("/notifications/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    IngestResult ingestEvent(@Valid @RequestBody NotificationEventRequest request) {
        return service.ingestEvent(request);
    }

    @PostMapping("/notifications/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    IngestResult sendNotification(@Valid @RequestBody SendNotificationRequest request) {
        return service.sendNotification(request);
    }

    @PostMapping("/notifications/process")
    List<NotificationJob> process(@Valid @RequestBody(required = false) ProcessQueueRequest request) {
        return service.processDueJobs(request == null || request.limit() == null ? 25 : request.limit());
    }

    @PostMapping("/notifications/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void registerDevice(@Valid @RequestBody DeviceTokenRegistrationRequest request) {
        service.registerDeviceToken(request);
    }

    @PostMapping("/notifications/webhooks/delivery")
    DeliveryLog deliveryWebhook(@Valid @RequestBody DeliveryWebhookRequest request) {
        return service.recordDelivery(request);
    }

    @PostMapping("/notifications/templates")
    @ResponseStatus(HttpStatus.CREATED)
    NotificationTemplate upsertTemplate(@Valid @RequestBody UpsertTemplateRequest request) {
        return service.upsertTemplate(request);
    }

    @GetMapping("/notifications/templates")
    List<NotificationTemplate> templates(@RequestParam(name = "templateKey", required = false) String templateKey) {
        return service.listTemplates(templateKey);
    }

    @GetMapping("/notifications/jobs")
    List<NotificationJob> jobs(
            @RequestParam(name = "status", required = false) JobStatus status,
            @RequestParam(name = "recipientUserId", required = false) UUID recipientUserId
    ) {
        return service.listJobs(status, recipientUserId);
    }

    @GetMapping("/notifications/events")
    List<QueuedEvent> events() {
        return service.listEvents();
    }

    @GetMapping("/notifications/dlq")
    List<DeadLetter> deadLetters() {
        return service.listDeadLetters();
    }

    @GetMapping("/notifications/metrics")
    NotificationSummary metrics() {
        return service.summary();
    }

    @PatchMapping("/notifications/jobs/{jobId}/retry")
    NotificationJob retryJob(@PathVariable("jobId") UUID jobId) {
        return service.retryJob(jobId);
    }
}
