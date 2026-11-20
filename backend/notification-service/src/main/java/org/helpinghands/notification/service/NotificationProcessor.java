package org.helpinghands.notification.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationProcessor {
    private final NotificationService service;

    public NotificationProcessor(NotificationService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${notifications.processing.fixed-delay-ms:30000}")
    public void processDueNotifications() {
        service.processDueJobs(25);
    }
}
