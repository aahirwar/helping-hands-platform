package org.helpinghands.notification.adapter;

import org.helpinghands.notification.model.Channel;
import org.helpinghands.notification.model.NotificationJob;

public interface ChannelAdapter {
    boolean supports(Channel channel);
    String provider();
    ProviderResult send(NotificationJob job);
}
