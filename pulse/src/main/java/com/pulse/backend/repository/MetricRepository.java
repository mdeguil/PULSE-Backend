package com.pulse.backend.repository;

import com.pulse.backend.entity.Metric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MetricRepository extends JpaRepository<Metric, String> {

    List<Metric> findByUserId(String userId);
}
