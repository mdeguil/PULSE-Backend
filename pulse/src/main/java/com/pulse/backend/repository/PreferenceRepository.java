package com.pulse.backend.repository;

import com.pulse.backend.entity.Preference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PreferenceRepository extends JpaRepository<Preference, String> {

    Optional<Preference> findByUserId(String userId);
}
