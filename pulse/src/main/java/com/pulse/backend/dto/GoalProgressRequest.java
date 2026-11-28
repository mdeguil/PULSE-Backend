package com.pulse.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** New progress value of a goal; never negative (RG-GOAL-08). */
public record GoalProgressRequest(@NotNull @PositiveOrZero Double currentValue) {
}
