package com.pulse.backend.entity;

import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "preference")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Preference {

    /** Assigned id (e.g. pref-001), not generated. */
    @Id
    private String preferenceId;

    /** userId returned by the auth service (e.g. usr-10027). */
    @Column(nullable = false, unique = true)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categorie priorityTheme;

    @Column(nullable = false)
    private boolean notifications;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FrequenceRappel reminderFrequency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MomentPrefere preferredTime;

    @Column(nullable = false)
    private boolean challengeParticipation;
}
