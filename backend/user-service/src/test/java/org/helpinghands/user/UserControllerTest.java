package org.helpinghands.user;

import tools.jackson.databind.ObjectMapper;
import org.helpinghands.user.controller.UserController;
import org.helpinghands.user.model.CreateSessionRequest;
import org.helpinghands.user.model.CreateUserRequest;
import org.helpinghands.user.model.KycStatus;
import org.helpinghands.user.model.OnboardingStatus;
import org.helpinghands.user.model.Role;
import org.helpinghands.user.model.SessionChannel;
import org.helpinghands.user.model.UserProfile;
import org.helpinghands.user.model.UserSession;
import org.helpinghands.user.model.UserSummary;
import org.helpinghands.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    @DisplayName("GET /api/v1/health should return UP status")
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("user-service"));
    }

    @Test
    @DisplayName("POST /api/v1/users should register user and return 201 Created")
    void testRegisterUser() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                Role.HELPER,
                "Bob Builder",
                "+19876543210",
                "bob@example.com",
                "North City",
                List.of("EDUCATION"),
                null,
                null
        );

        UUID userId = UUID.randomUUID();
        UserProfile profile = new UserProfile(
                userId,
                Role.HELPER,
                "Bob Builder",
                "+19876543210",
                "bob@example.com",
                "North City",
                List.of("EDUCATION"),
                0,
                OnboardingStatus.REGISTERED,
                KycStatus.NOT_STARTED,
                Instant.now(),
                Instant.now()
        );

        UserSummary summary = new UserSummary(
                profile,
                null,
                null,
                List.of(),
                List.of()
        );

        Mockito.when(userService.register(any(CreateUserRequest.class))).thenReturn(summary);

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profile.id").value(userId.toString()))
                .andExpect(jsonPath("$.profile.displayName").value("Bob Builder"));
    }

    @Test
    @DisplayName("GET /api/v1/users/{userId} should return user summary")
    void testGetUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UserProfile profile = new UserProfile(
                userId,
                Role.BENEFICIARY,
                "Alice Wonder",
                "+19876543211",
                "alice@example.com",
                "South City",
                List.of(),
                10,
                OnboardingStatus.ACTIVE,
                KycStatus.APPROVED,
                Instant.now(),
                Instant.now()
        );

        UserSummary summary = new UserSummary(
                profile,
                null,
                null,
                List.of(),
                List.of()
        );

        Mockito.when(userService.getUser(userId)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/users/{userId}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.id").value(userId.toString()))
                .andExpect(jsonPath("$.profile.role").value("BENEFICIARY"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/sessions should create session")
    void testCreateSession() throws Exception {
        UUID userId = UUID.randomUUID();
        CreateSessionRequest request = new CreateSessionRequest(
                userId,
                SessionChannel.SMS,
                "+19876543211"
        );

        UUID sessionId = UUID.randomUUID();
        UserSession session = new UserSession(
                sessionId,
                userId,
                SessionChannel.SMS,
                "+19876543211",
                false,
                Instant.now().plusSeconds(300),
                Instant.now()
        );

        Mockito.when(userService.createSession(any(CreateSessionRequest.class))).thenReturn(session);

        mockMvc.perform(post("/api/v1/auth/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.otpVerified").value(false));
    }
}
