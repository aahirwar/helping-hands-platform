package org.helpinghands.notification.adapter;

import org.helpinghands.notification.model.Channel;
import org.helpinghands.notification.model.NotificationJob;

import java.util.UUID;

public class SmsAdapter implements ChannelAdapter {
    @Override
    public boolean supports(Channel channel) {
        return channel == Channel.SMS;
    }

    @Override
    public String provider() {
        return "local-sms-provider";
    }

    @Override
    public ProviderResult send(NotificationJob job) {
        if (job.recipientPhone() == null || job.recipientPhone().isBlank()) {
            return new ProviderResult(false, null, "Missing SMS phone number");
        }
        return new ProviderResult(true, "sms-" + UUID.randomUUID(), "SMS accepted for delivery");
    }
}
