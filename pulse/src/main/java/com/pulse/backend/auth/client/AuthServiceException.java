package com.pulse.backend.auth.client;

import com.pulse.backend.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Failure while authenticating a request against the auth service, mapped to an explicit API error. */
public class AuthServiceException extends ApiException {

    private AuthServiceException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    public static AuthServiceException invalidToken() {
        return new AuthServiceException(HttpStatus.UNAUTHORIZED, "AUTH_INVALID_TOKEN", "Missing or invalid token");
    }

    public static AuthServiceException accountDisabled() {
        return new AuthServiceException(HttpStatus.FORBIDDEN, "AUTH_ACCOUNT_DISABLED", "Account is disabled");
    }

    /** RG-AUTH-06: an unavailable service is never reported as an invalid token. */
    public static AuthServiceException unavailable() {
        return new AuthServiceException(HttpStatus.SERVICE_UNAVAILABLE, "AUTH_SERVICE_UNAVAILABLE",
                "Authentication service temporarily unavailable");
    }

    public static AuthServiceException invalidResponse() {
        return new AuthServiceException(HttpStatus.BAD_GATEWAY, "AUTH_INVALID_RESPONSE",
                "Authentication service returned an unexpected response");
    }
}
