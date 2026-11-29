package com.pulse.backend.repository;

import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.StatutParticipation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, String> {

    List<Participation> findByUserId(String userId);

    List<Participation> findByUserIdAndStatus(String userId, StatutParticipation status);

    List<Participation> findByChallengeChallengeId(String challengeId);

    Optional<Participation> findByChallengeChallengeIdAndUserIdAndStatus(
            String challengeId, String userId, StatutParticipation status);
}
