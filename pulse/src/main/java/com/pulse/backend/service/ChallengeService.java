package com.pulse.backend.service;

import com.pulse.backend.dto.ChallengeResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import com.pulse.backend.repository.ParticipationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Collective challenges seen by a user, and the user's own participations (RG-CHAL-*). */
@Service
@RequiredArgsConstructor
public class ChallengeService {

    private final ChallengeRepository challengeRepository;
    private final ParticipationRepository participationRepository;
    private final IdGenerator idGenerator;
    private final Clock clock;

    /** All challenges, whatever their status (RG-CHAL-01, RG-CHAL-03/04: UPCOMING and CLOSED stay visible). */
    @Transactional(readOnly = true)
    public List<ChallengeResponse> list(String userId) {
        Map<String, Participation> activeByChallenge = participationRepository
                .findByUserIdAndStatus(userId, StatutParticipation.ACTIVE).stream()
                .collect(Collectors.toMap(p -> p.getChallenge().getChallengeId(), Function.identity(), (a, b) -> a));
        return challengeRepository.findAll().stream()
                .map(c -> ChallengeResponse.from(c, activeByChallenge.get(c.getChallengeId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ChallengeResponse get(String userId, String challengeId) {
        Challenge challenge = findChallenge(challengeId);
        return ChallengeResponse.from(challenge, findActive(userId, challengeId));
    }

    /**
     * Joins an OPEN challenge (RG-CHAL-02). Idempotent: if the user already has an active participation it is
     * returned unchanged, so repeating "join" never creates a duplicate (RG-CHAL-05). After LEFT, a new
     * participation is created (decision D1, matching the partial unique index of the schema).
     */
    @Transactional
    public JoinResult join(String userId, String challengeId) {
        Challenge challenge = findChallenge(challengeId);
        Participation existing = findActive(userId, challengeId);
        if (existing != null) {
            return new JoinResult(ParticipationResponse.from(existing), false);
        }
        if (challenge.getStatus() != StatutDefi.OPEN) {
            // RG-CHAL-03/04
            throw ApiException.conflict("CHALLENGE_NOT_JOINABLE", "Only an open challenge can be joined");
        }
        Participation participation = new Participation();
        participation.setParticipationId(idGenerator.newId("part"));
        participation.setChallenge(challenge);
        participation.setUserId(userId);
        participation.setJoinedAt(LocalDateTime.now(clock));
        participation.setProgressValue(0);
        participation.setStatus(StatutParticipation.ACTIVE);
        try {
            participationRepository.saveAndFlush(participation);
        } catch (DataIntegrityViolationException e) {
            // Concurrent join: the unique index on active participations rejected the duplicate (RG-CHAL-05).
            throw ApiException.conflict("PARTICIPATION_ALREADY_ACTIVE", "You already take part in this challenge");
        }
        return new JoinResult(ParticipationResponse.from(participation), true);
    }

    /** RG-CHAL-07: the active participation becomes LEFT. */
    @Transactional
    public ParticipationResponse leave(String userId, String challengeId) {
        findChallenge(challengeId);
        Participation participation = findActive(userId, challengeId);
        if (participation == null) {
            throw ApiException.conflict("PARTICIPATION_NOT_ACTIVE", "You do not take part in this challenge");
        }
        participation.setStatus(StatutParticipation.LEFT);
        return ParticipationResponse.from(participation);
    }

    private Challenge findChallenge(String challengeId) {
        return challengeRepository.findById(challengeId)
                .orElseThrow(() -> ApiException.notFound("Challenge not found"));
    }

    private Participation findActive(String userId, String challengeId) {
        return participationRepository
                .findByChallengeChallengeIdAndUserIdAndStatus(challengeId, userId, StatutParticipation.ACTIVE)
                .orElse(null);
    }

    /** @param created {@code false} when the user already had an active participation */
    public record JoinResult(ParticipationResponse participation, boolean created) {
    }
}
