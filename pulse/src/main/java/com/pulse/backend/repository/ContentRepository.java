package com.pulse.backend.repository;

import com.pulse.backend.entity.Content;
import com.pulse.backend.enums.StatutContenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContentRepository extends JpaRepository<Content, String> {

    List<Content> findByStatus(StatutContenu status);
}
