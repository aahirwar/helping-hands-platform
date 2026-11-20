package org.helpinghands.gateway.client;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UserServiceClient extends BaseServiceClient {
    public UserServiceClient(@Value("${services.user-service.base-url}") String baseUrl, RestClient.Builder builder) {
        super("user-service", baseUrl, builder, LoggerFactory.getLogger(UserServiceClient.class));
    }
}
