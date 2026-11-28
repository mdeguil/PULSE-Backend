package com.pulse.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Starts the full context against the real database (schema validation included).
 * Runs only when DB_URL is set, so that unit tests do not need a database.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class PulseBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
