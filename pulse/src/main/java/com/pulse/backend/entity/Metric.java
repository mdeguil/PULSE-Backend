package com.pulse.backend.entity;

import com.pulse.backend.enums.TypeMetrique;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "metric")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Metric {

    /** Assigned id (e.g. met-001), not generated. */
    @Id
    private String metricId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeMetrique metricType;

    @Column(nullable = false)
    private String label;

    /** "value" is a reserved word in some SQL dialects. */
    @Column(name = "metric_value", nullable = false)
    private double value;

    @Column(nullable = false)
    private String unit;
}
