package org.helpinghands.gateway.client;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class VerificationServiceClient extends BaseServiceClient {
    public VerificationServiceClient(@Value("${services.verification-service.base-url}") String baseUrl, RestClient.Builder builder) {
        super("verification-service", baseUrl, builder, LoggerFactory.getLogger(VerificationServiceClient.class));
    }
}
