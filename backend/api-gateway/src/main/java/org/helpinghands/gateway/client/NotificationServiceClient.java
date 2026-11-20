package org.helpinghands.gateway.client;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationServiceClient extends BaseServiceClient {
    public NotificationServiceClient(@Value("${services.notification-service.base-url}") String baseUrl, RestClient.Builder builder) {
        super("notification-service", baseUrl, builder, LoggerFactory.getLogger(NotificationServiceClient.class));
    }
}
