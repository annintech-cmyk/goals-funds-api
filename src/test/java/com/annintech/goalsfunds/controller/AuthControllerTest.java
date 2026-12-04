package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.dto.UserRequest;
import com.annintech.goalsfunds.dto.UserResponse;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import com.annintech.goalsfunds.security.SecurityConfig;
import com.annintech.goalsfunds.security.TokenService;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, TokenService.class})   // real JWT signing with the test secret
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void registerReturns201() throws Exception {
        when(userService.register(any(UserRequest.class)))
                .thenReturn(new UserResponse(1L, "ann@example.com", "Ann", "User registered"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ann@example.com\",\"name\":\"Ann\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ann@example.com"));
    }

    @Test
    void registerRejectsBadEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"name\":\"Ann\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginUnknownUserReturns404() throws Exception {
        when(userService.login(any(UserRequest.class)))
                .thenThrow(new ResourceNotFoundException("No user with that email and name"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@example.com\",\"name\":\"X\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginReturnsJwtWithoutNeedingAToken() throws Exception {
        when(userService.login(any(UserRequest.class)))
                .thenReturn(new UserResponse(1L, "ann@example.com", "Ann", "Login successful"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ann@example.com\",\"name\":\"Ann\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }
}
