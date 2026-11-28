package com.pulse.backend.repository;

import com.pulse.backend.entity.Goal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, String> {

    List<Goal> findByUserId(String userId);

    Optional<Goal> findByGoalIdAndUserId(String goalId, String userId);
}
