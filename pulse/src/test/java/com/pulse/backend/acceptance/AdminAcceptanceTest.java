package com.pulse.backend.acceptance;

import com.pulse.backend.dto.AdminChallengeRequest;
import com.pulse.backend.dto.AdminChallengeResponse;
import com.pulse.backend.dto.AdminContentRequest;
import com.pulse.backend.dto.AdminContentResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Content;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.enums.TypeContenu;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import com.pulse.backend.repository.ContentRepository;
import com.pulse.backend.repository.ParticipationRepository;
import com.pulse.backend.service.AdminChallengeService;
import com.pulse.backend.service.AdminContentService;
import com.pulse.backend.service.ChallengeService;
import com.pulse.backend.service.IdGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.LEA_ID;
import static com.pulse.backend.testdata.HacData.chl001;
import static com.pulse.backend.testdata.HacData.chl002;
import static com.pulse.backend.testdata.HacData.chl003;
import static com.pulse.backend.testdata.HacData.chl004;
import static com.pulse.backend.testdata.HacData.chl005;
import static com.pulse.backend.testdata.HacData.chl006;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** HAC-REC-001 §8.6 CT-ADM – functional administration (F6), business rules with HAC-DATA-001 data. */
@ExtendWith(MockitoExtension.class)
class AdminAcceptanceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-01T09:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ChallengeRepository challengeRepository;
    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private ContentRepository contentRepository;

    @Test
    @DisplayName("CT-ADM-01 – Léa lists chl-001 to chl-006 with title, category, status and period")
    void listChallenges() {
        when(challengeRepository.findAll())
                .thenReturn(List.of(chl001(), chl002(), chl003(), chl004(), chl005(), chl006()));

        List<AdminChallengeResponse> list = adminChallengeService().list();

        assertThat(list).extracting(AdminChallengeResponse::challengeId)
                .containsExactly("chl-001", "chl-002", "chl-003", "chl-004", "chl-005", "chl-006");
        assertThat(list).allSatisfy(c -> assertThat(c.startDate()).isNotNull().isBeforeOrEqualTo(c.endDate()));
    }

    @Test
    @DisplayName("CT-ADM-02 – 'Hydratation printemps' is created UPCOMING by Léa")
    void createChallenge() {
        when(challengeRepository.save(any(Challenge.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminChallengeResponse created = adminChallengeService().create(LEA_ID, springHydration(
                LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 14), StatutDefi.UPCOMING));

        assertThat(created.challengeId()).startsWith("chl-");
        assertThat(created.status()).isEqualTo(StatutDefi.UPCOMING);
        assertThat(created.createdBy()).isEqualTo(LEA_ID);
        assertThat(created.targetValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("CT-ADM-04 – an end date before the start date is refused before saving")
    void inconsistentPeriod() {
        assertThatThrownBy(() -> adminChallengeService().create(LEA_ID, springHydration(
                LocalDate.of(2026, 4, 14), LocalDate.of(2026, 4, 1), StatutDefi.UPCOMING)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR"));
        verify(challengeRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-ADM-05 – chl-006 target 30 -> 45 min/jour, also seen by a USER")
    void editChallenge() {
        Challenge chl006 = chl006();
        when(challengeRepository.findById("chl-006")).thenReturn(Optional.of(chl006));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-006", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

        adminChallengeService().update("chl-006", requestFrom(chl006, 45.0, chl006.getStatus()));

        assertThat(chl006.getTargetValue()).isEqualTo(45);
        assertThat(challengeService().get(ALEX_ID, "chl-006").targetValue()).isEqualTo(45);
    }

    @Test
    @DisplayName("CT-ADM-06 – chl-003 UPCOMING -> OPEN, then Alex can join it")
    void openChallengeThenJoin() {
        Challenge chl003 = chl003();
        when(challengeRepository.findById("chl-003")).thenReturn(Optional.of(chl003));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-003", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        when(participationRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        adminChallengeService().update("chl-003", requestFrom(chl003, chl003.getTargetValue(), StatutDefi.OPEN));

        assertThat(challengeService().join(ALEX_ID, "chl-003").created()).isTrue();
    }

    @Test
    @DisplayName("CT-ADM-07 / RG-ADM-06 – admin challenge view carries no participant or personal data")
    void noPersonalDataForAdmin() {
        assertThat(Arrays.stream(AdminChallengeResponse.class.getRecordComponents()).map(c -> c.getName()))
                .noneMatch(name -> name.toLowerCase().matches(".*(participant|progress|goal|preference|metric).*"));
    }

    @Test
    @DisplayName("CT-ADM-09 – a CONSEIL created as DRAFT has no publication date")
    void draftContent() {
        when(contentRepository.save(any(Content.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminContentResponse created = adminContentService().create(LEA_ID, new AdminContentRequest(
                "Marcher après le déjeuner", TypeContenu.CONSEIL, Categorie.ACTIVITE, StatutContenu.DRAFT));

        assertThat(created.status()).isEqualTo(StatutContenu.DRAFT);
        assertThat(created.publishedAt()).isNull();
    }

    @Test
    @DisplayName("CT-ADM-10 – DRAFT cnt-004 becomes PUBLISHED with a publication date")
    void publishContent() {
        Content cnt004 = new Content("cnt-004", "Idées de petit-déjeuner équilibré", TypeContenu.ARTICLE,
                Categorie.NUTRITION, StatutContenu.DRAFT, null, LocalDateTime.of(2026, 2, 1, 8, 0), LEA_ID);
        when(contentRepository.findById("cnt-004")).thenReturn(Optional.of(cnt004));

        AdminContentResponse published = adminContentService().update("cnt-004", new AdminContentRequest(
                cnt004.getTitle(), TypeContenu.ARTICLE, Categorie.NUTRITION, StatutContenu.PUBLISHED));

        assertThat(published.status()).isEqualTo(StatutContenu.PUBLISHED);
        assertThat(published.publishedAt()).isEqualTo(LocalDateTime.of(2026, 3, 1, 9, 0));
        assertThat(cnt004.getStatus()).isEqualTo(StatutContenu.PUBLISHED);
    }

    private AdminChallengeService adminChallengeService() {
        return new AdminChallengeService(challengeRepository, new IdGenerator());
    }

    private ChallengeService challengeService() {
        return new ChallengeService(challengeRepository, participationRepository, new IdGenerator(), CLOCK);
    }

    private AdminContentService adminContentService() {
        return new AdminContentService(contentRepository, new IdGenerator(), CLOCK);
    }

    private static AdminChallengeRequest springHydration(LocalDate start, LocalDate end, StatutDefi status) {
        return new AdminChallengeRequest("Hydratation printemps", Categorie.HYDRATATION,
                "Boire 2 L d'eau par jour", start, end, 2.0, "L/jour", status);
    }

    private static AdminChallengeRequest requestFrom(Challenge c, Double target, StatutDefi status) {
        return new AdminChallengeRequest(c.getTitle(), c.getCategory(), c.getDescription(), c.getStartDate(),
                c.getEndDate(), target, c.getUnit(), status);
    }
}
