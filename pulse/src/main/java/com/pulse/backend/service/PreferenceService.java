package com.pulse.backend.service;

import com.pulse.backend.dto.PreferenceRequest;
import com.pulse.backend.dto.PreferenceResponse;
import com.pulse.backend.entity.Preference;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.PreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Preferences of the current user only (RG-PREF-01): {@code userId} always comes from the token. */
@Service
@RequiredArgsConstructor
public class PreferenceService {

    private final PreferenceRepository preferenceRepository;
    private final IdGenerator idGenerator;

    @Transactional(readOnly = true)
    public PreferenceResponse get(String userId) {
        return preferenceRepository.findByUserId(userId)
                .map(PreferenceResponse::from)
                .orElseThrow(() -> ApiException.notFound("No preferences defined yet"));
    }

    /** Creates the record on first save: one preference record per user. */
    @Transactional
    public PreferenceResponse update(String userId, PreferenceRequest request) {
        Preference preference = preferenceRepository.findByUserId(userId).orElseGet(() -> {
            Preference created = new Preference();
            created.setPreferenceId(idGenerator.newId("pref"));
            created.setUserId(userId);
            return created;
        });
        preference.setPriorityTheme(request.priorityTheme());
        preference.setNotifications(request.notifications());
        preference.setReminderFrequency(request.reminderFrequency());
        preference.setPreferredTime(request.preferredTime());
        preference.setChallengeParticipation(request.challengeParticipation());
        return PreferenceResponse.from(preferenceRepository.save(preference));
    }
}
