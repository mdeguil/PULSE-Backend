package com.pulse.backend.entity;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutObjectif;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "goal")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Goal {

    /** Assigned id (e.g. goal-001), not generated. */
    @Id
    private String goalId;

    /** Owner of the goal (RG-GOAL-01). */
    @Column(nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categorie category;

    @Column(nullable = false)
    private String label;

    /** Must be strictly positive (RG-GOAL-02). */
    @Column(nullable = false)
    private double targetValue;

    /** Must never be negative (RG-GOAL-08). */
    @Column(nullable = false)
    private double currentValue;

    @Column(nullable = false)
    private String unit;

    /** ACTIVE on creation (RG-GOAL-03). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutObjectif status;

    private LocalDate startDate;

    private LocalDate endDate;
}
