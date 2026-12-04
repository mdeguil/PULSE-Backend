package com.pulse.backend.acceptance;

import com.pulse.backend.auth.client.AuthServiceException;
import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.exception.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import java.util.List;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.ALEX_TOKEN;
import static com.pulse.backend.testdata.HacData.LEA_TOKEN;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HAC-REC-001 access control: CT-AUTH-09/10/11, CT-ADM-07 and the isolation cases CT-PREF-06/07, CT-GOAL-05/13,
 * CT-PROG-05. The current user always comes from the Bearer token, never from the request.
 */
class AccessControlAcceptanceWebTest extends AcceptanceWebTestBase {

    private static final String CHALLENGE_BODY = """
            {"title":"Hydratation printemps","category":"HYDRATATION","description":"Boire 2 L par jour",
             "startDate":"2026-04-01","endDate":"2026-04-14","targetValue":2,"unit":"L/jour","status":"UPCOMING"}""";
    private static final String PREFERENCE_BODY = """
            {"userId":"usr-10028","priorityTheme":"SOMMEIL","notifications":true,"reminderFrequency":"QUOTIDIEN",
             "preferredTime":"MATIN","challengeParticipation":true}""";

    @Test
    @DisplayName("CT-AUTH-09 – a private route without token, or with an invalid token, is 401 AUTH_INVALID_TOKEN")
    void missingOrInvalidToken() throws Exception {
        when(authClient.me("invalid-token")).thenThrow(AuthServiceException.invalidToken());

        mockMvc.perform(get("/api/v1/me/goals"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        mockMvc.perform(get("/api/v1/me/goals").header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoServiceCalled();
    }

    @Test
    @DisplayName("CT-AUTH-10 – Léa is identified as FUNCTIONAL_ADMIN, and no token is echoed back")
    void adminIdentity() throws Exception {
        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, LEA_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Léa Bernard"))
                .andExpect(jsonPath("$.role").value("FUNCTIONAL_ADMIN"))
                .andExpect(content().string(not(containsString("lea-token"))));
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"GET, /api/v1/admin/challenges", "GET, /api/v1/admin/challenges/chl-001",
            "POST, /api/v1/admin/challenges", "PUT, /api/v1/admin/challenges/chl-006",
            "GET, /api/v1/admin/contents", "POST, /api/v1/admin/contents"})
    @DisplayName("CT-AUTH-11 / REC-12 – Alex (USER) is refused on administration routes, nothing is created")
    void userOnAdministration(String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url).header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(CHALLENGE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoServiceCalled();
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"GET, /api/v1/me/goals", "GET, /api/v1/me/goals/goal-001", "GET, /api/v1/me/preferences",
            "GET, /api/v1/me/metrics", "GET, /api/v1/me/progress", "GET, /api/v1/me/participations",
            "GET, /api/v1/challenges",
            "POST, /api/v1/challenges/chl-005/join"})
    @DisplayName("CT-ADM-07 – Léa (FUNCTIONAL_ADMIN) never reaches personal data")
    void adminOnPersonalData(String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url).header(HttpHeaders.AUTHORIZATION, LEA_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoServiceCalled();
    }

    @Test
    @DisplayName("CT-PREF-06 – a userId of Samira in the body is ignored: Alex's own preferences are updated")
    void preferencesOfAnotherUserCannotBeUpdated() throws Exception {
        mockMvc.perform(put("/api/v1/me/preferences").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(PREFERENCE_BODY))
                .andExpect(status().isOk());
        verify(preferenceService).update(eq(ALEX_ID), any());
    }

    @Test
    @DisplayName("CT-PREF-07 – asking for Thomas Roy's preferences returns Alex's own")
    void preferencesOfAnotherUserCannotBeRead() throws Exception {
        mockMvc.perform(get("/api/v1/me/preferences").param("userId", "usr-10029")
                        .header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isOk());
        verify(preferenceService).get(ALEX_ID);
    }

    @Test
    @DisplayName("CT-GOAL-05 – a goal created with Samira's userId in the body belongs to Alex")
    void goalCreatedForAnotherUser() throws Exception {
        mockMvc.perform(post("/api/v1/me/goals").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"userId":"usr-10028","category":"ACTIVITE","label":"Faire 30 minutes d'activité",
                                 "targetValue":30,"unit":"min/jour"}"""))
                .andExpect(status().isCreated());
        verify(goalService).create(eq(ALEX_ID), any());
    }

    @Test
    @DisplayName("CT-GOAL-13 – goal-003 of Samira is a 404 for Alex, with the {code, message} format")
    void goalOfAnotherUser() throws Exception {
        when(goalService.get(ALEX_ID, "goal-003")).thenThrow(ApiException.notFound("Goal not found"));

        mockMvc.perform(get("/api/v1/me/goals/goal-003").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Goal not found"));
    }

    @Test
    @DisplayName("CT-PROG-05 – asking for Samira's summary only reads Alex's")
    void summaryOfAnotherUser() throws Exception {
        mockMvc.perform(get("/api/v1/me/progress").param("userId", "usr-10028")
                        .header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isOk());
        verify(progressService).get(ALEX_ID);
        verifyNoMoreInteractions(progressService);
    }

    @Test
    @DisplayName("CT-PROG-05 – asking for Samira's indicators only reads Alex's")
    void indicatorsOfAnotherUser() throws Exception {
        when(metricService.list(ALEX_ID)).thenReturn(List.<MetricResponse>of());

        mockMvc.perform(get("/api/v1/me/metrics").param("userId", "usr-10028")
                        .header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isOk());
        verify(metricService).list(ALEX_ID);
        verifyNoMoreInteractions(metricService);
    }
}
