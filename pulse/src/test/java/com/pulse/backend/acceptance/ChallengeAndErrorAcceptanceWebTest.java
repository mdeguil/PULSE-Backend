package com.pulse.backend.acceptance;

import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.service.ChallengeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.ALEX_TOKEN;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HAC-REC-001 CT-CHAL-04/05/06/09 over HTTP, and CT-SEC-02 controlled error messages. */
class ChallengeAndErrorAcceptanceWebTest extends AcceptanceWebTestBase {

    private static final ParticipationResponse ACTIVE = new ParticipationResponse("part-011", "chl-005",
            "5 fruits et légumes", LocalDateTime.of(2026, 2, 16, 8, 0), 0, StatutParticipation.ACTIVE);

    @Test
    @DisplayName("CT-CHAL-04 – joining OPEN chl-005 is 201 with an ACTIVE participation")
    void join() throws Exception {
        when(challengeService.join(ALEX_ID, "chl-005")).thenReturn(new ChallengeService.JoinResult(ACTIVE, true));

        mockMvc.perform(post("/api/v1/challenges/chl-005/join").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.challengeId").value("chl-005"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("CT-CHAL-05 – joining again is idempotent: 200 with the same participation")
    void joinTwice() throws Exception {
        when(challengeService.join(ALEX_ID, "chl-005")).thenReturn(new ChallengeService.JoinResult(ACTIVE, false));

        mockMvc.perform(post("/api/v1/challenges/chl-005/join").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participationId").value("part-011"));
    }

    @Test
    @DisplayName("CT-CHAL-06 – joining CLOSED chl-004 is 409 CHALLENGE_NOT_JOINABLE with a clear message")
    void joinClosed() throws Exception {
        when(challengeService.join(ALEX_ID, "chl-004")).thenThrow(
                ApiException.conflict("CHALLENGE_NOT_JOINABLE", "Only an open challenge can be joined"));

        mockMvc.perform(post("/api/v1/challenges/chl-004/join").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHALLENGE_NOT_JOINABLE"))
                .andExpect(jsonPath("$.message").value("Only an open challenge can be joined"));
    }

    @Test
    @DisplayName("CT-CHAL-09 – leaving returns the participation as LEFT")
    void leave() throws Exception {
        when(challengeService.leave(ALEX_ID, "chl-005")).thenReturn(new ParticipationResponse("part-011",
                "chl-005", "5 fruits et légumes", ACTIVE.joinedAt(), 0, StatutParticipation.LEFT));

        mockMvc.perform(post("/api/v1/challenges/chl-005/leave").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LEFT"));
    }

    @Test
    @DisplayName("CT-SEC-02 – an unknown URL is a 404 in the {code, message} format")
    void unknownUrl() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    @DisplayName("CT-SEC-02 – a malformed JSON body is a 400 without parser details")
    void malformedRequest() throws Exception {
        mockMvc.perform(put("/api/v1/me/preferences").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"priorityTheme\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(content().string(allOf(not(containsString("Exception")), not(containsString("line:")))));
    }

    @Test
    @DisplayName("CT-SEC-02 – a server error is a generic 500: no stack trace, path or configuration")
    void serverError() throws Exception {
        when(goalService.list(ALEX_ID)).thenThrow(new IllegalStateException(
                "jdbc:postgresql://db.internal:5432/pulse password=secret at /opt/app/config"));

        mockMvc.perform(get("/api/v1/me/goals").header(HttpHeaders.AUTHORIZATION, ALEX_TOKEN))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(allOf(not(containsString("jdbc")), not(containsString("secret")),
                        not(containsString("/opt/app")), not(containsString("IllegalStateException")),
                        not(containsString("at com.pulse")))));
    }
}
