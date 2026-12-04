package com.pulse.backend.service;

import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.dto.ProgressMetricResponse;
import com.pulse.backend.dto.ProgressResponse;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.enums.TypeMetrique;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** RG-PROG-01..03: personal summary, every metric type listed, missing data is an explicit empty entry. */
@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    private static final String USER_ID = "usr-10027";

    @Mock
    private MetricService metricService;
    @Mock
    private GoalService goalService;
    @Mock
    private ParticipationService participationService;

    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        progressService = new ProgressService(metricService, goalService, participationService);
    }

    @Test
    void everyMetricTypeIsListedAndMissingOnesAreExplicitlyEmpty() {
        when(metricService.list(USER_ID)).thenReturn(List.of(
                metric("met-001", TypeMetrique.WEEKLY_ACTIVE_DAYS, 5, "2026-02-15"),
                metric("met-002", TypeMetrique.STREAK_DAYS, 4, "2026-02-15")));
        when(goalService.list(USER_ID)).thenReturn(List.of());
        when(participationService.listMine(USER_ID)).thenReturn(List.of());

        ProgressResponse response = progressService.get(USER_ID);

        assertThat(response.metrics()).extracting(ProgressMetricResponse::metricType)
                .containsExactly(TypeMetrique.values());
        assertThat(response.metrics()).filteredOn(ProgressMetricResponse::available)
                .extracting(ProgressMetricResponse::metricId).containsExactly("met-001", "met-002");
        ProgressMetricResponse hydration = response.metrics().stream()
                .filter(m -> m.metricType() == TypeMetrique.HYDRATION_DAYS).findFirst().orElseThrow();
        assertThat(hydration.available()).isFalse();
        assertThat(hydration.value()).isNull();
        assertThat(hydration.metricId()).isNull();
    }

    @Test
    void userWithoutAnyDataGetsAnEmptyStateNotAnError() {
        when(metricService.list(USER_ID)).thenReturn(List.of());
        when(goalService.list(USER_ID)).thenReturn(List.of());
        when(participationService.listMine(USER_ID)).thenReturn(List.of());

        ProgressResponse response = progressService.get(USER_ID);

        assertThat(response.metrics()).hasSize(TypeMetrique.values().length)
                .allMatch(m -> !m.available());
        assertThat(response.goals()).isEmpty();
        assertThat(response.participations()).isEmpty();
    }

    @Test
    void mostRecentPeriodWinsWhenATypeHasSeveralMetrics() {
        when(metricService.list(USER_ID)).thenReturn(List.of(
                metric("met-old", TypeMetrique.STREAK_DAYS, 2, "2026-02-08"),
                metric("met-new", TypeMetrique.STREAK_DAYS, 4, "2026-02-15"),
                metric("met-mid", TypeMetrique.STREAK_DAYS, 3, "2026-02-12")));
        when(goalService.list(USER_ID)).thenReturn(List.of());
        when(participationService.listMine(USER_ID)).thenReturn(List.of());

        ProgressMetricResponse streak = progressService.get(USER_ID).metrics().stream()
                .filter(m -> m.metricType() == TypeMetrique.STREAK_DAYS).findFirst().orElseThrow();

        assertThat(streak.metricId()).isEqualTo("met-new");
        assertThat(streak.value()).isEqualTo(4.0);
    }

    @Test
    void goalsAndParticipationsOfTheUserAreIncluded() {
        GoalResponse goal = new GoalResponse("goal-001", Categorie.ACTIVITE, "Walk more", 8000, 4500, "steps/day",
                StatutObjectif.ACTIVE, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1));
        ParticipationResponse participation = new ParticipationResponse("part-001", "chl-001", "Challenge chl-001",
                LocalDateTime.of(2026, 2, 1, 0, 0), 7800, StatutParticipation.ACTIVE);
        when(metricService.list(USER_ID)).thenReturn(List.of());
        when(goalService.list(USER_ID)).thenReturn(List.of(goal));
        when(participationService.listMine(USER_ID)).thenReturn(List.of(participation));

        ProgressResponse response = progressService.get(USER_ID);

        assertThat(response.goals()).containsExactly(goal);
        assertThat(response.participations()).containsExactly(participation);
    }

    private static MetricResponse metric(String id, TypeMetrique type, double value, String periodEnd) {
        LocalDate end = LocalDate.parse(periodEnd);
        return new MetricResponse(id, type, "label", value, "days", end.minusDays(6), end);
    }
}
