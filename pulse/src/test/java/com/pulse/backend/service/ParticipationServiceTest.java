package com.pulse.backend.service;

import com.pulse.backend.dto.ParticipationResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.repository.ParticipationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipationServiceTest {

    private static final String USER_ID = "usr-10027";

    @Mock
    private ParticipationRepository participationRepository;

    @InjectMocks
    private ParticipationService participationService;

    @Test
    void listMineKeepsHistoryAfterLeftAndRejoin() {
        Challenge challenge = new Challenge("chl-002", "Challenge chl-002", Categorie.HYDRATATION, "Description",
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), 2, "L/day", StatutDefi.OPEN, "adm-10001");
        Participation rejoined = new Participation("part-002", challenge, USER_ID,
                LocalDateTime.of(2026, 2, 10, 9, 0), 0, StatutParticipation.ACTIVE);
        Participation left = new Participation("part-001", challenge, USER_ID,
                LocalDateTime.of(2026, 2, 2, 9, 0), 1.5, StatutParticipation.LEFT);
        when(participationRepository.findByUserIdOrderByJoinedAtDesc(USER_ID)).thenReturn(List.of(rejoined, left));

        List<ParticipationResponse> list = participationService.listMine(USER_ID);

        assertThat(list).extracting(ParticipationResponse::participationId).containsExactly("part-002", "part-001");
        assertThat(list).extracting(ParticipationResponse::status)
                .containsExactly(StatutParticipation.ACTIVE, StatutParticipation.LEFT);
        assertThat(list.get(1).challengeTitle()).isEqualTo("Challenge chl-002");
        assertThat(list.get(1).progressValue()).isEqualTo(1.5);
    }

    @Test
    void noParticipationIsAnEmptyList() {
        when(participationRepository.findByUserIdOrderByJoinedAtDesc(USER_ID)).thenReturn(List.of());

        assertThat(participationService.listMine(USER_ID)).isEmpty();
    }
}
