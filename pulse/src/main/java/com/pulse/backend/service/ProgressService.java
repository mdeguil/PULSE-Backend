package com.pulse.backend.service;

import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.dto.ProgressMetricResponse;
import com.pulse.backend.dto.ProgressResponse;
import com.pulse.backend.enums.TypeMetrique;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Personal progress summary (US-PROG-01/02): the user's indicators, goals and participations, always for the user
 * of the token (RG-PROG-01, RG-PROG-02). Every metric type is listed; a type without data is an explicit empty
 * entry, not an error (RG-PROG-03). No ranking between users (RG-PROG-04).
 */
@Service
@RequiredArgsConstructor
public class ProgressService {

    private final MetricService metricService;
    private final GoalService goalService;
    private final ParticipationService participationService;

    @Transactional(readOnly = true)
    public ProgressResponse get(String userId) {
        // When a type has several periods, the most recent one is the current indicator.
        Map<TypeMetrique, MetricResponse> latestByType = metricService.list(userId).stream()
                .collect(Collectors.toMap(MetricResponse::metricType, Function.identity(),
                        (a, b) -> a.periodEnd().isBefore(b.periodEnd()) ? b : a));
        var metrics = Arrays.stream(TypeMetrique.values())
                .map(type -> latestByType.containsKey(type)
                        ? ProgressMetricResponse.of(latestByType.get(type))
                        : ProgressMetricResponse.missing(type))
                .toList();
        return new ProgressResponse(metrics, goalService.list(userId), participationService.listMine(userId));
    }
}
