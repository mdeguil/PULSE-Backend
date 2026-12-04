package com.pulse.backend.dto;

import java.util.List;

/** Personal progress summary of the current user: indicators, goals and challenge participations (RG-PROG-02). */
public record ProgressResponse(
        List<ProgressMetricResponse> metrics,
        List<GoalResponse> goals,
        List<ParticipationResponse> participations) {
}
