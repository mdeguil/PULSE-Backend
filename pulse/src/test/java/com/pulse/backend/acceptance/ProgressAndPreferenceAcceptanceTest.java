package com.pulse.backend.acceptance;

import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.dto.PreferenceRequest;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.entity.Preference;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import com.pulse.backend.enums.TypeMetrique;
import com.pulse.backend.repository.MetricRepository;
import com.pulse.backend.repository.PreferenceRepository;
import com.pulse.backend.service.IdGenerator;
import com.pulse.backend.service.MetricService;
import com.pulse.backend.service.PreferenceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.MEHDI_ID;
import static com.pulse.backend.testdata.HacData.met001;
import static com.pulse.backend.testdata.HacData.met002;
import static com.pulse.backend.testdata.HacData.met007;
import static com.pulse.backend.testdata.HacData.met008;
import static com.pulse.backend.testdata.HacData.pref001;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** HAC-REC-001 §8.2 CT-PREF (F2) and §8.5 CT-PROG (F5), business rules with HAC-DATA-001 data. */
@ExtendWith(MockitoExtension.class)
class ProgressAndPreferenceAcceptanceTest {

    @Mock
    private PreferenceRepository preferenceRepository;
    @Mock
    private MetricRepository metricRepository;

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
    @DisplayName("CT-PROG-01/03 – Alex: 5 active days and a 4-day streak; no WELLBEING / HYDRATION metric, no error")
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

    private PreferenceService preferenceService() {
        return new PreferenceService(preferenceRepository, new IdGenerator());
    }
}
