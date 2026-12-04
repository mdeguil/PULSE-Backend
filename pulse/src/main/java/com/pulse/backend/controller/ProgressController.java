package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.ProgressResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/progress")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;

    @GetMapping
    public ProgressResponse get(AuthenticatedUser user) {
        return progressService.get(user.userId());
    }
}
