package com.pulse.backend.security;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthServiceException;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.controller.AdminChallengeController;
import com.pulse.backend.controller.GoalController;
import com.pulse.backend.service.AdminChallengeService;
import com.pulse.backend.service.GoalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer: bearer token, role checks, uniform error body and CORS (no database). */
@WebMvcTest(controllers = {GoalController.class, AdminChallengeController.class})
class AuthInterceptorWebTest {

    private static final AuthenticatedUser USER =
            new AuthenticatedUser("usr-10027", "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private GoalService goalService;
    @MockitoBean
    private AdminChallengeService adminChallengeService;

    @Test
    void missingTokenIs401WithoutCallingTheAuthService() throws Exception {
        mockMvc.perform(get("/api/v1/me/goals"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verify(authClient, never()).me(anyString());
    }

    @Test
    void validTokenUsesTheUserIdFromTheAuthService() throws Exception {
        when(authClient.me("demo-token")).thenReturn(USER);
        when(goalService.list("usr-10027")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/me/goals").param("userId", "usr-10028")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer demo-token"))
                .andExpect(status().isOk());
        verify(goalService).list("usr-10027");
    }

    @Test
    void userOnAdminEndpointIs403() throws Exception {
        when(authClient.me("demo-token")).thenReturn(USER);

        mockMvc.perform(get("/api/v1/admin/challenges").header(HttpHeaders.AUTHORIZATION, "Bearer demo-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void unavailableAuthServiceIs503() throws Exception {
        when(authClient.me("demo-token")).thenThrow(AuthServiceException.unavailable());

        mockMvc.perform(get("/api/v1/me/goals").header(HttpHeaders.AUTHORIZATION, "Bearer demo-token"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AUTH_SERVICE_UNAVAILABLE"));
    }

    @Test
    void invalidBodyIs400WithFieldErrors() throws Exception {
        when(authClient.me("demo-token")).thenReturn(USER);

        mockMvc.perform(post("/api/v1/me/goals").header(HttpHeaders.AUTHORIZATION, "Bearer demo-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"ACTIVITE\",\"label\":\"Walk\",\"targetValue\":-1,\"unit\":\"km\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[0].field").value("targetValue"));
    }

    @Test
    void corsPreflightFromTheFrontIsAllowedWithoutToken() throws Exception {
        mockMvc.perform(options("/api/v1/me/goals")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
        verify(authClient, never()).me(anyString());
    }
}
