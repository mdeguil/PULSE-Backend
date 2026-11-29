package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.GoalProgressRequest;
import com.pulse.backend.dto.GoalRequest;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.GoalService;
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

@RestController
@RequestMapping("/api/v1/me/goals")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public List<GoalResponse> list(AuthenticatedUser user) {
        return goalService.list(user.userId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse create(AuthenticatedUser user, @Valid @RequestBody GoalRequest request) {
        return goalService.create(user.userId(), request);
    }

    @GetMapping("/{goalId}")
    public GoalResponse get(AuthenticatedUser user, @PathVariable String goalId) {
        return goalService.get(user.userId(), goalId);
    }

    @PutMapping("/{goalId}")
    public GoalResponse update(AuthenticatedUser user, @PathVariable String goalId,
                               @Valid @RequestBody GoalRequest request) {
        return goalService.update(user.userId(), goalId, request);
    }

    @PutMapping("/{goalId}/progress")
    public GoalResponse updateProgress(AuthenticatedUser user, @PathVariable String goalId,
                                       @Valid @RequestBody GoalProgressRequest request) {
        return goalService.updateProgress(user.userId(), goalId, request);
    }

    @PostMapping("/{goalId}/suspend")
    public GoalResponse suspend(AuthenticatedUser user, @PathVariable String goalId) {
        return goalService.suspend(user.userId(), goalId);
    }

    @PostMapping("/{goalId}/close")
    public GoalResponse close(AuthenticatedUser user, @PathVariable String goalId) {
        return goalService.close(user.userId(), goalId);
    }
}
