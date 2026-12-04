package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.dto.ProgressMetricResponse;
import com.pulse.backend.dto.ProgressResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.enums.TypeMetrique;
import com.pulse.backend.service.ProgressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer of /api/v1/me/progress: the user comes from the token, admins are denied. */
@WebMvcTest(controllers = ProgressController.class)
class ProgressControllerWebTest {

    private static final String USER_TOKEN = "Bearer user-token";
    private static final String ADMIN_TOKEN = "Bearer admin-token";
    private static final String URL = "/api/v1/me/progress";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
    }

    @Test
    void userReadsOwnSummaryWithExplicitEmptyEntries() throws Exception {
        when(progressService.get("usr-10027")).thenReturn(new ProgressResponse(
                List.of(new ProgressMetricResponse(TypeMetrique.STREAK_DAYS, true, "met-002", "Streak", 4.0, "days",
                                LocalDate.of(2026, 2, 9), LocalDate.of(2026, 2, 15)),
                        ProgressMetricResponse.missing(TypeMetrique.HYDRATION_DAYS)),
                List.of(new GoalResponse("goal-001", Categorie.ACTIVITE, "Walk more", 8000, 4500, "steps/day",
                        StatutObjectif.ACTIVE, null, null)),
                List.of()));

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics[0].metricType").value("STREAK_DAYS"))
                .andExpect(jsonPath("$.metrics[0].available").value(true))
                .andExpect(jsonPath("$.metrics[0].value").value(4.0))
                .andExpect(jsonPath("$.metrics[1].metricType").value("HYDRATION_DAYS"))
                .andExpect(jsonPath("$.metrics[1].available").value(false))
                .andExpect(jsonPath("$.metrics[1].value").doesNotExist())
                .andExpect(jsonPath("$.goals[0].goalId").value("goal-001"))
                .andExpect(jsonPath("$.participations").isEmpty());
    }

    @Test
    void userIdInQueryIsIgnored() throws Exception {
        when(progressService.get("usr-10027")).thenReturn(new ProgressResponse(List.of(), List.of(), List.of()));

        mockMvc.perform(get(URL).param("userId", "usr-10001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk());
        verify(progressService).get("usr-10027");
    }

    @Test
    void adminIsDenied() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoInteractions(progressService);
    }

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoInteractions(progressService);
    }
}
