package com.pulse.backend.auth.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The only place where PULSE calls the auth service (ACC-QUAL-02).
 * Every response is validated before use (ACC-SEC-05/06); the token is never logged.
 */
@Slf4j
@Component
public class AuthClient {

    private final RestClient restClient;
    private final String mePath;

    public AuthClient(@Qualifier("authRestClient") RestClient restClient, AuthProperties properties) {
        this.restClient = restClient;
        this.mePath = properties.mePath();
    }

    /**
     * Resolves the identity behind a bearer token with {@code GET /me}.
     *
     * @throws AuthServiceException 401 invalid token, 403 disabled account, 503 unavailable, 502 invalid response
     */
    public AuthenticatedUser me(String accessToken) {
        MeResponse body;
        try {
            body = restClient.get()
                    .uri(mePath)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        return switch (status) {
                            case 200 -> readBody(response);
                            case 401 -> throw AuthServiceException.invalidToken();
                            case 403 -> throw AuthServiceException.accountDisabled();
                            case 503 -> throw AuthServiceException.unavailable();
                            default -> {
                                log.warn("Auth service /me returned unexpected status {}", status);
                                throw AuthServiceException.invalidResponse();
                            }
                        };
                    });
        } catch (AuthServiceException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.warn("Auth service unreachable: {}", e.getClass().getSimpleName());
            throw AuthServiceException.unavailable();
        } catch (RestClientException e) {
            log.warn("Auth service call failed: {}", e.getClass().getSimpleName());
            throw AuthServiceException.invalidResponse();
        }
        return validate(body);
    }

    private static MeResponse readBody(RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse response) {
        try {
            return response.bodyTo(MeResponse.class);
        } catch (Exception e) {
            log.warn("Auth service /me returned an unreadable body");
            throw AuthServiceException.invalidResponse();
        }
    }

    private static AuthenticatedUser validate(MeResponse body) {
        if (body == null || isBlank(body.userId()) || isBlank(body.displayName())
                || isBlank(body.role()) || isBlank(body.accountStatus())) {
            log.warn("Auth service /me response is missing required fields");
            throw AuthServiceException.invalidResponse();
        }
        Role role;
        try {
            role = Role.valueOf(body.role());
        } catch (IllegalArgumentException e) {
            log.warn("Auth service /me returned an unknown role");
            throw AuthServiceException.invalidResponse();
        }
        if ("DISABLED".equals(body.accountStatus())) {
            // RG-AUTH-02: a disabled account cannot use PULSE.
            throw AuthServiceException.accountDisabled();
        }
        if (!"ACTIVE".equals(body.accountStatus())) {
            log.warn("Auth service /me returned an unknown account status");
            throw AuthServiceException.invalidResponse();
        }
        return new AuthenticatedUser(body.userId(), body.email(), body.displayName(), role);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Raw {@code GET /me} body; role and status stay strings so unknown values can be rejected explicitly. */
    record MeResponse(String userId, String email, String displayName, String role, String accountStatus) {
    }
}
