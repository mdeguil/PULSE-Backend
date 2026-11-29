package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.CurrentUserResponse;
import com.pulse.backend.security.RequiresRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Current identity, used by the front to choose the features to show (RG-AUTH-03). */
@RestController
@RequestMapping("/api/v1/me")
@RequiresRole({Role.USER, Role.FUNCTIONAL_ADMIN})
public class MeController {

    @GetMapping
    public CurrentUserResponse me(AuthenticatedUser user) {
        return CurrentUserResponse.from(user);
    }
}
