package com.pulse.backend.dto;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;

/** Current identity, as returned by the auth service. */
public record CurrentUserResponse(String userId, String displayName, Role role) {

    public static CurrentUserResponse from(AuthenticatedUser user) {
        return new CurrentUserResponse(user.userId(), user.displayName(), user.role());
    }
}
