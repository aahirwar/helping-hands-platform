package org.helpinghands.gateway.controller;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.helpinghands.gateway.client.NeedServiceClient;
import org.helpinghands.gateway.client.NotificationServiceClient;
import org.helpinghands.gateway.client.UserServiceClient;
import org.helpinghands.gateway.client.VerificationServiceClient;
import org.helpinghands.gateway.repository.PlatformRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlatformController.class)
class PlatformControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PlatformRepository repository;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @MockitoBean
    private NeedServiceClient needServiceClient;

    @MockitoBean
    private NotificationServiceClient notificationServiceClient;

    @MockitoBean
    private VerificationServiceClient verificationServiceClient;

    @Test
    @DisplayName("GET /api/v1/health should return UP status")
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("api-gateway"));
    }

    @Test
    @DisplayName("POST /api/v1/users should forward to UserServiceClient")
    void testCreateUser() throws Exception {
        ObjectNode request = objectMapper.createObjectNode()
                .put("role", "HELPER")
                .put("displayName", "Alice")
                .put("phone", "+1234567890")
                .put("locality", "Downtown");

        ObjectNode response = objectMapper.createObjectNode()
                .put("id", UUID.randomUUID().toString())
                .put("displayName", "Alice");

        Mockito.when(userServiceClient.forward(eq(HttpMethod.POST), eq("/api/v1/users"), any()))
                .thenReturn(ResponseEntity.status(201).body(response));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Alice"));
    }

    @Test
    @DisplayName("GET /api/v1/needs should forward to NeedServiceClient")
    void testListNeeds() throws Exception {
        ObjectNode response = objectMapper.createObjectNode();
        response.putArray("items");

        Mockito.when(needServiceClient.forward(eq(HttpMethod.GET), eq("/api/v1/needs"), any()))
                .thenReturn(ResponseEntity.ok(response));

        mockMvc.perform(get("/api/v1/needs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    @DisplayName("POST /api/v1/notifications/send should forward to NotificationServiceClient")
    void testSendNotification() throws Exception {
        ObjectNode request = objectMapper.createObjectNode()
                .put("templateKey", "need_matched")
                .put("recipientUserId", UUID.randomUUID().toString());

        ObjectNode response = objectMapper.createObjectNode()
                .put("status", "QUEUED");

        Mockito.when(notificationServiceClient.forward(eq(HttpMethod.POST), eq("/api/v1/notifications/send"), any()))
                .thenReturn(ResponseEntity.status(202).body(response));

        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"));
    }

    @Test
    @DisplayName("GET /api/v1/impact/summary should forward to NeedServiceClient")
    void testImpactSummary() throws Exception {
        ObjectNode response = objectMapper.createObjectNode()
                .put("totalUsers", 50)
                .put("totalNeeds", 20);

        Mockito.when(needServiceClient.forward(eq(HttpMethod.GET), eq("/api/v1/impact/summary"), any()))
                .thenReturn(ResponseEntity.ok(response));

        mockMvc.perform(get("/api/v1/impact/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(50));
    }
}
