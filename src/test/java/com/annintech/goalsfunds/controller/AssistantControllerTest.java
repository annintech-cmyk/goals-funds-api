package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.ai.AssistantService;
import com.annintech.goalsfunds.dto.AskResponse;
import com.annintech.goalsfunds.exception.AssistantUnavailableException;
import com.annintech.goalsfunds.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer test of POST /api/ai/ask: the AssistantService (and so Ollama) is mocked. */
@WebMvcTest(AssistantController.class)
@Import(SecurityConfig.class)
@WithMockUser
class AssistantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AssistantService assistantService;

    @Test
    void askReturnsAnswerAndToolsUsed() throws Exception {
        when(assistantService.ask("Which goal is the highest?"))
                .thenReturn(new AskResponse("Trip, 3000.00", List.of("getHighestGoal")));

        mockMvc.perform(post("/api/ai/ask").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Which goal is the highest?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Trip, 3000.00"))
                .andExpect(jsonPath("$.toolsUsed[0]").value("getHighestGoal"));
    }

    @Test
    void blankQuestionIs400() throws Exception {
        mockMvc.perform(post("/api/ai/ask").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.question").exists());
    }

    @Test
    void ollamaDownIs503() throws Exception {
        when(assistantService.ask("hi"))
                .thenThrow(new AssistantUnavailableException("The AI model could not answer", null));

        mockMvc.perform(post("/api/ai/ask").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"hi\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("The AI model could not answer"));
    }

    @Test
    @WithAnonymousUser
    void askWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/ai/ask").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"hi\"}"))
                .andExpect(status().isUnauthorized());
    }
}
