package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.dto.LoginRequest;
import com.pulse.backend.service.AuthApiClient;
import com.pulse.backend.service.GoalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * /api/v1/auth/** only relays to the auth service, with the real web configuration (interceptor included):
 * login must be reachable without a token, while every other /api/v1 route still requires one.
 */
@WebMvcTest(controllers = {AuthController.class, GoalController.class})
class AuthRelayWebTest {

    private static final String LOGIN_BODY = """
            {"email":"alex.martin@demo.healthaicoach.fr","password":"x"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthApiClient authApiClient;
    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private GoalService goalService;

    @Test
    void loginIsReachableWithoutTokenAndRelaysTheAuthServiceAnswer() throws Exception {
        byte[] answer = "{\"userId\":\"usr-10027\",\"accessToken\":\"t\"}".getBytes(StandardCharsets.UTF_8);
        when(authApiClient.login(any(LoginRequest.class)))
                .thenReturn(ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(answer));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andExpect(content().bytes(answer));
        verifyNoInteractions(authClient);
    }

    @Test
    void authMeRelaysTheBearerTokenToTheAuthService() throws Exception {
        byte[] answer = "{\"userId\":\"usr-10027\"}".getBytes(StandardCharsets.UTF_8);
        when(authApiClient.currentUser("Bearer demo-token"))
                .thenReturn(ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(answer));

        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer demo-token"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(answer));
        verify(authApiClient).currentUser("Bearer demo-token");
        verifyNoInteractions(authClient);
    }

    @Test
    void otherRoutesStillRequireAToken() throws Exception {
        mockMvc.perform(get("/api/v1/me/goals"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoInteractions(goalService);
        verify(authClient, org.mockito.Mockito.never()).me(anyString());
    }
}
