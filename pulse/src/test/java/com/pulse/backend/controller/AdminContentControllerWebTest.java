package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.AdminContentResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.TypeContenu;
import com.pulse.backend.service.AdminContentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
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

/** Web layer of /api/v1/admin/contents: role check, validation and response body (no database). */
@WebMvcTest(controllers = AdminContentController.class)
class AdminContentControllerWebTest {

    private static final String ADMIN_TOKEN = "Bearer admin-token";
    private static final String USER_TOKEN = "Bearer user-token";
    private static final String VALID_BODY = """
            {"title":"Préparer une marche active","type":"CONSEIL","category":"ACTIVITE","status":"PUBLISHED"}""";
    private static final LocalDateTime DATE = LocalDateTime.of(2026, 1, 10, 8, 0);
    private static final AdminContentResponse CNT_005 = new AdminContentResponse("cnt-005",
            "Préparer une marche active", TypeContenu.CONSEIL, Categorie.ACTIVITE, StatutContenu.PUBLISHED,
            DATE, DATE, "adm-10001");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private AdminContentService adminContentService;

    @BeforeEach
    void setUp() {
        when(authClient.me("admin-token")).thenReturn(new AuthenticatedUser("adm-10001",
                "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN));
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
    }

    @Test
    void adminListsContents() throws Exception {
        when(adminContentService.list()).thenReturn(List.of(CNT_005));

        mockMvc.perform(get("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contentId").value("cnt-005"))
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"));
    }

    @Test
    void adminCreatesContentAsAuthor() throws Exception {
        when(adminContentService.create(eq("adm-10001"), any())).thenReturn(CNT_005);

        mockMvc.perform(post("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").value("adm-10001"));
        verify(adminContentService).create(eq("adm-10001"), any());
    }

    @Test
    void adminUpdatesContent() throws Exception {
        when(adminContentService.update(eq("cnt-005"), any())).thenReturn(CNT_005);

        mockMvc.perform(put("/api/v1/admin/contents/cnt-005").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void userIsDenied() throws Exception {
        mockMvc.perform(get("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, USER_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mockMvc.perform(post("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(adminContentService);
    }

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/contents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
        verifyNoInteractions(adminContentService);
    }

    @Test
    void blankTitleAndUnknownTypeAreRejected() throws Exception {
        mockMvc.perform(post("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("Préparer une marche active", "  ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(post("/api/v1/admin/contents").header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY.replace("CONSEIL", "VIDEO")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(adminContentService);
    }
}
