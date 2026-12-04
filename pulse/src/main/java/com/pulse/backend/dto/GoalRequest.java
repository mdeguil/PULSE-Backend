package com.pulse.backend.dto;

import com.pulse.backend.enums.Categorie;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Goal creation or edition (RG-GOAL-02). The status is never set here: it changes only through the
 * suspend / close actions, and progress through {@code PUT .../progress}.
 */
public record GoalRequest(
        @NotNull Categorie category,
        @NotBlank @Size(max = 255) String label,
        @NotNull @Positive Double targetValue,
        @NotBlank @Size(max = 255) String unit,
        LocalDate startDate,
        LocalDate endDate) {
}
