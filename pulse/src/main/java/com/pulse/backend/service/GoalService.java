package com.pulse.backend.service;

import com.pulse.backend.dto.GoalProgressRequest;
import com.pulse.backend.dto.GoalRequest;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.entity.Goal;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.GoalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Personal goals. A goal is only reachable by its owner (RG-GOAL-01): another user's goal is a 404.
 * Status changes go through {@link #suspend} and {@link #close}, which check the allowed transitions.
 */
@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalRepository goalRepository;
    private final IdGenerator idGenerator;

    @Transactional(readOnly = true)
    public List<GoalResponse> list(String userId) {
        return goalRepository.findByUserId(userId).stream().map(GoalResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse get(String userId, String goalId) {
        return GoalResponse.from(findOwned(userId, goalId));
    }

    @Transactional
    public GoalResponse create(String userId, GoalRequest request) {
        Goal goal = new Goal();
        goal.setGoalId(idGenerator.newId("goal"));
        goal.setUserId(userId);
        applyFields(goal, request);
        goal.setCurrentValue(0);
        goal.setStatus(StatutObjectif.ACTIVE); // RG-GOAL-03
        return GoalResponse.from(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse update(String userId, String goalId, GoalRequest request) {
        Goal goal = findOwned(userId, goalId);
        requireActive(goal);
        applyFields(goal, request);
        return GoalResponse.from(goal);
    }

    @Transactional
    public GoalResponse updateProgress(String userId, String goalId, GoalProgressRequest request) {
        Goal goal = findOwned(userId, goalId);
        requireActive(goal);
        goal.setCurrentValue(request.currentValue()); // >= 0 checked by validation (RG-GOAL-08)
        return GoalResponse.from(goal);
    }

    /** RG-GOAL-05: ACTIVE -> SUSPENDED. */
    @Transactional
    public GoalResponse suspend(String userId, String goalId) {
        Goal goal = findOwned(userId, goalId);
        if (goal.getStatus() != StatutObjectif.ACTIVE) {
            throw invalidTransition(goal.getStatus(), StatutObjectif.SUSPENDED);
        }
        goal.setStatus(StatutObjectif.SUSPENDED);
        return GoalResponse.from(goal);
    }

    /** RG-GOAL-05/06: ACTIVE or SUSPENDED -> CLOSED. */
    @Transactional
    public GoalResponse close(String userId, String goalId) {
        Goal goal = findOwned(userId, goalId);
        if (goal.getStatus() == StatutObjectif.CLOSED) {
            throw invalidTransition(goal.getStatus(), StatutObjectif.CLOSED);
        }
        goal.setStatus(StatutObjectif.CLOSED);
        return GoalResponse.from(goal);
    }

    private Goal findOwned(String userId, String goalId) {
        return goalRepository.findByGoalIdAndUserId(goalId, userId)
                .orElseThrow(() -> ApiException.notFound("Goal not found"));
    }

    /** RG-GOAL-05/07: only an ACTIVE goal can be modified. */
    private static void requireActive(Goal goal) {
        if (goal.getStatus() != StatutObjectif.ACTIVE) {
            throw ApiException.conflict("GOAL_NOT_MODIFIABLE", "Only an active goal can be modified");
        }
    }

    private static void applyFields(Goal goal, GoalRequest request) {
        goal.setCategory(request.category());
        goal.setLabel(request.label().trim());
        goal.setTargetValue(request.targetValue()); // > 0 checked by validation (RG-GOAL-02)
        goal.setUnit(request.unit().trim());
        goal.setStartDate(request.startDate());
        goal.setEndDate(request.endDate());
    }

    private static ApiException invalidTransition(StatutObjectif from, StatutObjectif to) {
        return ApiException.conflict("INVALID_STATUS_TRANSITION",
                "A goal cannot go from " + from + " to " + to);
    }
}
