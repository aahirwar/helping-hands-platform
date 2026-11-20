package org.helpinghands.gateway.client;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NeedServiceClient extends BaseServiceClient {
    public NeedServiceClient(@Value("${services.need-management-service.base-url}") String baseUrl, RestClient.Builder builder) {
        super("need-management-service", baseUrl, builder, LoggerFactory.getLogger(NeedServiceClient.class));
    }
}
