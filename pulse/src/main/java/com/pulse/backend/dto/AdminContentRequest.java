package com.pulse.backend.dto;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.TypeContenu;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Content creation or edition by a functional admin (US-ADM-04, RG-ADM-04). */
public record AdminContentRequest(
        @NotBlank @Size(max = 255) String title,
        @NotNull TypeContenu type,
        @NotNull Categorie category,
        @NotNull StatutContenu status) {
}
