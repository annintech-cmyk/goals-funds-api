package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.dto.GoalResponse;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.service.GoalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import com.annintech.goalsfunds.security.SecurityConfig;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer test: only GoalController is loaded, the service is mocked,
 * and MockMvc sends fake HTTP requests (no real server is started).
 */
@WebMvcTest(GoalController.class)
@Import(SecurityConfig.class)   // use our real security rules, not Spring Boot's defaults
@WithMockUser                   // every test runs as a logged-in user unless it says otherwise
class GoalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GoalService goalService;

    @Test
    void postCreatesGoal() throws Exception {
        when(goalService.create(any(GoalRequest.class)))
                .thenReturn(new GoalResponse(1L, "Laptop", new BigDecimal("1500.00")));

        mockMvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalName\":\"Laptop\",\"goalAmount\":1500.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.goalName").value("Laptop"));
    }

    @Test
    void postRejectsInvalidBody() throws Exception {
        mockMvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalName\":\"\",\"goalAmount\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.goalName").exists())
                .andExpect(jsonPath("$.fields.goalAmount").exists());
    }

    @Test
    void getReturnsAllGoals() throws Exception {
        when(goalService.findAll()).thenReturn(List.of(
                new GoalResponse(1L, "Laptop", new BigDecimal("1500")),
                new GoalResponse(2L, "Trip", new BigDecimal("3000"))));

        mockMvc.perform(get("/api/goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getUnknownGoalReturns404() throws Exception {
        when(goalService.findById(99L)).thenThrow(new ResourceNotFoundException("Goal 99 not found"));

        mockMvc.perform(get("/api/goals/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Goal 99 not found"));
    }

    @Test
    void putUpdatesGoal() throws Exception {
        when(goalService.update(eq(1L), any(GoalRequest.class)))
                .thenReturn(new GoalResponse(1L, "Gaming laptop", new BigDecimal("2000")));

        mockMvc.perform(put("/api/goals/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalName\":\"Gaming laptop\",\"goalAmount\":2000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalName").value("Gaming laptop"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/goals/1")).andExpect(status().isNoContent());
        verify(goalService).delete(1L);
    }

    @Test
    void deleteUnknownGoalReturns404() throws Exception {
        doThrow(new ResourceNotFoundException("Goal 7 not found")).when(goalService).delete(7L);
        mockMvc.perform(delete("/api/goals/7")).andExpect(status().isNotFound());
    }

    @Test
    @WithAnonymousUser
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/goals")).andExpect(status().isUnauthorized());
    }
}
