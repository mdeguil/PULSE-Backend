package com.pulse.backend.service;

import com.pulse.backend.dto.AdminContentRequest;
import com.pulse.backend.dto.AdminContentResponse;
import com.pulse.backend.entity.Content;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.exception.ApiException;
import com.pulse.backend.repository.ContentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Content management by a functional admin (US-ADM-04, RG-ADM-04, RG-ADM-05). */
@Service
@RequiredArgsConstructor
public class AdminContentService {

    private final ContentRepository contentRepository;
    private final IdGenerator idGenerator;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AdminContentResponse> list() {
        return contentRepository.findAll(Sort.by("contentId")).stream().map(AdminContentResponse::from).toList();
    }

    @Transactional
    public AdminContentResponse create(String adminUserId, AdminContentRequest request) {
        Content content = new Content();
        content.setContentId(idGenerator.newId("cnt"));
        content.setAuthorId(adminUserId);
        applyFields(content, request);
        return AdminContentResponse.from(contentRepository.save(content));
    }

    /** The author stays the admin who created the content. */
    @Transactional
    public AdminContentResponse update(String contentId, AdminContentRequest request) {
        Content content = contentRepository.findById(contentId)
                .orElseThrow(() -> ApiException.notFound("Content not found"));
        applyFields(content, request);
        return AdminContentResponse.from(content);
    }

    /**
     * RG-ADM-05: a DRAFT is not published, so it has no publication date. The first publication sets it;
     * editing a content that is already published keeps the original date.
     */
    private void applyFields(Content content, AdminContentRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        content.setTitle(request.title().trim());
        content.setType(request.type());
        content.setCategory(request.category());
        content.setStatus(request.status());
        if (request.status() == StatutContenu.DRAFT) {
            content.setPublishedAt(null);
        } else if (content.getPublishedAt() == null) {
            content.setPublishedAt(now);
        }
        content.setUpdatedAt(now);
    }
}
