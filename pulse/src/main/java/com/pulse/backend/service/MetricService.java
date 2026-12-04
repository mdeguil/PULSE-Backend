package com.pulse.backend.service;

import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.repository.MetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Progress indicators of the current user only (RG-PROG-01). */
@Service
@RequiredArgsConstructor
public class MetricService {

    private final MetricRepository metricRepository;

    /** No metric yet is an empty list, never an error (RG-PROG-03). */
    @Transactional(readOnly = true)
    public List<MetricResponse> list(String userId) {
        return metricRepository.findByUserId(userId).stream().map(MetricResponse::from).toList();
    }
}
