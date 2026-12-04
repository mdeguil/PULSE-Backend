package com.pulse.backend.security;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthServiceException;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * Authenticates every API request from its bearer token (RG-AUTH-01) and checks the role (RG-AUTH-03..05).
 * 401 is returned before any role check; the token is never logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    static final String CURRENT_USER_ATTRIBUTE = AuthInterceptor.class.getName() + ".currentUser";
    private static final String BEARER_PREFIX = "bearer ";

    private final AuthClient authClient;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // CORS pre-flight and unmapped paths (404) are not API handlers.
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        AuthenticatedUser user = authClient.me(extractToken(request));

        RequiresRole requiresRole = findRequiresRole(handlerMethod);
        if (requiresRole == null) {
            log.warn("Handler without @RequiresRole denied: {}", handlerMethod.getShortLogMessage());
            throw ApiException.accessDenied();
        }
        if (Arrays.stream(requiresRole.value()).noneMatch(role -> role == user.role())) {
            throw ApiException.accessDenied();
        }
        request.setAttribute(CURRENT_USER_ATTRIBUTE, user);
        return true;
    }

    private static String extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.length() <= BEARER_PREFIX.length()
                || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw AuthServiceException.invalidToken();
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty() || token.chars().anyMatch(Character::isWhitespace)) {
            throw AuthServiceException.invalidToken();
        }
        return token;
    }

    private static RequiresRole findRequiresRole(HandlerMethod handlerMethod) {
        RequiresRole onMethod = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), RequiresRole.class);
        if (onMethod != null) {
            return onMethod;
        }
        return AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequiresRole.class);
    }
}
