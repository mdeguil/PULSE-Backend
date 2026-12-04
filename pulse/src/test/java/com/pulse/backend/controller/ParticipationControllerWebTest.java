package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.service.ParticipationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer of /api/v1/me/participations: the user comes from the token, admins are denied. */
@WebMvcTest(controllers = ParticipationController.class)
class ParticipationControllerWebTest {

    private static final String USER_TOKEN = "Bearer user-token";
    private static final String ADMIN_TOKEN = "Bearer admin-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private ParticipationService participationService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
    }

    @Test
    void userSeesOwnParticipations() throws Exception {
        when(participationService.listMine("usr-10027")).thenReturn(List.of(new ParticipationResponse("part-001",
                "chl-001", "Challenge chl-001", LocalDateTime.of(2026, 2, 1, 0, 0), 7800, StatutParticipation.ACTIVE)));

        mockMvc.perform(get("/api/v1/me/participations").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].participationId").value("part-001"))
                .andExpect(jsonPath("$[0].progressValue").value(7800.0))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void userIdInQueryIsIgnored() throws Exception {
        when(participationService.listMine("usr-10027")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/me/participations").param("userId", "usr-10001")
                        .header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void adminIsDenied() throws Exception {
        mockMvc.perform(get("/api/v1/me/participations").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoInteractions(participationService);
    }

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get("/api/v1/me/participations"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(participationService);
    }
}
