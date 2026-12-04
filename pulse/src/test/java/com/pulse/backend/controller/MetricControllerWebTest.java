package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.MetricResponse;
import com.pulse.backend.enums.TypeMetrique;
import com.pulse.backend.service.MetricService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Valid answer of GET /api/v1/me/metrics: the metrics of the user in the token. */
@WebMvcTest(controllers = MetricController.class)
class MetricControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthClient authClient;
    @MockitoBean
    private MetricService metricService;

    @BeforeEach
    void setUp() {
        when(authClient.me("user-token")).thenReturn(new AuthenticatedUser("usr-10027",
                "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER));
    }

    @Test
    void userGetsOwnMetrics() throws Exception {
        when(metricService.list("usr-10027")).thenReturn(List.of(new MetricResponse("met-001",
                TypeMetrique.WEEKLY_ACTIVE_DAYS, "Active days", 4, "days",
                LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 8))));

        mockMvc.perform(get("/api/v1/me/metrics").header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].metricId").value("met-001"))
                .andExpect(jsonPath("$[0].metricType").value("WEEKLY_ACTIVE_DAYS"))
                .andExpect(jsonPath("$[0].value").value(4.0));
    }
}
