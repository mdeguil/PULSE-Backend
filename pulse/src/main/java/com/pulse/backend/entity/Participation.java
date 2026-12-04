package com.pulse.backend.entity;

import com.pulse.backend.enums.StatutParticipation;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "participation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Participation {

    /** Assigned id (e.g. part-001), not generated. */
    @Id
    private String participationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private Challenge challenge;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private LocalDateTime joinedAt;

    @Column(nullable = false)
    private double progressValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutParticipation status;
}
