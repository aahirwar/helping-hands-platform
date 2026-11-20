package org.helpinghands.notification.adapter;

import org.helpinghands.notification.model.Channel;
import org.helpinghands.notification.model.NotificationJob;

import java.util.UUID;

public class WhatsAppAdapter implements ChannelAdapter {
    @Override
    public boolean supports(Channel channel) {
        return channel == Channel.WHATSAPP;
    }

    @Override
    public String provider() {
        return "local-whatsapp-provider";
    }

    @Override
    public ProviderResult send(NotificationJob job) {
        if (job.recipientPhone() == null || job.recipientPhone().isBlank()) {
            return new ProviderResult(false, null, "Missing WhatsApp phone number");
        }
        return new ProviderResult(true, "wa-" + UUID.randomUUID(), "WhatsApp message accepted for delivery");
    }
}
