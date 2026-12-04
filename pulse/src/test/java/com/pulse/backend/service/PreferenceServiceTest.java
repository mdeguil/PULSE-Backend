package com.pulse.backend.service;

import com.pulse.backend.dto.PreferenceRequest;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.entity.Preference;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.PreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RG-PREF-01: preferences of the current user only; one record per user, created on first save. */
@ExtendWith(MockitoExtension.class)
class PreferenceServiceTest {

    private static final String USER_ID = "usr-10027";

    @Mock
    private PreferenceRepository preferenceRepository;

    private PreferenceService preferenceService;

    @BeforeEach
    void setUp() {
        preferenceService = new PreferenceService(preferenceRepository, new IdGenerator());
    }

    @Test
    void getReturnsTheStoredPreferencesOfTheUser() {
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.of(preference("pref-001")));

        PreferenceResponse response = preferenceService.get(USER_ID);

        assertThat(response.priorityTheme()).isEqualTo(Categorie.ACTIVITE);
        assertThat(response.notifications()).isTrue();
        assertThat(response.reminderFrequency()).isEqualTo(FrequenceRappel.QUOTIDIEN);
        assertThat(response.preferredTime()).isEqualTo(MomentPrefere.MATIN);
        assertThat(response.challengeParticipation()).isTrue();
    }

    @Test
    void getWithoutStoredPreferencesIsNotFound() {
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> preferenceService.get(USER_ID))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void firstUpdateCreatesTheRecordForTheCurrentUser() {
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(preferenceRepository.save(any(Preference.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceResponse response = preferenceService.update(USER_ID, request());

        ArgumentCaptor<Preference> saved = ArgumentCaptor.forClass(Preference.class);
        verify(preferenceRepository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(saved.getValue().getPreferenceId()).startsWith("pref-");
        assertThat(response.priorityTheme()).isEqualTo(Categorie.SOMMEIL);
        assertThat(response.preferredTime()).isEqualTo(MomentPrefere.SOIR);
    }

    @Test
    void updateReplacesTheExistingRecordWithoutChangingItsId() {
        Preference existing = preference("pref-001");
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(preferenceRepository.save(any(Preference.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceResponse response = preferenceService.update(USER_ID, request());

        assertThat(existing.getPreferenceId()).isEqualTo("pref-001");
        assertThat(existing.getUserId()).isEqualTo(USER_ID);
        assertThat(response.priorityTheme()).isEqualTo(Categorie.SOMMEIL);
        assertThat(response.notifications()).isFalse();
        assertThat(response.reminderFrequency()).isEqualTo(FrequenceRappel.AUCUN);
        assertThat(response.preferredTime()).isEqualTo(MomentPrefere.SOIR);
        assertThat(response.challengeParticipation()).isFalse();
    }

    private static PreferenceRequest request() {
        return new PreferenceRequest(Categorie.SOMMEIL, false, FrequenceRappel.AUCUN, MomentPrefere.SOIR, false);
    }

    private static Preference preference(String preferenceId) {
        return new Preference(preferenceId, USER_ID, Categorie.ACTIVITE, true, FrequenceRappel.QUOTIDIEN,
                MomentPrefere.MATIN, true);
    }
}
