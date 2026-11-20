package org.helpinghands.gateway.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

public abstract class BaseServiceClient {
    protected final Logger log;
    protected final RestClient restClient;
    protected final String serviceName;

    protected BaseServiceClient(String serviceName, String baseUrl, RestClient.Builder builder, Logger log) {
        this.serviceName = serviceName;
        this.restClient = builder.baseUrl(baseUrl).build();
        this.log = log;
    }

    public ResponseEntity<JsonNode> forward(HttpMethod method, String path, Object body) {
        log.info("forwarding request to {} path: {}, method: {}, body: {}", serviceName, path, method, body);
        var requestSpec = restClient.method(method).uri(path);
        if (body != null) {
            requestSpec.body(body);
        }
        return requestSpec.exchange((request, response) -> {
            JsonNode responseBody = response.bodyTo(JsonNode.class);
            return ResponseEntity.status(response.getStatusCode())
                    .headers(response.getHeaders())
                    .body(responseBody);
        });
    }
}
