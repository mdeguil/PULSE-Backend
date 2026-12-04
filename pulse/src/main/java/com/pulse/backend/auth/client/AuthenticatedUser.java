package com.pulse.backend.auth.client;

/**
 * Identity of the current user, as validated from the auth service {@code GET /me} response.
 * This is the only source of {@code userId} in PULSE: it is never read from the request.
 */
public record AuthenticatedUser(String userId, String email, String displayName, Role role) {
}
