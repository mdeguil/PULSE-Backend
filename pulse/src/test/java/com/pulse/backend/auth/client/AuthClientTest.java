package com.pulse.backend.auth.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthClientTest {

    private static final String ME_URL = "http://auth.test/api/v1/auth/me";

    private MockRestServiceServer server;
    private AuthClient authClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth.test");
        server = MockRestServiceServer.bindTo(builder).build();
        AuthProperties properties = new AuthProperties("http://auth.test", "/api/v1/auth/me",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
        authClient = new AuthClient(builder.build(), properties);
    }

    @Test
    void validResponseGivesTheIdentity() {
        server.expect(requestTo(ME_URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer demo-token"))
                .andRespond(withSuccess(me("USER", "ACTIVE"), MediaType.APPLICATION_JSON));

        AuthenticatedUser user = authClient.me("demo-token");

        assertThat(user.userId()).isEqualTo("usr-10027");
        assertThat(user.role()).isEqualTo(Role.USER);
    }

    @Test
    void unauthorizedIsInvalidToken() {
        server.expect(requestTo(ME_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertFails(HttpStatus.UNAUTHORIZED, "AUTH_INVALID_TOKEN");
    }

    @Test
    void forbiddenIsDisabledAccount() {
        server.expect(requestTo(ME_URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertFails(HttpStatus.FORBIDDEN, "AUTH_ACCOUNT_DISABLED");
    }

    @Test
    void disabledStatusInBodyIsRefused() {
        server.expect(requestTo(ME_URL)).andRespond(withSuccess(me("USER", "DISABLED"), MediaType.APPLICATION_JSON));
        assertFails(HttpStatus.FORBIDDEN, "AUTH_ACCOUNT_DISABLED");
    }

    @Test
    void serviceUnavailableIsNotReportedAsInvalidToken() {
        server.expect(requestTo(ME_URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertFails(HttpStatus.SERVICE_UNAVAILABLE, "AUTH_SERVICE_UNAVAILABLE");
    }

    @Test
    void unreachableServiceIsUnavailable() {
        server.expect(requestTo(ME_URL)).andRespond(withException(new ConnectException("refused")));
        assertFails(HttpStatus.SERVICE_UNAVAILABLE, "AUTH_SERVICE_UNAVAILABLE");
    }

    @Test
    void unknownRoleIsAnInvalidResponse() {
        server.expect(requestTo(ME_URL)).andRespond(withSuccess(me("ROOT", "ACTIVE"), MediaType.APPLICATION_JSON));
        assertFails(HttpStatus.BAD_GATEWAY, "AUTH_INVALID_RESPONSE");
    }

    @Test
    void missingFieldsAreAnInvalidResponse() {
        server.expect(requestTo(ME_URL)).andRespond(withSuccess("{\"userId\":\"usr-10027\"}", MediaType.APPLICATION_JSON));
        assertFails(HttpStatus.BAD_GATEWAY, "AUTH_INVALID_RESPONSE");
    }

    @Test
    void nonJsonBodyIsAnInvalidResponse() {
        server.expect(requestTo(ME_URL)).andRespond(withSuccess("<html>oops</html>", MediaType.APPLICATION_JSON));
        assertFails(HttpStatus.BAD_GATEWAY, "AUTH_INVALID_RESPONSE");
    }

    @Test
    void unexpectedStatusIsAnInvalidResponse() {
        server.expect(requestTo(ME_URL)).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertFails(HttpStatus.BAD_GATEWAY, "AUTH_INVALID_RESPONSE");
    }

    private void assertFails(HttpStatus status, String code) {
        assertThatThrownBy(() -> authClient.me("demo-token"))
                .isInstanceOfSatisfying(AuthServiceException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(status);
                    assertThat(e.getCode()).isEqualTo(code);
                });
        server.verify();
    }

    private static String me(String role, String accountStatus) {
        return """
                {"userId":"usr-10027","email":"alex.martin@demo.healthaicoach.fr","displayName":"Alex Martin",
                 "role":"%s","accountStatus":"%s"}""".formatted(role, accountStatus);
    }
}
