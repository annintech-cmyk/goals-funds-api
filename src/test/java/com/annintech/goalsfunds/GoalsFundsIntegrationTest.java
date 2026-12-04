package com.annintech.goalsfunds;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full integration test: the whole application starts with the H2 database from
 * src/test/resources/application.yml, and requests go through controller,
 * service, repository and database for real. Security is real too: each test logs in
 * and sends the JWT it gets back as "Authorization: Bearer <token>".
 */
@SpringBootTest
@AutoConfigureMockMvc
class GoalsFundsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String bearer;

    @BeforeEach
    void loginAndGetToken() throws Exception {
        String body = "{\"email\":\"ann@example.com\",\"name\":\"Ann\"}";
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andReturn().getResponse().getContentAsString();
        bearer = "Bearer " + JsonPath.read(json, "$.token");
    }

    @Test
    void protectedEndpointsRejectMissingOrBadToken() throws Exception {
        mockMvc.perform(get("/api/goals")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/goals").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void goalCrudRoundTrip() throws Exception {
        mockMvc.perform(post("/api/goals").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalName\":\"Emergency fund\",\"goalAmount\":5000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mockMvc.perform(put("/api/goals/1").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalName\":\"Emergency fund\",\"goalAmount\":6000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalAmount").value(6000));

        mockMvc.perform(delete("/api/goals/1").header("Authorization", bearer)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/goals/1").header("Authorization", bearer)).andExpect(status().isNotFound());
    }

    @Test
    void loggedInUserCanCreateFund() throws Exception {
        mockMvc.perform(post("/api/funds").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fundGoalName\":\"Emergency fund\",\"fundAmount\":250}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fundId").isNumber());
    }
}
