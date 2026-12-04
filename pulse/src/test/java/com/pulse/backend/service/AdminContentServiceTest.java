package com.pulse.backend.service;

import com.pulse.backend.dto.AdminContentRequest;
import com.pulse.backend.dto.AdminContentResponse;
import com.pulse.backend.entity.Content;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.TypeContenu;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminContentServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 9, 0);
    private static final LocalDateTime PUBLISHED = LocalDateTime.of(2026, 1, 10, 8, 0);

    @Mock
    private ContentRepository contentRepository;

    private AdminContentService adminContentService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-03-01T09:00:00Z"), ZoneOffset.UTC);
        adminContentService = new AdminContentService(contentRepository, new IdGenerator(), clock);
    }

    @Test
    void createRecordsTheAdminAsAuthor() {
        when(contentRepository.save(any(Content.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminContentResponse response = adminContentService.create("adm-10001", request(StatutContenu.PUBLISHED));

        assertThat(response.contentId()).startsWith("cnt-");
        assertThat(response.authorId()).isEqualTo("adm-10001");
        assertThat(response.title()).isEqualTo("Préparer une marche active");
        assertThat(response.publishedAt()).isEqualTo(NOW);
        assertThat(response.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void draftHasNoPublicationDate() {
        when(contentRepository.save(any(Content.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminContentResponse response = adminContentService.create("adm-10001", request(StatutContenu.DRAFT));

        assertThat(response.publishedAt()).isNull();
    }

    @Test
    void editingPublishedContentKeepsPublicationDateAndAuthor() {
        when(contentRepository.findById("cnt-001")).thenReturn(Optional.of(existing(StatutContenu.PUBLISHED)));

        AdminContentResponse response = adminContentService.update("cnt-001", request(StatutContenu.PUBLISHED));

        assertThat(response.publishedAt()).isEqualTo(PUBLISHED);
        assertThat(response.updatedAt()).isEqualTo(NOW);
        assertThat(response.authorId()).isEqualTo("adm-10001");
        assertThat(response.type()).isEqualTo(TypeContenu.CONSEIL);
    }

    @Test
    void movingBackToDraftRemovesPublicationDate() {
        when(contentRepository.findById("cnt-001")).thenReturn(Optional.of(existing(StatutContenu.PUBLISHED)));

        AdminContentResponse response = adminContentService.update("cnt-001", request(StatutContenu.DRAFT));

        assertThat(response.status()).isEqualTo(StatutContenu.DRAFT);
        assertThat(response.publishedAt()).isNull();
    }

    @Test
    void publishingDraftSetsPublicationDate() {
        Content draft = existing(StatutContenu.DRAFT);
        draft.setPublishedAt(null);
        when(contentRepository.findById("cnt-001")).thenReturn(Optional.of(draft));

        AdminContentResponse response = adminContentService.update("cnt-001", request(StatutContenu.PUBLISHED));

        assertThat(response.publishedAt()).isEqualTo(NOW);
    }

    @Test
    void unknownContentIsNotFound() {
        when(contentRepository.findById("cnt-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminContentService.update("cnt-999", request(StatutContenu.DRAFT)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("NOT_FOUND"));
    }

    private static AdminContentRequest request(StatutContenu status) {
        return new AdminContentRequest("  Préparer une marche active ", TypeContenu.CONSEIL, Categorie.ACTIVITE, status);
    }

    private static Content existing(StatutContenu status) {
        return new Content("cnt-001", "Bien démarrer sa journée", TypeContenu.ARTICLE, Categorie.SOMMEIL,
                status, PUBLISHED, PUBLISHED, "adm-10001");
    }
}
