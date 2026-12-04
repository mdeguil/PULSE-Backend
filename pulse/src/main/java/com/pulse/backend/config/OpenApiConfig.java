package com.pulse.backend.config;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.exception.ApiError;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * OpenAPI document of the PULSE API, served with Swagger UI on {@code /api/docs}.
 * Only PULSE's own routes are documented: the auth routes belong to the simulator (HAC-API-001, docs/auth-simulator.md).
 * Every documented route needs the Bearer token issued by the auth service (RG-AUTH-01).
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";
    private static final String ERROR_SCHEMA = "#/components/schemas/ApiError";

    static {
        // Resolved from the token by CurrentUserArgumentResolver: never a request parameter.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(AuthenticatedUser.class);
    }

    @Bean
    OpenAPI pulseOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PULSE V1 API")
                        .version("v1")
                        .description("HealthAI Coach – Coach & Challenges. Personal data is under /api/v1/me and "
                                + "always belongs to the user of the token; /api/v1/admin is FUNCTIONAL_ADMIN only. "
                                + "Errors use the { code, message } format."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .description("accessToken returned by the auth service login (HAC-API-001)")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Every route documents the 401 / 403 errors of AuthInterceptor with the ApiError body. */
    @Bean
    OpenApiCustomizer pulseOpenApiCustomizer() {
        return openApi -> {
            Map<String, Schema> errorSchemas = ModelConverters.getInstance().readAll(ApiError.class);
            errorSchemas.forEach(openApi.getComponents()::addSchemas);
            if (openApi.getPaths() == null) {
                return; // no route matched springdoc.paths-to-match
            }
            openApi.getPaths().values().forEach(item -> item.readOperations().forEach(operation -> {
                operation.getResponses().putIfAbsent("401", error("Missing, invalid or expired token"));
                operation.getResponses().putIfAbsent("403", error("Role not allowed for this route"));
            }));
        };
    }

    private static ApiResponse error(String description) {
        return new ApiResponse().description(description).content(new Content().addMediaType(
                org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                new MediaType().schema(new Schema<>().$ref(ERROR_SCHEMA))));
    }
}
