package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.AdminChallengeRequest;
import com.pulse.backend.dto.AdminChallengeResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.AdminChallengeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Functional administration: {@code FUNCTIONAL_ADMIN} only (RG-ADM-01). */
@RestController
@RequestMapping("/api/v1/admin/challenges")
@RequiresRole(Role.FUNCTIONAL_ADMIN)
@RequiredArgsConstructor
public class AdminChallengeController {

    private final AdminChallengeService adminChallengeService;

    @GetMapping
    public List<AdminChallengeResponse> list() {
        return adminChallengeService.list();
    }

    @GetMapping("/{challengeId}")
    public AdminChallengeResponse get(@PathVariable String challengeId) {
        return adminChallengeService.get(challengeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminChallengeResponse create(AuthenticatedUser admin, @Valid @RequestBody AdminChallengeRequest request) {
        return adminChallengeService.create(admin.userId(), request);
    }

    @PutMapping("/{challengeId}")
    public AdminChallengeResponse update(@PathVariable String challengeId,
                                         @Valid @RequestBody AdminChallengeRequest request) {
        return adminChallengeService.update(challengeId, request);
    }
}
