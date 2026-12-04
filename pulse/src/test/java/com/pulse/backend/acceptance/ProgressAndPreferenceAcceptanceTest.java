package com.pulse.backend.acceptance;

import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.dto.PreferenceRequest;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.dto.ProgressMetricResponse;
import com.pulse.backend.dto.ProgressResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.entity.Preference;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.enums.TypeMetrique;
import com.pulse.backend.repository.GoalRepository;
import com.pulse.backend.repository.MetricRepository;
import com.pulse.backend.repository.ParticipationRepository;
import com.pulse.backend.repository.PreferenceRepository;
import com.pulse.backend.service.GoalService;
import com.pulse.backend.service.IdGenerator;
import com.pulse.backend.service.MetricService;
import com.pulse.backend.service.ParticipationService;
import com.pulse.backend.service.PreferenceService;
import com.pulse.backend.service.ProgressService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.MEHDI_ID;
import static com.pulse.backend.testdata.HacData.chl001;
import static com.pulse.backend.testdata.HacData.chl002;
import static com.pulse.backend.testdata.HacData.chl004;
import static com.pulse.backend.testdata.HacData.chl005;
import static com.pulse.backend.testdata.HacData.goal001;
import static com.pulse.backend.testdata.HacData.goal002;
import static com.pulse.backend.testdata.HacData.goal009;
import static com.pulse.backend.testdata.HacData.met001;
import static com.pulse.backend.testdata.HacData.met002;
import static com.pulse.backend.testdata.HacData.met007;
import static com.pulse.backend.testdata.HacData.met008;
import static com.pulse.backend.testdata.HacData.part001;
import static com.pulse.backend.testdata.HacData.part006;
import static com.pulse.backend.testdata.HacData.part007;
import static com.pulse.backend.testdata.HacData.pref001;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** HAC-REC-001 §8.2 CT-PREF (F2) and §8.5 CT-PROG (F5), business rules with HAC-DATA-001 data. */
@ExtendWith(MockitoExtension.class)
class ProgressAndPreferenceAcceptanceTest {

    @Mock
    private PreferenceRepository preferenceRepository;
    @Mock
    private MetricRepository metricRepository;
    @Mock
    private GoalRepository goalRepository;
    @Mock
    private ParticipationRepository participationRepository;

    @Test
    @DisplayName("CT-PREF-01 – Alex reads pref-001: ACTIVITE, notifications on, QUOTIDIEN, MATIN, challenges on")
    void readPreferences() {
        when(preferenceRepository.findByUserId(ALEX_ID)).thenReturn(Optional.of(pref001()));

        PreferenceResponse preferences = preferenceService().get(ALEX_ID);

        assertThat(preferences).isEqualTo(new PreferenceResponse(Categorie.ACTIVITE, true,
                FrequenceRappel.QUOTIDIEN, MomentPrefere.MATIN, true));
    }

    @Test
    @DisplayName("CT-PREF-02/03 – theme SOMMEIL then HEBDOMADAIRE, SOIR, notifications and challenges off are saved")
    void updatePreferences() {
        Preference stored = pref001();
        when(preferenceRepository.findByUserId(ALEX_ID)).thenReturn(Optional.of(stored));
        when(preferenceRepository.save(any(Preference.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceResponse saved = preferenceService().update(ALEX_ID, new PreferenceRequest(Categorie.SOMMEIL,
                false, FrequenceRappel.HEBDOMADAIRE, MomentPrefere.SOIR, false));

        assertThat(saved).isEqualTo(new PreferenceResponse(Categorie.SOMMEIL, false, FrequenceRappel.HEBDOMADAIRE,
                MomentPrefere.SOIR, false));
        assertThat(stored.getPreferenceId()).isEqualTo("pref-001");
        assertThat(stored.getUserId()).isEqualTo(ALEX_ID);
    }

    @Test
    @DisplayName("CT-PROG-01 – Alex's summary: 5 active days, 4-day streak, 2 active goals, 1 active challenge")
    void alexSummary() {
        stubAlexData(List.of());

        ProgressResponse summary = progressService().get(ALEX_ID);

        assertThat(indicator(summary, TypeMetrique.WEEKLY_ACTIVE_DAYS).value()).isEqualTo(5.0);
        assertThat(indicator(summary, TypeMetrique.STREAK_DAYS).value()).isEqualTo(4.0);
        assertThat(summary.goals()).extracting(GoalResponse::goalId, GoalResponse::status).containsExactly(
                tuple("goal-001", StatutObjectif.ACTIVE), tuple("goal-002", StatutObjectif.ACTIVE),
                tuple("goal-009", StatutObjectif.CLOSED));
        assertThat(summary.participations())
                .extracting(ParticipationResponse::challengeId, ParticipationResponse::status).containsExactly(
                        tuple("chl-001", StatutParticipation.ACTIVE), tuple("chl-002", StatutParticipation.LEFT),
                        tuple("chl-004", StatutParticipation.COMPLETED));
        assertThat(summary.goals()).filteredOn(g -> g.status() == StatutObjectif.ACTIVE).hasSize(2);
        assertThat(summary.participations()).filteredOn(p -> p.status() == StatutParticipation.ACTIVE).hasSize(1);
    }

    @Test
    @DisplayName("CT-PROG-02 – after joining chl-005 the summary counts 2 active challenges")
    void summaryAfterJoining() {
        stubAlexData(List.of(new Participation("part-011", chl005(), ALEX_ID,
                LocalDateTime.of(2026, 2, 16, 8, 0), 0, StatutParticipation.ACTIVE)));

        List<ParticipationResponse> participations = progressService().get(ALEX_ID).participations();

        assertThat(participations).extracting(ParticipationResponse::challengeId, ParticipationResponse::status)
                .containsExactly(tuple("chl-005", StatutParticipation.ACTIVE),
                        tuple("chl-001", StatutParticipation.ACTIVE), tuple("chl-002", StatutParticipation.LEFT),
                        tuple("chl-004", StatutParticipation.COMPLETED));
        assertThat(participations).filteredOn(p -> p.status() == StatutParticipation.ACTIVE).hasSize(2);
    }

    @Test
    @DisplayName("CT-PROG-03 – WELLBEING_CHECKINS and HYDRATION_DAYS are explicit empty entries, not errors")
    void missingIndicatorsAreEmptyEntries() {
        stubAlexData(List.of());

        ProgressResponse summary = progressService().get(ALEX_ID);

        assertThat(summary.metrics()).extracting(ProgressMetricResponse::metricType)
                .containsExactlyInAnyOrder(TypeMetrique.values());
        for (TypeMetrique missing : List.of(TypeMetrique.WELLBEING_CHECKINS, TypeMetrique.HYDRATION_DAYS)) {
            assertThat(indicator(summary, missing).available()).isFalse();
            assertThat(indicator(summary, missing).value()).isNull();
        }
    }

    @Test
    @DisplayName("CT-PROG-06 – the summary carries no other user, rank or comparison")
    void noRanking() {
        assertThat(Stream.of(ProgressResponse.class, ProgressMetricResponse.class)
                .flatMap(type -> Arrays.stream(type.getRecordComponents())).map(RecordComponent::getName))
                .noneMatch(name -> name.toLowerCase().matches(".*(rank|leader|others|average|participant).*"));
    }

    @Test
    @DisplayName("CT-PROG-01 (metrics) – /me/metrics for Alex: 5 active days and a 4-day streak only")
    void alexIndicators() {
        when(metricRepository.findByUserId(ALEX_ID)).thenReturn(List.of(met001(), met002()));

        List<MetricResponse> metrics = new MetricService(metricRepository).list(ALEX_ID);

        assertThat(metrics).extracting(MetricResponse::metricType)
                .containsExactly(TypeMetrique.WEEKLY_ACTIVE_DAYS, TypeMetrique.STREAK_DAYS);
        assertThat(metrics).extracting(MetricResponse::value).containsExactly(5.0, 4.0);
    }

    @Test
    @DisplayName("CT-PROG-03 – a user without any metric gets an empty list, not an error")
    void noMetricIsEmpty() {
        when(metricRepository.findByUserId(ALEX_ID)).thenReturn(List.of());

        assertThat(new MetricService(metricRepository).list(ALEX_ID)).isEmpty();
    }

    @Test
    @DisplayName("CT-PROG-04 – Mehdi: 4 hydration days and a 6-day streak")
    void mehdiIndicators() {
        when(metricRepository.findByUserId(MEHDI_ID)).thenReturn(List.of(met007(), met008()));

        assertThat(new MetricService(metricRepository).list(MEHDI_ID)).extracting(MetricResponse::value)
                .containsExactly(4.0, 6.0);
    }

    /** Alex's HAC-DATA-001 goals, metrics and participations (part-001 ACTIVE, part-006 LEFT, part-007 COMPLETED). */
    private void stubAlexData(List<Participation> extraParticipations) {
        Challenge chl001 = chl001();
        List<Participation> participations = new ArrayList<>(extraParticipations);
        participations.addAll(List.of(part001(chl001), part006(chl002()), part007(chl004())));
        when(metricRepository.findByUserId(ALEX_ID)).thenReturn(List.of(met001(), met002()));
        when(goalRepository.findByUserId(ALEX_ID)).thenReturn(List.of(goal001(), goal002(), goal009()));
        when(participationRepository.findByUserIdOrderByJoinedAtDesc(ALEX_ID)).thenReturn(participations);
    }

    private ProgressService progressService() {
        return new ProgressService(new MetricService(metricRepository), new GoalService(goalRepository,
                new IdGenerator()), new ParticipationService(participationRepository));
    }

    private static ProgressMetricResponse indicator(ProgressResponse summary, TypeMetrique type) {
        return summary.metrics().stream().filter(m -> m.metricType() == type).findFirst().orElseThrow();
    }

    private PreferenceService preferenceService() {
        return new PreferenceService(preferenceRepository, new IdGenerator());
    }
}
