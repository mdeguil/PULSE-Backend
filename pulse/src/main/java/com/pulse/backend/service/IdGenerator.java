package com.pulse.backend.service;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ids of records created at runtime. Fixture records keep their HAC-DATA-001 ids (chl-001, goal-001, ...).
 * Provisional format {@code <prefix>-<uuid>}: decision D6 in docs/decisions.md is still open,
 * and this is the only place to change it.
 */
@Component
public class IdGenerator {

    public String newId(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
