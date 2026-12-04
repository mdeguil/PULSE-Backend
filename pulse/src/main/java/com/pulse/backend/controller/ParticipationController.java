package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Personal data: role {@code USER} only, admins never see participations (RG-ADM-06). */
@RestController
@RequestMapping("/api/v1/me/participations")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class ParticipationController {

    private final ParticipationService participationService;

    @GetMapping
    public List<ParticipationResponse> list(AuthenticatedUser user) {
        return participationService.listMine(user.userId());
    }
}
