package com.pulse.backend.service;

import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.repository.ParticipationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The current user's participations (US-CHAL-04). Joining and leaving stay in {@link ChallengeService}.
 * {@code userId} always comes from the token, so a user only ever sees their own participations.
 */
@Service
@RequiredArgsConstructor
public class ParticipationService {

    private final ParticipationRepository participationRepository;

    /** Every participation, LEFT and COMPLETED included, so the user keeps their history (decision D1). */
    @Transactional(readOnly = true)
    public List<ParticipationResponse> listMine(String userId) {
        return participationRepository.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .map(ParticipationResponse::from)
                .toList();
    }
}
