package com.pulse.backend.controller;

import com.pulse.backend.exception.GlobalExceptionHandler;
import com.pulse.backend.service.AuthApiClient;
import com.pulse.backend.service.AuthApiUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The auth proxy keeps the HAC-API-001 error codes even though GlobalExceptionHandler handles the same
 * exceptions for the rest of the API. GlobalExceptionHandler is registered first on purpose: the @Order of
 * AuthApiExceptionHandler must still make it win.
 */
class AuthApiExceptionHandlerTest {

    private final AuthApiClient authApiClient = mock(AuthApiClient.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authApiClient))
                .setControllerAdvice(new GlobalExceptionHandler(), new AuthApiExceptionHandler())
                .build();
    }

    @Test
    void invalidLoginBodyIsAuthBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AUTH_BAD_REQUEST"));
    }

    @Test
    void unreachableAuthServiceIs503() throws Exception {
        when(authApiClient.login(any())).thenThrow(new AuthApiUnavailableException(new RuntimeException("down")));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex.martin@demo.healthaicoach.fr\",\"password\":\"x\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AUTH_SERVICE_UNAVAILABLE"));
    }
}
