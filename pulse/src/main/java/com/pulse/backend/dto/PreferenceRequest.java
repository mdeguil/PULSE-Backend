package com.pulse.backend.dto;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import jakarta.validation.constraints.NotNull;

/** Full replacement of the current user's preferences (RG-PREF-02..05). */
public record PreferenceRequest(
        @NotNull Categorie priorityTheme,
        @NotNull Boolean notifications,
        @NotNull FrequenceRappel reminderFrequency,
        @NotNull MomentPrefere preferredTime,
        @NotNull Boolean challengeParticipation) {
}
