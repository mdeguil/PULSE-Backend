package com.pulse.backend.dto;

import com.pulse.backend.entity.Challenge;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;

import java.time.LocalDate;

/** Challenge as seen by an admin: no participant data (RG-ADM-06). */
public record AdminChallengeResponse(
        String challengeId,
        String title,
        Categorie category,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        double targetValue,
        String unit,
        StatutDefi status,
        String createdBy) {

    public static AdminChallengeResponse from(Challenge challenge) {
        return new AdminChallengeResponse(
                challenge.getChallengeId(),
                challenge.getTitle(),
                challenge.getCategory(),
                challenge.getDescription(),
                challenge.getStartDate(),
                challenge.getEndDate(),
                challenge.getTargetValue(),
                challenge.getUnit(),
                challenge.getStatus(),
                challenge.getCreatedBy());
    }
}
