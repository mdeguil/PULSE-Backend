package com.pulse.backend.dto;

import com.pulse.backend.entity.Preference;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;

public record PreferenceResponse(
        Categorie priorityTheme,
        boolean notifications,
        FrequenceRappel reminderFrequency,
        MomentPrefere preferredTime,
        boolean challengeParticipation) {

    public static PreferenceResponse from(Preference preference) {
        return new PreferenceResponse(
                preference.getPriorityTheme(),
                preference.isNotifications(),
                preference.getReminderFrequency(),
                preference.getPreferredTime(),
                preference.isChallengeParticipation());
    }
}
