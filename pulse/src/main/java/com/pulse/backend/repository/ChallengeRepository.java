package com.pulse.backend.repository;

import com.pulse.backend.entity.Challenge;
import com.pulse.backend.enums.StatutDefi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChallengeRepository extends JpaRepository<Challenge, String> {

    List<Challenge> findByStatus(StatutDefi status);
}
