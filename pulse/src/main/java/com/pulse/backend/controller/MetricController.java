package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.MetricService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/metrics")
@RequiresRole(Role.USER)
@RequiredArgsConstructor
public class MetricController {

    private final MetricService metricService;

    @GetMapping
    public List<MetricResponse> list(AuthenticatedUser user) {
        return metricService.list(user.userId());
    }
}
