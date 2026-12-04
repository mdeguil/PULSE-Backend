package com.pulse.backend.acceptance;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.controller.AdminChallengeController;
import com.pulse.backend.controller.AdminContentController;
import com.pulse.backend.controller.ChallengeController;
import com.pulse.backend.controller.GoalController;
import com.pulse.backend.controller.MeController;
import com.pulse.backend.controller.MetricController;
import com.pulse.backend.controller.ParticipationController;
import com.pulse.backend.controller.PreferenceController;
import com.pulse.backend.controller.ProgressController;
import com.pulse.backend.service.AdminChallengeService;
import com.pulse.backend.service.AdminContentService;
import com.pulse.backend.service.ChallengeService;
import com.pulse.backend.service.GoalService;
import com.pulse.backend.service.MetricService;
import com.pulse.backend.service.ParticipationService;
import com.pulse.backend.service.PreferenceService;
import com.pulse.backend.service.ProgressService;
import com.pulse.backend.testdata.HacData;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Web layer of every PULSE controller, with the real AuthInterceptor, role check, validation and error handler.
 * Services and the auth service are mocked; the test accounts of HAC-REC-001 §6.2 are recognised.
 * Shared by the acceptance web tests so Spring builds the context once.
 */
@WebMvcTest(controllers = {GoalController.class, PreferenceController.class, MetricController.class,
        ParticipationController.class, ChallengeController.class, AdminChallengeController.class,
        AdminContentController.class, MeController.class, ProgressController.class})
abstract class AcceptanceWebTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected AuthClient authClient;
    @MockitoBean
    protected GoalService goalService;
    @MockitoBean
    protected PreferenceService preferenceService;
    @MockitoBean
    protected MetricService metricService;
    @MockitoBean
    protected ParticipationService participationService;
    @MockitoBean
    protected ChallengeService challengeService;
    @MockitoBean
    protected AdminChallengeService adminChallengeService;
    @MockitoBean
    protected AdminContentService adminContentService;
    @MockitoBean
    protected ProgressService progressService;

    @BeforeEach
    void recogniseTestAccounts() {
        HacData.stubTokens(authClient);
    }

    /** No business service was reached: the request was stopped by authentication, role check or validation. */
    protected void verifyNoServiceCalled() {
        verifyNoInteractions(goalService, preferenceService, metricService, participationService,
                challengeService, adminChallengeService, adminContentService, progressService);
    }
}
