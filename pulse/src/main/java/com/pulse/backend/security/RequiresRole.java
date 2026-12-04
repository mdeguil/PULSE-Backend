package com.pulse.backend.security;

import com.pulse.backend.auth.client.Role;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Roles allowed on a controller or handler method (RG-AUTH-03, ACC-AUTH-15).
 * Every {@code /api/v1} handler must declare it: a handler without it is denied.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresRole {
    Role[] value();
}
