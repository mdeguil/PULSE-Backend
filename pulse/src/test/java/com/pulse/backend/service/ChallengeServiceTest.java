package com.pulse.backend.service;

import com.pulse.backend.dto.ChallengeResponse;
import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import com.pulse.backend.repository.ParticipationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChallengeServiceTest {

    private static final String USER_ID = "usr-10027";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-02-12T08:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ChallengeRepository challengeRepository;
    @Mock
    private ParticipationRepository participationRepository;

    private ChallengeService challengeService;

    @BeforeEach
    void setUp() {
        challengeService = new ChallengeService(challengeRepository, participationRepository, new IdGenerator(), CLOCK);
    }

    @Test
    void joinOpenChallengeCreatesActiveParticipation() {
        Challenge challenge = challenge("chl-005", StatutDefi.OPEN);
        when(challengeRepository.findById("chl-005")).thenReturn(Optional.of(challenge));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-005", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        when(participationRepository.saveAndFlush(any(Participation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChallengeService.JoinResult result = challengeService.join(USER_ID, "chl-005");

        assertThat(result.created()).isTrue();
        assertThat(result.participation().status()).isEqualTo(StatutParticipation.ACTIVE);
        assertThat(result.participation().progressValue()).isZero();
        assertThat(result.participation().joinedAt()).isEqualTo(LocalDateTime.of(2026, 2, 12, 8, 0));
    }

    @Test
    void joiningTwiceReturnsTheExistingParticipation() {
        Challenge challenge = challenge("chl-001", StatutDefi.OPEN);
        Participation active = participation(challenge, StatutParticipation.ACTIVE);
        when(challengeRepository.findById("chl-001")).thenReturn(Optional.of(challenge));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-001", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.of(active));

        ChallengeService.JoinResult result = challengeService.join(USER_ID, "chl-001");

        assertThat(result.created()).isFalse();
        assertThat(result.participation().participationId()).isEqualTo("part-001");
        verify(participationRepository, never()).saveAndFlush(any());
    }

    @Test
    void upcomingAndClosedChallengesCannotBeJoined() {
        for (StatutDefi status : List.of(StatutDefi.UPCOMING, StatutDefi.CLOSED)) {
            when(challengeRepository.findById("chl-x")).thenReturn(Optional.of(challenge("chl-x", status)));
            when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-x", USER_ID,
                    StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> challengeService.join(USER_ID, "chl-x"))
                    .isInstanceOfSatisfying(ApiException.class,
                            e -> assertThat(e.getCode()).isEqualTo("CHALLENGE_NOT_JOINABLE"));
        }
    }

    @Test
    void concurrentDuplicateJoinIsRejectedByTheUniqueIndex() {
        when(challengeRepository.findById("chl-005")).thenReturn(Optional.of(challenge("chl-005", StatutDefi.OPEN)));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-005", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        when(participationRepository.saveAndFlush(any(Participation.class)))
                .thenThrow(new DataIntegrityViolationException("uq_participation_active"));

        assertThatThrownBy(() -> challengeService.join(USER_ID, "chl-005"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("PARTICIPATION_ALREADY_ACTIVE"));
    }

    @Test
    void leaveSetsTheActiveParticipationToLeft() {
        Challenge challenge = challenge("chl-001", StatutDefi.OPEN);
        Participation active = participation(challenge, StatutParticipation.ACTIVE);
        when(challengeRepository.findById("chl-001")).thenReturn(Optional.of(challenge));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-001", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.of(active));

        ParticipationResponse response = challengeService.leave(USER_ID, "chl-001");

        assertThat(response.status()).isEqualTo(StatutParticipation.LEFT);
        assertThat(active.getStatus()).isEqualTo(StatutParticipation.LEFT);
    }

    /** Decision D1: the LEFT participation is kept as history and a new ACTIVE one is created. */
    @Test
    void rejoiningAfterLeftCreatesANewParticipation() {
        Challenge challenge = challenge("chl-002", StatutDefi.OPEN);
        Participation left = participation(challenge, StatutParticipation.LEFT);
        when(challengeRepository.findById("chl-002")).thenReturn(Optional.of(challenge));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-002", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());
        // The LEFT participation is visible through every lookup, so reactivating it would be possible.
        lenient().when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-002", USER_ID,
                StatutParticipation.LEFT)).thenReturn(Optional.of(left));
        lenient().when(participationRepository.findByUserId(USER_ID)).thenReturn(List.of(left));
        lenient().when(participationRepository.findByChallengeChallengeId("chl-002")).thenReturn(List.of(left));
        when(participationRepository.saveAndFlush(any(Participation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChallengeService.JoinResult result = challengeService.join(USER_ID, "chl-002");

        ArgumentCaptor<Participation> saved = ArgumentCaptor.forClass(Participation.class);
        verify(participationRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue()).isNotSameAs(left);
        assertThat(saved.getValue().getParticipationId()).isNotEqualTo("part-001");
        assertThat(saved.getValue().getStatus()).isEqualTo(StatutParticipation.ACTIVE);
        assertThat(saved.getValue().getProgressValue()).isZero();
        assertThat(result.created()).isTrue();
        assertThat(left.getStatus()).isEqualTo(StatutParticipation.LEFT);
        assertThat(left.getProgressValue()).isEqualTo(7800);
    }

    @Test
    void leaveWithoutActiveParticipationIsAConflict() {
        when(challengeRepository.findById("chl-002")).thenReturn(Optional.of(challenge("chl-002", StatutDefi.OPEN)));
        when(participationRepository.findByChallengeChallengeIdAndUserIdAndStatus("chl-002", USER_ID,
                StatutParticipation.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> challengeService.leave(USER_ID, "chl-002"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("PARTICIPATION_NOT_ACTIVE"));
    }

    @Test
    void listShowsOnlyTheCurrentUsersParticipation() {
        Challenge joined = challenge("chl-001", StatutDefi.OPEN);
        Challenge open = challenge("chl-005", StatutDefi.OPEN);
        Challenge upcoming = challenge("chl-003", StatutDefi.UPCOMING);
        when(challengeRepository.findAll()).thenReturn(List.of(joined, open, upcoming));
        when(participationRepository.findByUserIdAndStatus(USER_ID, StatutParticipation.ACTIVE))
                .thenReturn(List.of(participation(joined, StatutParticipation.ACTIVE)));

        List<ChallengeResponse> list = challengeService.list(USER_ID);

        assertThat(list).extracting(ChallengeResponse::joined).containsExactly(true, false, false);
        assertThat(list).extracting(ChallengeResponse::joinable).containsExactly(false, true, false);
        assertThat(list.get(0).myProgressValue()).isEqualTo(7800.0);
        assertThat(list.get(1).myProgressValue()).isNull();
    }

    private static Challenge challenge(String id, StatutDefi status) {
        return new Challenge(id, "Challenge " + id, Categorie.ACTIVITE, "Description",
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), 10000, "steps/day", status, "adm-10001");
    }

    private static Participation participation(Challenge challenge, StatutParticipation status) {
        return new Participation("part-001", challenge, USER_ID, LocalDateTime.of(2026, 2, 1, 0, 0), 7800, status);
    }
}
