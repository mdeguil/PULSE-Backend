package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.ChallengeResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.ChallengeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/challenges")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeService challengeService;

    @GetMapping
    public List<ChallengeResponse> list(AuthenticatedUser user) {
        return challengeService.list(user.userId());
    }

    @GetMapping("/{challengeId}")
    public ChallengeResponse get(AuthenticatedUser user, @PathVariable String challengeId) {
        return challengeService.get(user.userId(), challengeId);
    }

    /** 201 when a participation is created, 200 when the user already had an active one (idempotent). */
    @PostMapping("/{challengeId}/join")
    public ResponseEntity<ParticipationResponse> join(AuthenticatedUser user, @PathVariable String challengeId) {
        ChallengeService.JoinResult result = challengeService.join(user.userId(), challengeId);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.participation());
    }

    @PostMapping("/{challengeId}/leave")
    public ParticipationResponse leave(AuthenticatedUser user, @PathVariable String challengeId) {
        return challengeService.leave(user.userId(), challengeId);
    }
}
