package com.pulse.backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.pulse.backend.dto.AuthApiError;
import com.pulse.backend.service.AuthApiUnavailableException;

/**
 * Errors of the auth proxy only (AUTH_BAD_REQUEST, AUTH_SERVICE_UNAVAILABLE, HAC-API-001). Scoped to
 * {@link AuthController} so the rest of the API keeps the VALIDATION_ERROR format of GlobalExceptionHandler,
 * and ordered first so it always wins over GlobalExceptionHandler on that controller.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = AuthController.class)
public class AuthApiExceptionHandler {
	private static final Logger logger = LoggerFactory.getLogger(AuthApiExceptionHandler.class);

	@ExceptionHandler(AuthApiUnavailableException.class)
	public ResponseEntity<AuthApiError> authenticationApiUnavailable(
			AuthApiUnavailableException exception) {
		logger.warn("Authentication API is unavailable", exception);
		return ResponseEntity.status(503).body(new AuthApiError(
				"AUTH_SERVICE_UNAVAILABLE",
				"Authentication service temporarily unavailable"));
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentNotValidException.class
	})
	public ResponseEntity<AuthApiError> invalidAuthenticationRequest(Exception exception) {
		return ResponseEntity.badRequest().body(new AuthApiError(
				"AUTH_BAD_REQUEST",
				"Invalid authentication request"));
	}
}
