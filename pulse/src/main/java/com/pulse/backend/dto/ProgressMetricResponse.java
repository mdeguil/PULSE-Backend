package com.pulse.backend.dto;

import com.pulse.backend.enums.TypeMetrique;

import java.time.LocalDate;

/**
 * One indicator of the progress summary. When the user has no data for this type, {@code available} is
 * {@code false} and the other fields are {@code null}: an explicit empty entry, never an error (RG-PROG-03).
 */
public record ProgressMetricResponse(
        TypeMetrique metricType,
        boolean available,
        String metricId,
        String label,
        Double value,
        String unit,
        LocalDate periodStart,
        LocalDate periodEnd) {

    public static ProgressMetricResponse of(MetricResponse metric) {
        return new ProgressMetricResponse(metric.metricType(), true, metric.metricId(), metric.label(),
                metric.value(), metric.unit(), metric.periodStart(), metric.periodEnd());
    }

    public static ProgressMetricResponse missing(TypeMetrique metricType) {
        return new ProgressMetricResponse(metricType, false, null, null, null, null, null, null);
    }
}
