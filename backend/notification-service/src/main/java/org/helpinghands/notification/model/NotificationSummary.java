package org.helpinghands.notification.model;

public record NotificationSummary(
        long queuedEvents,
        long scheduledJobs,
        long sentJobs,
        long deliveredJobs,
        long failedJobs,
        long deadLetters
) { }
