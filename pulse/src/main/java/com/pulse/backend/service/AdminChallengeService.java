package com.pulse.backend.service;

import com.pulse.backend.dto.AdminChallengeRequest;
import com.pulse.backend.dto.AdminChallengeResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Challenge management by a functional admin (RG-ADM-02, RG-ADM-03). */
@Service
@RequiredArgsConstructor
public class AdminChallengeService {

    private final ChallengeRepository challengeRepository;
    private final IdGenerator idGenerator;

    @Transactional(readOnly = true)
    public List<AdminChallengeResponse> list() {
        return challengeRepository.findAll().stream().map(AdminChallengeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AdminChallengeResponse get(String challengeId) {
        return AdminChallengeResponse.from(find(challengeId));
    }

    @Transactional
    public AdminChallengeResponse create(String adminUserId, AdminChallengeRequest request) {
        checkConsistency(request);
        Challenge challenge = new Challenge();
        challenge.setChallengeId(idGenerator.newId("chl"));
        challenge.setCreatedBy(adminUserId);
        applyFields(challenge, request);
        return AdminChallengeResponse.from(challengeRepository.save(challenge));
    }

    @Transactional
    public AdminChallengeResponse update(String challengeId, AdminChallengeRequest request) {
        checkConsistency(request);
        Challenge challenge = find(challengeId);
        applyFields(challenge, request);
        return AdminChallengeResponse.from(challenge);
    }

    private Challenge find(String challengeId) {
        return challengeRepository.findById(challengeId)
                .orElseThrow(() -> ApiException.notFound("Challenge not found"));
    }

    /**
     * RG-ADM-03 "consistent" challenge: required fields, target > 0 and allowed status are checked by Bean
     * Validation; the period is checked here.
     */
    private static void checkConsistency(AdminChallengeRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw ApiException.validation("endDate must be on or after startDate");
        }
    }

    private static void applyFields(Challenge challenge, AdminChallengeRequest request) {
        challenge.setTitle(request.title().trim());
        challenge.setCategory(request.category());
        challenge.setDescription(request.description().trim());
        challenge.setStartDate(request.startDate());
        challenge.setEndDate(request.endDate());
        challenge.setTargetValue(request.targetValue());
        challenge.setUnit(request.unit().trim());
        challenge.setStatus(request.status());
    }
}
