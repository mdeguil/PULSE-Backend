package com.pulse.backend.dto;

import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;

import java.time.LocalDate;

/**
 * Challenge as seen by a user. {@code joined}, {@code joinable} and {@code myProgressValue} only concern the
 * current user (RG-CHAL-08); no other participant is exposed (RG-PROG-04).
 */
public record ChallengeResponse(
        String challengeId,
        String title,
        Categorie category,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        double targetValue,
        String unit,
        StatutDefi status,
        boolean joined,
        boolean joinable,
        Double myProgressValue) {

    /**
     * @param activeParticipation the current user's active participation in this challenge, or {@code null}
     */
    public static ChallengeResponse from(Challenge challenge, Participation activeParticipation) {
        boolean joined = activeParticipation != null;
        return new ChallengeResponse(
                challenge.getChallengeId(),
                challenge.getTitle(),
                challenge.getCategory(),
                challenge.getDescription(),
                challenge.getStartDate(),
                challenge.getEndDate(),
                challenge.getTargetValue(),
                challenge.getUnit(),
                challenge.getStatus(),
                joined,
                // RG-CHAL-02..05: only OPEN challenges, and only without an active participation.
                !joined && challenge.getStatus() == StatutDefi.OPEN,
                joined ? activeParticipation.getProgressValue() : null);
    }
}
