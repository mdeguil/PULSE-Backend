package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.PreferenceRequest;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.PreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/preferences")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class PreferenceController {

    private final PreferenceService preferenceService;

    @GetMapping
    public PreferenceResponse get(AuthenticatedUser user) {
        return preferenceService.get(user.userId());
    }

    @PutMapping
    public PreferenceResponse update(AuthenticatedUser user, @Valid @RequestBody PreferenceRequest request) {
        return preferenceService.update(user.userId(), request);
    }
}
