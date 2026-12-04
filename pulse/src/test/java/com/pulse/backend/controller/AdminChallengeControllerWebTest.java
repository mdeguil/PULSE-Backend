package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.AdminChallengeRequest;
import com.pulse.backend.dto.AdminChallengeResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.service.AdminChallengeService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Valid answers of /api/v1/admin/challenges (list, detail, create, update) for a functional admin. */
@WebMvcTest(controllers = AdminChallengeController.class)
class AdminChallengeControllerWebTest {

    private static final String ADMIN_TOKEN = "Bearer admin-token";
    private static final String VALID_BODY = """
            {"title":"10 000 steps","category":"ACTIVITE","description":"Walk every day",
             "startDate":"2026-02-01","endDate":"2026-02-28","targetValue":10000,"unit":"steps","status":"OPEN"}""";
    private static final AdminChallengeResponse CHL_001 = new AdminChallengeResponse("chl-001", "10 000 steps",
            Categorie.ACTIVITE, "Walk every day", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28),
            10000, "steps", StatutDefi.OPEN, "adm-10001");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private AdminChallengeService adminChallengeService;

    @BeforeEach
    void setUp() {
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
    }

    @Test
    void listReturns200() throws Exception {
        when(adminChallengeService.list()).thenReturn(List.of(CHL_001));

        mockMvc.perform(get("/api/v1/admin/challenges").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].challengeId").value("chl-001"))
                .andExpect(jsonPath("$[0].createdBy").value("adm-10001"));
    }

    @Test
    void detailReturns200() throws Exception {
        when(adminChallengeService.get("chl-001")).thenReturn(CHL_001);

        mockMvc.perform(get("/api/v1/admin/challenges/chl-001").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("10 000 steps"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void createReturns201() throws Exception {
        when(adminChallengeService.create(eq("adm-10001"), any(AdminChallengeRequest.class))).thenReturn(CHL_001);

        mockMvc.perform(post("/api/v1/admin/challenges").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.challengeId").value("chl-001"))
                .andExpect(jsonPath("$.targetValue").value(10000.0));
    }

    @Test
    void updateReturns200() throws Exception {
        when(adminChallengeService.update(eq("chl-001"), any(AdminChallengeRequest.class))).thenReturn(CHL_001);

        mockMvc.perform(put("/api/v1/admin/challenges/chl-001").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").value("chl-001"))
                .andExpect(jsonPath("$.unit").value("steps"));
    }
}
