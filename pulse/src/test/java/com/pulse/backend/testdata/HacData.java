package com.pulse.backend.testdata;

import com.pulse.backend.auth.client.AuthClient;
import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.entity.Challenge;
import com.pulse.backend.entity.Goal;
import com.pulse.backend.entity.Metric;
import com.pulse.backend.entity.Participation;
import com.pulse.backend.entity.Preference;
import com.pulse.backend.enums.Categorie;
import com.pulse.backend.enums.FrequenceRappel;
import com.pulse.backend.enums.MomentPrefere;
import com.pulse.backend.enums.StatutDefi;
import com.pulse.backend.enums.StatutObjectif;
import com.pulse.backend.enums.StatutParticipation;
import com.pulse.backend.enums.TypeMetrique;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.Mockito.lenient;

/**
 * HAC-DATA-001 records used by the acceptance test book HAC-REC-001 (§6.2 test accounts, §6.3 reference data),
 * copied from db/pulse.sql. Each call returns a new object, so a test can change it freely.
 */
public final class HacData {

    public static final String ALEX_ID = "usr-10027";
    public static final String SAMIRA_ID = "usr-10028";
    public static final String MEHDI_ID = "usr-10031";
    public static final String LEA_ID = "adm-10001";

    public static final String ALEX_TOKEN = "Bearer alex-token";
    public static final String LEA_TOKEN = "Bearer lea-token";

    public static final AuthenticatedUser ALEX = new AuthenticatedUser(ALEX_ID,
            "alex.martin@demo.healthaicoach.fr", "Alex Martin", Role.USER);
    public static final AuthenticatedUser LEA = new AuthenticatedUser(LEA_ID,
            "lea.bernard@demo.healthaicoach.fr", "Léa Bernard", Role.FUNCTIONAL_ADMIN);

    private HacData() {
    }

    /** The auth service (mocked) recognises the tokens of Alex (USER) and Léa (FUNCTIONAL_ADMIN). */
    public static void stubTokens(AuthClient authClient) {
        lenient().when(authClient.me("alex-token")).thenReturn(ALEX);
        lenient().when(authClient.me("lea-token")).thenReturn(LEA);
    }

    // 02_Preferences
    public static Preference pref001() {
        return new Preference("pref-001", ALEX_ID, Categorie.ACTIVITE, true, FrequenceRappel.QUOTIDIEN,
                MomentPrefere.MATIN, true);
    }

    // 03_Objectifs
    public static Goal goal001() {
        return new Goal("goal-001", ALEX_ID, Categorie.ACTIVITE, "Atteindre 8000 pas par jour", 8000, 6250,
                "pas/jour", StatutObjectif.ACTIVE, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 3, 31));
    }

    public static Goal goal002() {
        return new Goal("goal-002", ALEX_ID, Categorie.SOMMEIL, "Dormir au moins 7 h 30 par nuit", 7.5, 7.1,
                "h/nuit", StatutObjectif.ACTIVE, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 3, 15));
    }

    public static Goal goal004() {
        return new Goal("goal-004", SAMIRA_ID, Categorie.STRESS, "Réaliser 3 séances de respiration par semaine",
                3, 2, "séances/semaine", StatutObjectif.SUSPENDED, LocalDate.of(2026, 1, 12),
                LocalDate.of(2026, 2, 28));
    }

    public static Goal goal009() {
        return new Goal("goal-009", ALEX_ID, Categorie.STRESS, "Faire 10 minutes de respiration par jour", 10, 10,
                "min/jour", StatutObjectif.CLOSED, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
    }

    // 04_Defis
    public static Challenge chl001() {
        return challenge("chl-001", "10 000 pas ensemble", Categorie.ACTIVITE,
                "Atteindre 10 000 pas par jour pendant la période du défi", "2026-02-01", "2026-02-28", 10000,
                "pas/jour", StatutDefi.OPEN);
    }

    public static Challenge chl002() {
        return challenge("chl-002", "Défi hydratation 7 jours", Categorie.HYDRATATION,
                "Boire au moins 1,8 L d’eau par jour pendant 7 jours", "2026-02-10", "2026-02-16", 1.8, "L/jour",
                StatutDefi.OPEN);
    }

    public static Challenge chl003() {
        return challenge("chl-003", "Semaine sommeil régulier", Categorie.SOMMEIL,
                "Atteindre au moins 7 heures de sommeil par nuit", "2026-03-02", "2026-03-08", 7, "h/nuit",
                StatutDefi.UPCOMING);
    }

    public static Challenge chl004() {
        return challenge("chl-004", "Pause respiration", Categorie.STRESS,
                "Réaliser deux séances de respiration guidée par jour", "2026-01-12", "2026-01-18", 2,
                "séances/jour", StatutDefi.CLOSED);
    }

    public static Challenge chl005() {
        return challenge("chl-005", "5 fruits et légumes", Categorie.NUTRITION,
                "Atteindre cinq portions de fruits et légumes par jour", "2026-02-15", "2026-02-28", 5,
                "portions/jour", StatutDefi.OPEN);
    }

    public static Challenge chl006() {
        return challenge("chl-006", "Bouger 30 minutes", Categorie.ACTIVITE,
                "Cumuler au moins 30 minutes d’activité physique par jour", "2026-03-15", "2026-03-21", 30,
                "min/jour", StatutDefi.UPCOMING);
    }

    // 05_Participations
    public static Participation part001(Challenge chl001) {
        return new Participation("part-001", chl001, ALEX_ID, LocalDateTime.of(2026, 2, 1, 0, 0), 7800,
                StatutParticipation.ACTIVE);
    }

    public static Participation part006(Challenge chl002) {
        return new Participation("part-006", chl002, ALEX_ID, LocalDateTime.of(2026, 2, 11, 0, 0), 1.7,
                StatutParticipation.LEFT);
    }

    public static Participation part007(Challenge chl004) {
        return new Participation("part-007", chl004, ALEX_ID, LocalDateTime.of(2026, 1, 12, 0, 0), 2,
                StatutParticipation.COMPLETED);
    }

    // 06_Progression
    public static Metric met001() {
        return metric("met-001", ALEX_ID, TypeMetrique.WEEKLY_ACTIVE_DAYS, "Jours avec activité enregistrée", 5,
                "jours");
    }

    public static Metric met002() {
        return metric("met-002", ALEX_ID, TypeMetrique.STREAK_DAYS, "Série de suivi en cours", 4, "jours");
    }

    public static Metric met007() {
        return metric("met-007", MEHDI_ID, TypeMetrique.HYDRATION_DAYS,
                "Jours ayant atteint l’objectif hydratation", 4, "jours");
    }

    public static Metric met008() {
        return metric("met-008", MEHDI_ID, TypeMetrique.STREAK_DAYS, "Série de suivi en cours", 6, "jours");
    }

    private static Challenge challenge(String id, String title, Categorie category, String description,
                                       String startDate, String endDate, double target, String unit,
                                       StatutDefi status) {
        return new Challenge(id, title, category, description, LocalDate.parse(startDate), LocalDate.parse(endDate),
                target, unit, status, LEA_ID);
    }

    private static Metric metric(String id, String userId, TypeMetrique type, String label, double value,
                                 String unit) {
        return new Metric(id, userId, LocalDate.of(2026, 2, 9), LocalDate.of(2026, 2, 15), type, label, value,
                unit);
    }
}
