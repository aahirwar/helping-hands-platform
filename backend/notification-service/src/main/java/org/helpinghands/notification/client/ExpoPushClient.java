package org.helpinghands.notification.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.helpinghands.notification.adapter.ProviderResult;
import org.helpinghands.notification.model.NotificationJob;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class ExpoPushClient {
    private final RestClient restClient;
    private final String endpoint;

    public ExpoPushClient(
            RestClient.Builder builder,
            @Value("${notifications.push.expo-url:https://exp.host/--/api/v2/push/send}") String endpoint
    ) {
        this.restClient = builder.build();
        this.endpoint = endpoint;
    }

    public ProviderResult send(NotificationJob job) {
        try {
            JsonNode response = restClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "to", job.recipientDeviceToken(),
                            "title", job.subject() == null ? "Helping Hands" : job.subject(),
                            "body", job.message(),
                            "data", Map.of(
                                    "jobId", job.id().toString(),
                                    "eventType", job.eventType()
                            ),
                            "sound", "default",
                            "priority", "high"
                    ))
                    .retrieve()
                    .body(JsonNode.class);
            return parseResponse(response);
        } catch (RestClientException exception) {
            return new ProviderResult(false, null, "Expo Push API request failed: " + exception.getMessage());
        }
    }

    private ProviderResult parseResponse(JsonNode response) {
        if (response == null || !response.has("data") || !response.get("data").isArray()
                || response.get("data").isEmpty()) {
            return new ProviderResult(false, null, "Expo Push API returned an invalid response");
        }
        JsonNode result = response.get("data").get(0);
        if ("ok".equalsIgnoreCase(result.path("status").asText())) {
            return new ProviderResult(true, result.path("id").asText(null), "Push notification accepted by Expo");
        }
        String message = result.path("message").asText("Expo rejected the push notification");
        String details = result.path("details").toString();
        return new ProviderResult(false, null, message + (details.equals("{}") ? "" : ": " + details));
    }
}
