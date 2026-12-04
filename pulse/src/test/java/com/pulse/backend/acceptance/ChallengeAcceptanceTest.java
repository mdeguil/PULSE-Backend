package com.pulse.backend.acceptance;

import com.pulse.backend.dto.ChallengeResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import com.pulse.backend.repository.ParticipationRepository;
import com.pulse.backend.service.ChallengeService;
import com.pulse.backend.service.IdGenerator;
import com.pulse.backend.service.ParticipationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static com.pulse.backend.testdata.HacData.ALEX_ID;
import static com.pulse.backend.testdata.HacData.chl001;
import static com.pulse.backend.testdata.HacData.chl002;
import static com.pulse.backend.testdata.HacData.chl003;
import static com.pulse.backend.testdata.HacData.chl004;
import static com.pulse.backend.testdata.HacData.chl005;
import static com.pulse.backend.testdata.HacData.chl006;
import static com.pulse.backend.testdata.HacData.part001;
import static com.pulse.backend.testdata.HacData.part007;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** HAC-REC-001 §8.4 CT-CHAL – collective challenges (F4), business rules with HAC-DATA-001 data. */
@ExtendWith(MockitoExtension.class)
class ChallengeAcceptanceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-02-16T08:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ChallengeRepository challengeRepository;
    @Mock
    private ParticipationRepository participationRepository;

    private ChallengeService challengeService;
    private ParticipationService participationService;

    @BeforeEach
    void setUp() {
        challengeService = new ChallengeService(challengeRepository, participationRepository, new IdGenerator(),
                CLOCK);
        participationService = new ParticipationService(participationRepository);
    }

    @Test
    @DisplayName("CT-CHAL-01/02 – six challenges, every status, 'join' only on OPEN ones Alex has not joined")
    void listAndStatuses() {
        Challenge chl001 = chl001();
        when(challengeRepository.findAll())
                .thenReturn(List.of(chl001, chl002(), chl003(), chl004(), chl005(), chl006()));
        when(participationRepository.findByUserIdAndStatus(ALEX_ID, StatutParticipation.ACTIVE))
                .thenReturn(List.of(part001(chl001)));

        List<ChallengeResponse> list = challengeService.list(ALEX_ID);

        assertThat(list).extracting(ChallengeResponse::status).containsExactly(StatutDefi.OPEN, StatutDefi.OPEN,
                StatutDefi.UPCOMING, StatutDefi.CLOSED, StatutDefi.OPEN, StatutDefi.UPCOMING);
        assertThat(list).extracting(ChallengeResponse::joinable)
                .containsExactly(false, true, false, false, true, false);
    }

    @Test
    @DisplayName("CT-CHAL-03/08 – chl-001 detail: 10 000 pas/jour in February, Alex's own progress 7 800")
    void detailWithOwnProgress() {
        Challenge chl001 = chl001();
        when(challengeRepository.findById("chl-001")).thenReturn(Optional.of(chl001));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-001", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.of(part001(chl001)));

        ChallengeResponse detail = challengeService.get(ALEX_ID, "chl-001");

        assertThat(detail.targetValue()).isEqualTo(10000);
        assertThat(detail.startDate()).hasMonthValue(2).hasDayOfMonth(1);
        assertThat(detail.endDate()).hasDayOfMonth(28);
        assertThat(detail.joined()).isTrue();
        assertThat(detail.myProgressValue()).isEqualTo(7800);
    }

    @Test
    @DisplayName("CT-CHAL-08 / RG-PROG-04 – a challenge exposes no other participant and no ranking")
    void noOtherParticipantExposed() {
        assertThat(Arrays.stream(ChallengeResponse.class.getRecordComponents()).map(c -> c.getName()))
                .noneMatch(name -> name.toLowerCase().matches(".*(participant|rank|user|leader).*"));
    }

    @Test
    @DisplayName("CT-CHAL-04 – Alex joins OPEN chl-005: one ACTIVE participation for usr-10027")
    void joinOpenChallenge() {
        when(challengeRepository.findById("chl-005")).thenReturn(Optional.of(chl005()));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-005", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        when(participationRepository.saveAndFlush(any(Participation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChallengeService.JoinResult result = challengeService.join(ALEX_ID, "chl-005");

        assertThat(result.created()).isTrue();
        assertThat(result.participation().challengeId()).isEqualTo("chl-005");
        assertThat(result.participation().status()).isEqualTo(StatutParticipation.ACTIVE);
        verify(participationRepository).saveAndFlush(
                argThat(p -> ALEX_ID.equals(p.getUserId())));
    }

    @Test
    @DisplayName("CT-CHAL-05 – joining chl-001 twice keeps the single active participation part-001")
    void duplicateJoin() {
        Challenge chl001 = chl001();
        when(challengeRepository.findById("chl-001")).thenReturn(Optional.of(chl001));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-001", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.of(part001(chl001)));

        ChallengeService.JoinResult first = challengeService.join(ALEX_ID, "chl-001");
        ChallengeService.JoinResult second = challengeService.join(ALEX_ID, "chl-001");

        assertThat(first.created()).isFalse();
        assertThat(second.created()).isFalse();
        assertThat(second.participation().participationId()).isEqualTo("part-001");
        verify(participationRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("CT-CHAL-06 – CLOSED chl-004 cannot be joined, nothing is created")
    void closedChallengeRefused() {
        assertNotJoinable(chl004());
    }

    @Test
    @DisplayName("CT-CHAL-07 – UPCOMING chl-003 cannot be joined, nothing is created")
    void upcomingChallengeRefused() {
        assertNotJoinable(chl003());
    }

    @Test
    @DisplayName("CT-CHAL-09 – leaving sets the participation to LEFT")
    void leave() {
        Challenge chl005 = chl005();
        Participation joined = new Participation("part-new", chl005, ALEX_ID, null, 0, StatutParticipation.ACTIVE);
        when(challengeRepository.findById("chl-005")).thenReturn(Optional.of(chl005));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-005", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.of(joined));

        assertThat(challengeService.leave(ALEX_ID, "chl-005").status()).isEqualTo(StatutParticipation.LEFT);
        assertThat(joined.getStatus()).isEqualTo(StatutParticipation.LEFT);
    }

    @Test
    @DisplayName("CT-CHAL-10 – back after LEFT on chl-002: accepted with a new ACTIVE participation, nothing else touched (D1)")
    void rejoinAfterLeft() {
        when(challengeRepository.findById("chl-002")).thenReturn(Optional.of(chl002()));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-002", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        when(participationRepository.saveAndFlush(any(Participation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChallengeService.JoinResult result = challengeService.join(ALEX_ID, "chl-002");

        ArgumentCaptor<Participation> saved = ArgumentCaptor.forClass(Participation.class);
        verify(participationRepository).findByChallengeChallengeIdAndUserIdAndStatus("chl-002", ALEX_ID,
                StatutParticipation.ACTIVE);
        verify(participationRepository).saveAndFlush(saved.capture());
        verifyNoMoreInteractions(participationRepository);
        assertThat(result.created()).isTrue();
        assertThat(saved.getValue().getParticipationId()).startsWith("part-").isNotEqualTo("part-006");
        assertThat(saved.getValue().getUserId()).isEqualTo(ALEX_ID);
        assertThat(saved.getValue().getStatus()).isEqualTo(StatutParticipation.ACTIVE);
    }

    @Test
    @DisplayName("CT-CHAL-11 – COMPLETED part-007 is in Alex's history; leaving chl-004 is 409 PARTICIPATION_NOT_ACTIVE")
    void completedParticipation() {
        Challenge chl004 = chl004();
        when(participationRepository.findByUserIdOrderByJoinedAtDesc(ALEX_ID))
                .thenReturn(List.of(part007(chl004)));
        when(challengeRepository.findById("chl-004")).thenReturn(Optional.of(chl004));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-004", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

        assertThat(participationService.listMine(ALEX_ID)).extracting(ParticipationResponse::status)
                .containsExactly(StatutParticipation.COMPLETED);
        assertThatThrownBy(() -> challengeService.leave(ALEX_ID, "chl-004"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("PARTICIPATION_NOT_ACTIVE"));
    }

    @Test
    @DisplayName("CT-CHAL-12 – Alex cannot leave chl-001 through Samira's part-002: 409, lookup scoped to Alex")
    void participationOfAnotherUser() {
        when(challengeRepository.findById("chl-001")).thenReturn(Optional.of(chl001()));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-001", ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> challengeService.leave(ALEX_ID, "chl-001"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("PARTICIPATION_NOT_ACTIVE"));
        // The only lookup uses the token user: Samira's part-002 can never be reached, nothing is saved.
        verify(participationRepository).findByChallengeChallengeIdAndUserIdAndStatus("chl-001", ALEX_ID,
                StatutParticipation.ACTIVE);
        verifyNoMoreInteractions(participationRepository);
    }

    private void assertNotJoinable(Challenge challenge) {
        String id = challenge.getChallengeId();
        when(challengeRepository.findById(id)).thenReturn(Optional.of(challenge));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus(id, ALEX_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> challengeService.join(ALEX_ID, id))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("CHALLENGE_NOT_JOINABLE"));
        verify(participationRepository, never()).saveAndFlush(any());
    }
}
