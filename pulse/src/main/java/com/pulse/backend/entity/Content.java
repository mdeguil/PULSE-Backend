package com.pulse.backend.entity;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.StatutContenu;
import com.pulse.backend.enums.TypeContenu;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "content")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Content {

    /** Assigned id (e.g. cnt-001), not generated. */
    @Id
    private String contentId;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeContenu type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categorie category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutContenu status;

    /** Null until the content is published. */
    private LocalDateTime publishedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /** External id of the author. */
    @Column(nullable = false)
    private String authorId;
}
