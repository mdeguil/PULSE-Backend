package com.pulse.backend.dto;

import com.pulse.backend.entity.Content;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.TypeContenu;

import java.time.LocalDateTime;

/** Content as seen by an admin. {@code publishedAt} is null while the content is a DRAFT (RG-ADM-05). */
public record AdminContentResponse(
        String contentId,
        String title,
        TypeContenu type,
        Categorie category,
        StatutContenu status,
        LocalDateTime publishedAt,
        LocalDateTime updatedAt,
        String authorId) {

    public static AdminContentResponse from(Content content) {
        return new AdminContentResponse(
                content.getContentId(),
                content.getTitle(),
                content.getType(),
                content.getCategory(),
                content.getStatus(),
                content.getPublishedAt(),
                content.getUpdatedAt(),
                content.getAuthorId());
    }
}
