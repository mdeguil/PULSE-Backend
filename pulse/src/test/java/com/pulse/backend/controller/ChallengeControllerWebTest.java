package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.ChallengeResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.service.ChallengeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Valid answers of /api/v1/challenges (list, detail, join, leave); the user comes from the token. */
@WebMvcTest(controllers = ChallengeController.class)
class ChallengeControllerWebTest {

    private static final String USER_TOKEN = "Bearer user-token";
    private static final ChallengeResponse CHL_001 = new ChallengeResponse("chl-001", "10 000 steps",
            Categorie.ACTIVITE, "Walk every day", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28),
            10000, "steps", StatutDefi.OPEN, false, true, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private ChallengeService challengeService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
    }

    @Test
    void listReturns200() throws Exception {
        when(challengeService.list("usr-10027")).thenReturn(List.of(CHL_001));

        mockMvc.perform(get("/api/v1/challenges").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].challengeId").value("chl-001"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].joinable").value(true));
    }

    @Test
    void detailReturns200() throws Exception {
        when(challengeService.get("usr-10027", "chl-001")).thenReturn(CHL_001);

        mockMvc.perform(get("/api/v1/challenges/chl-001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").value("chl-001"))
                .andExpect(jsonPath("$.title").value("10 000 steps"))
                .andExpect(jsonPath("$.joined").value(false));
    }

    @Test
    void joinCreatesParticipationAndReturns201() throws Exception {
        when(challengeService.join("usr-10027", "chl-001")).thenReturn(new ChallengeService.JoinResult(
                participation(StatutParticipation.ACTIVE), true));

        mockMvc.perform(post("/api/v1/challenges/chl-001/join").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.challengeId").value("chl-001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void joinAgainReturns200() throws Exception {
        when(challengeService.join("usr-10027", "chl-001")).thenReturn(new ChallengeService.JoinResult(
                participation(StatutParticipation.ACTIVE), false));

        mockMvc.perform(post("/api/v1/challenges/chl-001/join").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void leaveReturns200() throws Exception {
        when(challengeService.leave("usr-10027", "chl-001")).thenReturn(participation(StatutParticipation.LEFT));

        mockMvc.perform(post("/api/v1/challenges/chl-001/leave").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LEFT"));
    }

    private static ParticipationResponse participation(StatutParticipation status) {
        return new ParticipationResponse("part-001", "chl-001", "10 000 steps",
                LocalDateTime.of(2026, 2, 1, 8, 0), 0, status);
    }
}
