package com.pulse.backend.dto;

import com.pulse.backend.entity.Goal;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;

import java.time.LocalDate;

public record GoalResponse(
        String goalId,
        Categorie category,
        String label,
        double targetValue,
        double currentValue,
        String unit,
        StatutObjectif status,
        LocalDate startDate,
        LocalDate endDate) {

    public static GoalResponse from(Goal goal) {
        return new GoalResponse(
                goal.getGoalId(),
                goal.getCategory(),
                goal.getLabel(),
                goal.getTargetValue(),
                goal.getCurrentValue(),
                goal.getUnit(),
                goal.getStatus(),
                goal.getStartDate(),
                goal.getEndDate());
    }
}
