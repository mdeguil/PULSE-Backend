package com.pulse.backend.acceptance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.pulse.backend.testdata.HacData.ALEX_TOKEN;
import static com.pulse.backend.testdata.HacData.LEA_TOKEN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HAC-REC-001 input checks sent straight to the API (ACC-SEC-03): CT-PREF-05, CT-GOAL-03/04/08, CT-ADM-03/04.
 * Every invalid request is a 400 VALIDATION_ERROR and never reaches a service.
 */
class ValidationAcceptanceWebTest extends AcceptanceWebTestBase {

    private static final String PREFERENCES = """
            {"priorityTheme":"SOMMEIL","notifications":true,"reminderFrequency":"QUOTIDIEN","preferredTime":"MATIN",
             "challengeParticipation":true}""";
    private static final String GOAL = """
            {"category":"ACTIVITE","label":"Faire 30 minutes d'activité","targetValue":30,"unit":"min/jour"}""";
    private static final String CHALLENGE = """
            {"title":"Hydratation printemps","category":"HYDRATATION","description":"Boire 2 L par jour",
             "startDate":"2026-04-01","endDate":"2026-04-14","targetValue":2,"unit":"L/jour","status":"UPCOMING"}""";

    @ParameterizedTest(name = "{0}")
    @CsvSource({"'\"SOMMEIL\"', '\"SPORT\"'", "'\"QUOTIDIEN\"', '\"MENSUEL\"'", "'\"MATIN\"', '\"NUIT\"'"})
    @DisplayName("CT-PREF-05 – a theme, frequency or moment outside the rules is refused")
    void preferenceOutsideRules(String valid, String invalid) throws Exception {
        expectRejected(put("/api/v1/me/preferences"), ALEX_TOKEN, PREFERENCES.replace(valid, invalid));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"'\"Faire 30 minutes d''activité\"', '\"\"'", "'\"min/jour\"', '\"  \"'",
            "'\"ACTIVITE\"', 'null'"})
    @DisplayName("CT-GOAL-03 – an empty label, unit or category is refused")
    void goalMissingField(String valid, String invalid) throws Exception {
        expectRejected(post("/api/v1/me/goals"), ALEX_TOKEN, GOAL.replace(valid, invalid));
    }

    @ParameterizedTest(name = "targetValue = {0}")
    @ValueSource(strings = {"0", "-5", "\"abc\"", "null", "\"\""})
    @DisplayName("CT-GOAL-04 – a target of 0, -5, 'abc' or empty is refused")
    void goalInvalidTarget(String target) throws Exception {
        expectRejected(post("/api/v1/me/goals"), ALEX_TOKEN, GOAL.replace("\"targetValue\":30",
                "\"targetValue\":" + target));
    }

    @Test
    @DisplayName("CT-GOAL-08 – a negative progress (-100) is refused")
    void negativeProgress() throws Exception {
        expectRejected(put("/api/v1/me/goals/goal-001/progress"), ALEX_TOKEN, "{\"currentValue\":-100}");
    }

    @ParameterizedTest(name = "without {0}")
    @ValueSource(strings = {"title", "category", "description", "startDate", "endDate", "targetValue", "unit",
            "status"})
    @DisplayName("CT-ADM-03 – a challenge without one of its required fields is refused, the field is named")
    void challengeMissingField(String field) throws Exception {
        String body = CHALLENGE.replaceFirst("\"" + field + "\":(\"[^\"]*\"|[0-9.]+)", "\"" + field + "\":null");

        expectRejected(post("/api/v1/admin/challenges"), LEA_TOKEN, body)
                .andExpect(jsonPath("$.fields[0].field").value(field));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"'\"targetValue\":2', '\"targetValue\":0'", "'\"targetValue\":2', '\"targetValue\":-1'",
            "'\"HYDRATATION\"', '\"SPORT\"'", "'\"UPCOMING\"', '\"ARCHIVED\"'"})
    @DisplayName("CT-ADM-04 – a target <= 0, or a category or status outside the list, is refused")
    void challengeInconsistentValue(String valid, String invalid) throws Exception {
        expectRejected(post("/api/v1/admin/challenges"), LEA_TOKEN, CHALLENGE.replace(valid, invalid));
    }

    private ResultActions expectRejected(MockHttpServletRequestBuilder request, String token, String body)
            throws Exception {
        ResultActions result = mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoServiceCalled();
        return result;
    }
}
