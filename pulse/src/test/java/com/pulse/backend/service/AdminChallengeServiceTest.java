package com.pulse.backend.service;

import com.pulse.backend.dto.AdminChallengeRequest;
import com.pulse.backend.dto.AdminChallengeResponse;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ChallengeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminChallengeServiceTest {

    @Mock
    private ChallengeRepository challengeRepository;

    private AdminChallengeService adminChallengeService;

    @BeforeEach
    void setUp() {
        adminChallengeService = new AdminChallengeService(challengeRepository, new IdGenerator());
    }

    @Test
    void createRecordsTheAdminAsCreator() {
        when(challengeRepository.save(any(Challenge.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminChallengeResponse response = adminChallengeService.create("adm-10001",
                request(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 7), StatutDefi.UPCOMING));

        assertThat(response.createdBy()).isEqualTo("adm-10001");
        assertThat(response.status()).isEqualTo(StatutDefi.UPCOMING);
        assertThat(response.challengeId()).startsWith("chl-");
    }

    @Test
    void periodEndingBeforeItStartsIsRejected() {
        assertThatThrownBy(() -> adminChallengeService.create("adm-10001",
                request(LocalDate.of(2026, 3, 7), LocalDate.of(2026, 3, 1), StatutDefi.OPEN)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR"));
        verify(challengeRepository, never()).save(any());
    }

    @Test
    void updateChangesStatusAndFields() {
        Challenge existing = new Challenge("chl-003", "Old", Categorie.SOMMEIL, "Old description",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 8), 7, "h/night", StatutDefi.UPCOMING, "adm-10001");
        when(challengeRepository.findById("chl-003")).thenReturn(Optional.of(existing));

        AdminChallengeResponse response = adminChallengeService.update("chl-003",
                request(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 8), StatutDefi.OPEN));

        assertThat(response.status()).isEqualTo(StatutDefi.OPEN);
        assertThat(response.title()).isEqualTo("Sleep week");
        assertThat(response.createdBy()).isEqualTo("adm-10001");
    }

    @Test
    void updatingAnUnknownChallengeIsNotFound() {
        when(challengeRepository.findById("chl-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminChallengeService.update("chl-999",
                request(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 8), StatutDefi.OPEN)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private static AdminChallengeRequest request(LocalDate start, LocalDate end, StatutDefi status) {
        return new AdminChallengeRequest(" Sleep week ", Categorie.SOMMEIL, "Sleep at least 7 hours a night",
                start, end, 7.0, "h/night", status);
    }
}
