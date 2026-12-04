package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.service.PreferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer of /api/v1/me/preferences: the user comes from the token, admins are denied, input is validated. */
@WebMvcTest(controllers = PreferenceController.class)
class PreferenceControllerWebTest {

    private static final String USER_TOKEN = "Bearer user-token";
    private static final String ADMIN_TOKEN = "Bearer admin-token";
    private static final String URL = "/api/v1/me/preferences";
    private static final String VALID_BODY = """
            {"priorityTheme":"SOMMEIL","notifications":true,"reminderFrequency":"HEBDOMADAIRE",
             "preferredTime":"SOIR","challengeParticipation":true}""";
    private static final PreferenceResponse RESPONSE = new PreferenceResponse(Categorie.SOMMEIL, true,
            FrequenceRappel.HEBDOMADAIRE, MomentPrefere.SOIR, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private PreferenceService preferenceService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
    }

    @Test
    void userReadsOwnPreferences() throws Exception {
        when(preferenceService.get("usr-10027")).thenReturn(RESPONSE);

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorityTheme").value("SOMMEIL"))
                .andExpect(jsonPath("$.notifications").value(true))
                .andExpect(jsonPath("$.reminderFrequency").value("HEBDOMADAIRE"))
                .andExpect(jsonPath("$.preferredTime").value("SOIR"))
                .andExpect(jsonPath("$.challengeParticipation").value(true));
    }

    @Test
    void userIdInQueryIsIgnored() throws Exception {
        when(preferenceService.get("usr-10027")).thenReturn(RESPONSE);

        mockMvc.perform(get(URL).param("userId", "usr-10001").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isOk());
        verify(preferenceService).get("usr-10027");
    }

    @Test
    void readWithoutStoredPreferencesIs404() throws Exception {
        when(preferenceService.get("usr-10027")).thenThrow(ApiException.notFound("No preferences defined yet"));

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void userUpdatesOwnPreferences() throws Exception {
        when(preferenceService.update(eq("usr-10027"), any())).thenReturn(RESPONSE);

        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorityTheme").value("SOMMEIL"));
        verify(preferenceService).update(eq("usr-10027"), any());
    }

    @Test
    void unknownEnumValuesAndMissingFieldsAreRejected() throws Exception {
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("SOMMEIL", "INCONNU")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("\"preferredTime\":\"SOIR\",", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(preferenceService);
    }

    @Test
    void adminIsDenied() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(preferenceService);
    }

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoInteractions(preferenceService);
    }
}
