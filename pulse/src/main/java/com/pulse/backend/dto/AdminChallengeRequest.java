package com.pulse.backend.dto;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Challenge creation or edition by a functional admin (RG-ADM-02, RG-ADM-03). */
public record AdminChallengeRequest(
        @NotBlank @Size(max = 255) String title,
        @NotNull Categorie category,
        @NotBlank @Size(max = 1000) String description,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @Positive Double targetValue,
        @NotBlank @Size(max = 255) String unit,
        @NotNull StatutDefi status) {
}
