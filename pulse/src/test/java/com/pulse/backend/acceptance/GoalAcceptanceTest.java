package com.pulse.backend.acceptance;

import com.pulse.backend.dto.GoalProgressRequest;
import com.pulse.backend.dto.GoalRequest;
import com.pulse.backend.dto.GoalResponse;
import com.pulse.backend.entity.Goal;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.GoalRepository;
import com.pulse.backend.service.GoalService;
import com.pulse.backend.service.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.SAMIRA_ID;
import static com.pulse.backend.testdata.HacData.goal001;
import static com.pulse.backend.testdata.HacData.goal002;
import static com.pulse.backend.testdata.HacData.goal004;
import static com.pulse.backend.testdata.HacData.goal009;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** HAC-REC-001 §8.3 CT-GOAL – personal goals (F3), business rules with HAC-DATA-001 data. */
@ExtendWith(MockitoExtension.class)
class GoalAcceptanceTest {

    @Mock
    private GoalRepository goalRepository;

    private GoalService goalService;

    @BeforeEach
    void setUp() {
        goalService = new GoalService(goalRepository, new IdGenerator());
    }

    @Test
    @DisplayName("CT-GOAL-01 – Alex's list holds goal-001, goal-002 and goal-009, read for Alex only")
    void listOfAlex() {
        when(goalRepository.findByUserId(ALEX_ID)).thenReturn(List.of(goal001(), goal002(), goal009()));

        List<GoalResponse> goals = goalService.list(ALEX_ID);

        assertThat(goals).extracting(GoalResponse::goalId).containsExactly("goal-001", "goal-002", "goal-009");
        assertThat(goals).extracting(GoalResponse::status)
                .containsExactly(StatutObjectif.ACTIVE, StatutObjectif.ACTIVE, StatutObjectif.CLOSED);
        verify(goalRepository).findByUserId(ALEX_ID);
    }

    @Test
    @DisplayName("CT-GOAL-02 – a new goal is ACTIVE, starts at 0 and belongs to the token user")
    void creation() {
        when(goalRepository.save(any(Goal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GoalResponse created = goalService.create(ALEX_ID, new GoalRequest(Categorie.ACTIVITE,
                "Faire 30 minutes d'activité", 30.0, "min/jour", null, null));

        assertThat(created.status()).isEqualTo(StatutObjectif.ACTIVE);
        assertThat(created.currentValue()).isZero();
        verify(goalRepository).save(argThat(g -> ALEX_ID.equals(g.getUserId())));
    }

    @Test
    @DisplayName("CT-GOAL-06 – an ACTIVE goal can be edited: goal-001 target 8 000 -> 9 000")
    void editActiveGoal() {
        Goal goal = goal001();
        when(goalRepository.findByGoalIdAndUserId("goal-001", ALEX_ID)).thenReturn(Optional.of(goal));

        GoalResponse updated = goalService.update(ALEX_ID, "goal-001", new GoalRequest(Categorie.ACTIVITE,
                goal.getLabel(), 9000.0, goal.getUnit(), goal.getStartDate(), goal.getEndDate()));

        assertThat(updated.targetValue()).isEqualTo(9000);
        assertThat(goal.getTargetValue()).isEqualTo(9000);
        assertThat(updated.currentValue()).isEqualTo(6250);
    }

    @Test
    @DisplayName("CT-GOAL-07 – progress update: goal-001 6 250 -> 7 000")
    void progressUpdate() {
        Goal goal = goal001();
        when(goalRepository.findByGoalIdAndUserId("goal-001", ALEX_ID)).thenReturn(Optional.of(goal));

        GoalResponse updated = goalService.updateProgress(ALEX_ID, "goal-001", new GoalProgressRequest(7000.0));

        assertThat(updated.currentValue()).isEqualTo(7000);
        assertThat(goal.getCurrentValue()).isEqualTo(7000);
    }

    @Test
    @DisplayName("CT-GOAL-09 – suspending goal-002 makes it SUSPENDED and still readable")
    void suspension() {
        Goal goal = goal002();
        when(goalRepository.findByGoalIdAndUserId("goal-002", ALEX_ID)).thenReturn(Optional.of(goal));

        assertThat(goalService.suspend(ALEX_ID, "goal-002").status()).isEqualTo(StatutObjectif.SUSPENDED);
        assertThat(goalService.get(ALEX_ID, "goal-002").status()).isEqualTo(StatutObjectif.SUSPENDED);
    }

    @Test
    @DisplayName("CT-GOAL-10 – SUSPENDED goal-004 (Samira) can be closed but not edited")
    void suspendedGoal() {
        Goal goal = goal004();
        when(goalRepository.findByGoalIdAndUserId("goal-004", SAMIRA_ID)).thenReturn(Optional.of(goal));

        assertThatThrownBy(() -> goalService.updateProgress(SAMIRA_ID, "goal-004", new GoalProgressRequest(3.0)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("GOAL_NOT_MODIFIABLE"));
        assertThat(goal.getCurrentValue()).isEqualTo(2);
        assertThat(goalService.close(SAMIRA_ID, "goal-004").status()).isEqualTo(StatutObjectif.CLOSED);
    }

    @Test
    @DisplayName("CT-GOAL-11 – an ACTIVE goal can be closed")
    void closure() {
        Goal goal = goal001();
        when(goalRepository.findByGoalIdAndUserId("goal-001", ALEX_ID)).thenReturn(Optional.of(goal));

        assertThat(goalService.close(ALEX_ID, "goal-001").status()).isEqualTo(StatutObjectif.CLOSED);
    }

    @Test
    @DisplayName("CT-GOAL-12 – CLOSED goal-009 refuses edition and progress")
    void closedGoalIsReadOnly() {
        Goal goal = goal009();
        when(goalRepository.findByGoalIdAndUserId("goal-009", ALEX_ID)).thenReturn(Optional.of(goal));
        GoalRequest edit = new GoalRequest(Categorie.STRESS, "Respirer", 20.0, "min/jour", null, null);

        assertThatThrownBy(() -> goalService.update(ALEX_ID, "goal-009", edit))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("GOAL_NOT_MODIFIABLE"));
        assertThatThrownBy(() -> goalService.updateProgress(ALEX_ID, "goal-009", new GoalProgressRequest(5.0)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("GOAL_NOT_MODIFIABLE"));
        assertThat(goal.getTargetValue()).isEqualTo(10);
        assertThat(goal.getCurrentValue()).isEqualTo(10);
    }

    @Test
    @DisplayName("CT-GOAL-13 – goal-003 of Samira is a 404 for Alex, for reading and editing")
    void goalOfAnotherUser() {
        when(goalRepository.findByGoalIdAndUserId("goal-003", ALEX_ID)).thenReturn(Optional.empty());
        GoalRequest edit = new GoalRequest(Categorie.HYDRATATION, "Boire", 3.0, "L/jour", null, null);

        assertThatThrownBy(() -> goalService.get(ALEX_ID, "goal-003"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("NOT_FOUND"));
        assertThatThrownBy(() -> goalService.update(ALEX_ID, "goal-003", edit))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("NOT_FOUND"));
        verify(goalRepository, never()).save(any());
    }
}
