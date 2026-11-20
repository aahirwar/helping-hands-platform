package org.helpinghands.notification.adapter;

import org.helpinghands.notification.client.ExpoPushClient;
import org.helpinghands.notification.model.Channel;
import org.helpinghands.notification.model.NotificationJob;

public class PushAdapter implements ChannelAdapter {
    private final ExpoPushClient client;

    public PushAdapter(ExpoPushClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(Channel channel) {
        return channel == Channel.PUSH;
    }

    @Override
    public String provider() {
        return "expo";
    }

    @Override
    public ProviderResult send(NotificationJob job) {
        if (job.recipientDeviceToken() == null || job.recipientDeviceToken().isBlank()) {
            return new ProviderResult(false, null, "Missing push device token");
        }
        return client.send(job);
    }
}
