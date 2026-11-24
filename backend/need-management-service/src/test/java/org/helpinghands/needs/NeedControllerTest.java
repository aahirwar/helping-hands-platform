package org.helpinghands.needs;

import tools.jackson.databind.ObjectMapper;
import org.helpinghands.needs.controller.NeedController;
import org.helpinghands.needs.model.CreateNeedRequest;
import org.helpinghands.needs.model.ImpactSummary;
import org.helpinghands.needs.model.NeedCategory;
import org.helpinghands.needs.model.NeedRequest;
import org.helpinghands.needs.model.NeedSearch;
import org.helpinghands.needs.model.NeedStatus;
import org.helpinghands.needs.model.Urgency;
import org.helpinghands.needs.service.NeedService;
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

@WebMvcTest(NeedController.class)
class NeedControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NeedService needService;

    @Test
    @DisplayName("GET /api/v1/health should return UP status")
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("need-management-service"));
    }

    @Test
    @DisplayName("POST /api/v1/needs should create need and return 201 Created")
    void testCreateNeed() throws Exception {
        UUID needId = UUID.randomUUID();
        UUID beneficiaryId = UUID.randomUUID();

        CreateNeedRequest request = new CreateNeedRequest(
                beneficiaryId,
                NeedCategory.FOOD_SHELTER,
                "Ration kits required",
                Urgency.HIGH,
                "East District",
                List.of(),
                null,
                null,
                null
        );

        NeedRequest needResponse = new NeedRequest(
                needId,
                beneficiaryId,
                NeedCategory.FOOD_SHELTER,
                "Ration kits required",
                Urgency.HIGH,
                "East District",
                NeedStatus.SUBMITTED,
                List.of(),
                50,
                null,
                null,
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        Mockito.when(needService.createNeed(any(CreateNeedRequest.class))).thenReturn(needResponse);

        mockMvc.perform(post("/api/v1/needs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(needId.toString()))
                .andExpect(jsonPath("$.category").value("FOOD_SHELTER"));
    }

    @Test
    @DisplayName("GET /api/v1/needs should list needs")
    void testListNeeds() throws Exception {
        Mockito.when(needService.listNeeds(any(NeedSearch.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/needs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/impact/summary should return impact metrics")
    void testImpactSummary() throws Exception {
        ImpactSummary summary = new ImpactSummary(100, 50, 40, 30, 25);
        Mockito.when(needService.impactSummary()).thenReturn(summary);

        mockMvc.perform(get("/api/v1/impact/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(100))
                .andExpect(jsonPath("$.totalNeeds").value(50));
    }
}
