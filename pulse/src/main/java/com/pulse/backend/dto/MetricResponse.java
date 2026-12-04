package com.pulse.backend.dto;

import com.pulse.backend.entity.Metric;
import com.pulse.backend.enums.TypeMetrique;

import java.time.LocalDate;

public record MetricResponse(
        String metricId,
        TypeMetrique metricType,
        String label,
        double value,
        String unit,
        LocalDate periodStart,
        LocalDate periodEnd) {

    public static MetricResponse from(Metric metric) {
        return new MetricResponse(
                metric.getMetricId(),
                metric.getMetricType(),
                metric.getLabel(),
                metric.getValue(),
                metric.getUnit(),
                metric.getPeriodStart(),
                metric.getPeriodEnd());
    }
}
