package org.helpinghands.notification;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class NotificationProcessor {
    private final NotificationService service;

    NotificationProcessor(NotificationService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${notifications.processing.fixed-delay-ms:30000}")
    void processDueNotifications() {
        service.processDueJobs(25);
    }
}
