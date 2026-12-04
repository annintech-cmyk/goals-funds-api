package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.service.FundService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FundController.class)
@Import(SecurityConfig.class)   // use our real security rules, not Spring Boot's defaults
@WithMockUser                   // every test runs as a logged-in user unless it says otherwise
class FundControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FundService fundService;

    @Test
    void postCreatesFund() throws Exception {
        when(fundService.create(any(FundRequest.class)))
                .thenReturn(new FundResponse(1L, "Laptop", new BigDecimal("200.00")));

        mockMvc.perform(post("/api/funds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fundGoalName\":\"Laptop\",\"fundAmount\":200.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fundId").value(1))
                .andExpect(jsonPath("$.fundGoalName").value("Laptop"));
    }

    @Test
    void getOneFund() throws Exception {
        when(fundService.findById(1L)).thenReturn(new FundResponse(1L, "Laptop", new BigDecimal("200")));

        mockMvc.perform(get("/api/funds/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundAmount").value(200));
    }

    @Test
    void putUpdatesFund() throws Exception {
        when(fundService.update(eq(1L), any(FundRequest.class)))
                .thenReturn(new FundResponse(1L, "Trip", new BigDecimal("350")));

        mockMvc.perform(put("/api/funds/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fundGoalName\":\"Trip\",\"fundAmount\":350}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundGoalName").value("Trip"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/funds/1")).andExpect(status().isNoContent());
        verify(fundService).delete(1L);
    }

    @Test
    @WithAnonymousUser
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/funds")).andExpect(status().isUnauthorized());
    }
}
