package com.pulse.backend.dto;

import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.StatutParticipation;

import java.time.LocalDateTime;

public record ParticipationResponse(
        String participationId,
        String challengeId,
        String challengeTitle,
        LocalDateTime joinedAt,
        double progressValue,
        StatutParticipation status) {

    public static ParticipationResponse from(Participation participation) {
        return new ParticipationResponse(
                participation.getParticipationId(),
                participation.getChallenge().getChallengeId(),
                participation.getChallenge().getTitle(),
                participation.getJoinedAt(),
                participation.getProgressValue(),
                participation.getStatus());
    }
}
