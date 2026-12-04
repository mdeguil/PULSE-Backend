package com.pulse.backend.service;

import com.pulse.backend.dto.GoalProgressRequest;
import com.pulse.backend.dto.GoalRequest;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.entity.Goal;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.GoalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    private static final String USER_ID = "usr-10027";

    @Mock
    private GoalRepository goalRepository;

    private GoalService goalService;

    @BeforeEach
    void setUp() {
        goalService = new GoalService(goalRepository, new IdGenerator());
    }

    @Test
    void createStartsActiveWithZeroProgressForTheCurrentUser() {
        when(goalRepository.save(any(Goal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GoalResponse response = goalService.create(USER_ID,
                new GoalRequest(Categorie.ACTIVITE, " Walk more ", 8000.0, "steps/day", null, null));

        assertThat(response.status()).isEqualTo(StatutObjectif.ACTIVE);
        assertThat(response.currentValue()).isZero();
        assertThat(response.label()).isEqualTo("Walk more");
        assertThat(response.goalId()).startsWith("goal-");
    }

    @Test
    void goalOfAnotherUserIsNotFound() {
        when(goalRepository.findByGoalIdAndUserId("goal-003", USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> goalService.get(USER_ID, "goal-003"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void suspendThenCloseFollowsAllowedTransitions() {
        Goal goal = goal(StatutObjectif.ACTIVE);
        when(goalRepository.findByGoalIdAndUserId("goal-001", USER_ID)).thenReturn(Optional.of(goal));

        assertThat(goalService.suspend(USER_ID, "goal-001").status()).isEqualTo(StatutObjectif.SUSPENDED);
        assertThat(goalService.close(USER_ID, "goal-001").status()).isEqualTo(StatutObjectif.CLOSED);
    }

    @Test
    void suspendedGoalCannotBeSuspendedAgain() {
        when(goalRepository.findByGoalIdAndUserId("goal-004", USER_ID))
                .thenReturn(Optional.of(goal(StatutObjectif.SUSPENDED)));

        assertThatThrownBy(() -> goalService.suspend(USER_ID, "goal-004"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void closedGoalCannotBeModifiedNorClosedAgain() {
        when(goalRepository.findByGoalIdAndUserId("goal-009", USER_ID))
                .thenReturn(Optional.of(goal(StatutObjectif.CLOSED)));

        assertThatThrownBy(() -> goalService.updateProgress(USER_ID, "goal-009", new GoalProgressRequest(5.0)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("GOAL_NOT_MODIFIABLE"));
        assertThatThrownBy(() -> goalService.close(USER_ID, "goal-009"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void suspendedGoalCannotBeEdited() {
        when(goalRepository.findByGoalIdAndUserId("goal-004", USER_ID))
                .thenReturn(Optional.of(goal(StatutObjectif.SUSPENDED)));

        assertThatThrownBy(() -> goalService.update(USER_ID, "goal-004",
                new GoalRequest(Categorie.STRESS, "Breathe", 3.0, "sessions/week", null, null)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("GOAL_NOT_MODIFIABLE"));
    }

    private static Goal goal(StatutObjectif status) {
        Goal goal = new Goal();
        goal.setGoalId("goal-001");
        goal.setUserId(USER_ID);
        goal.setCategory(Categorie.ACTIVITE);
        goal.setLabel("Walk 8000 steps a day");
        goal.setTargetValue(8000);
        goal.setCurrentValue(6250);
        goal.setUnit("steps/day");
        goal.setStatus(status);
        return goal;
    }
}
