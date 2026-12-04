package com.pulse.backend.config;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.controller.AdminContentController;
import com.pulse.backend.controller.AuthController;
import com.pulse.backend.controller.ParticipationController;
import com.pulse.backend.service.AdminContentService;
import com.pulse.backend.service.AuthApiClient;
import com.pulse.backend.service.ParticipationService;
import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springdoc.webmvc.ui.SwaggerConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The OpenAPI document is public, covers PULSE routes only, describes the Bearer scheme, never asks for the user. */
@WebMvcTest(controllers = {AdminContentController.class, AuthController.class, ParticipationController.class})
@Import(OpenApiConfig.class)
@ImportAutoConfiguration({SpringDocConfiguration.class, SpringDocConfigProperties.class,
        SpringDocWebMvcConfiguration.class, SwaggerConfig.class, SwaggerUiConfigProperties.class,
        SwaggerUiOAuthProperties.class})
class OpenApiConfigWebTest {

    private static final String DOCS = "/api/docs/openapi.json";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private AuthApiClient authApiClient;
    @MockitoBean
    private AdminContentService adminContentService;
    @MockitoBean
    private ParticipationService participationService;

    @Test
    void documentIsPublicAndListsTheApi() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("PULSE V1 API"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/contents'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/participations'].get").exists());
    }

    @Test
    void authSimulatorRoutesAreNotDocumented() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/me']").doesNotExist());
    }

    @Test
    void bearerTokenIsRequired() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/participations'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me/participations'].get.responses['403']").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError").exists());
    }

    @Test
    void currentUserIsNotARequestParameter() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/v1/me/participations'].get.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/contents'].post.parameters").doesNotExist());
    }

    @Test
    void swaggerUiIsServedOnApiDocs() throws Exception {
        mockMvc.perform(get("/api/docs"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("swagger-ui")));
    }
}
