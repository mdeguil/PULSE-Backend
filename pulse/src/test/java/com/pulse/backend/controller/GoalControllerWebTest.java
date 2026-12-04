package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.service.GoalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer of /api/v1/me/goals: the user comes from the token, admins are denied, input is validated. */
@WebMvcTest(controllers = GoalController.class)
class GoalControllerWebTest {

    private static final String USER_TOKEN = "Bearer user-token";
    private static final String ADMIN_TOKEN = "Bearer admin-token";
    private static final String URL = "/api/v1/me/goals";
    private static final String VALID_BODY = """
            {"category":"ACTIVITE","label":"Walk more","targetValue":8000,"unit":"steps/day",
             "startDate":"2026-03-01","endDate":"2026-04-01"}""";
    private static final GoalResponse GOAL = new GoalResponse("goal-001", Categorie.ACTIVITE, "Walk more",
            8000, 0, "steps/day", StatutObjectif.ACTIVE, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private GoalService goalService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
    }

    @Test
    void userListsOwnGoals() throws Exception {
        when(goalService.list("usr-10027")).thenReturn(List.of(GOAL));

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].goalId").value("goal-001"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].targetValue").value(8000.0));
    }

    @Test
    void userIdInQueryIsIgnored() throws Exception {
        when(goalService.list("usr-10027")).thenReturn(List.of());

        mockMvc.perform(get(URL).param("userId", "usr-10001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        verify(goalService).list("usr-10027");
    }

    @Test
    void userCreatesGoalForTheTokenUser() throws Exception {
        when(goalService.create(eq("usr-10027"), any())).thenReturn(GOAL);

        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalId").value("goal-001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(goalService).create(eq("usr-10027"), any());
    }

    @Test
    void invalidGoalIsRejected() throws Exception {
        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("8000", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("Walk more", "  ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("ACTIVITE", "INCONNU")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(goalService);
    }

    @Test
    void userReadsOneGoal() throws Exception {
        when(goalService.get("usr-10027", "goal-001")).thenReturn(GOAL);

        mockMvc.perform(get(URL + "/goal-001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("Walk more"));
    }

    @Test
    void goalOfAnotherUserIs404() throws Exception {
        when(goalService.get("usr-10027", "goal-003")).thenThrow(ApiException.notFound("Goal not found"));

        mockMvc.perform(get(URL + "/goal-003").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void userUpdatesGoal() throws Exception {
        when(goalService.update(eq("usr-10027"), eq("goal-001"), any())).thenReturn(GOAL);

        mockMvc.perform(put(URL + "/goal-001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalId").value("goal-001"));
    }

    @Test
    void closedGoalCannotBeUpdated() throws Exception {
        when(goalService.update(eq("usr-10027"), eq("goal-006"), any())).thenThrow(
                ApiException.conflict("GOAL_NOT_MODIFIABLE", "Only an active goal can be modified"));

        mockMvc.perform(put(URL + "/goal-006").header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GOAL_NOT_MODIFIABLE"));
    }

    @Test
    void userUpdatesProgressAndNegativeValueIsRejected() throws Exception {
        when(goalService.updateProgress(eq("usr-10027"), eq("goal-001"), any())).thenReturn(GOAL);

        mockMvc.perform(put(URL + "/goal-001/progress").header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"currentValue\":4500}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(URL + "/goal-001/progress").header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"currentValue\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void userSuspendsAndClosesGoal() throws Exception {
        when(goalService.suspend("usr-10027", "goal-001")).thenReturn(new GoalResponse("goal-001",
                Categorie.ACTIVITE, "Walk more", 8000, 0, "steps/day", StatutObjectif.SUSPENDED, null, null));
        when(goalService.close("usr-10027", "goal-001")).thenReturn(new GoalResponse("goal-001",
                Categorie.ACTIVITE, "Walk more", 8000, 0, "steps/day", StatutObjectif.CLOSED, null, null));

        mockMvc.perform(post(URL + "/goal-001/suspend").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mockMvc.perform(post(URL + "/goal-001/close").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void invalidTransitionIs409() throws Exception {
        when(goalService.suspend("usr-10027", "goal-004")).thenThrow(
                ApiException.conflict("INVALID_STATUS_TRANSITION", "A goal cannot go from SUSPENDED to SUSPENDED"));

        mockMvc.perform(post(URL + "/goal-004/suspend").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void adminIsDenied() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(goalService);
    }

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoInteractions(goalService);
    }
}
