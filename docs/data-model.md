# Data model

Source of truth: `pulse/src/main/java/com/pulse/backend/entity/` and `.../enums/`.
SQL scripts creating the schema and loading HAC-DATA-001: `db/pulse.sql` (local PostgreSQL) and `db/pulse-supabase.sql` (Supabase).
Keep this file in sync with the code.

## Overview

There is **no `User` entity**: users are managed by an external authentication service (see `auth-simulator.md`).
Entities reference a user through a plain `String` identifier returned by that service (e.g. `usr-10027`),
stored in `userId`, `authorId` or `createdBy`. These are **not** foreign keys.

The only JPA relationship is `Participation` → `Challenge` (many-to-one).

```mermaid
erDiagram
    CHALLENGE ||--o{ PARTICIPATION : "has"

    CHALLENGE {
        string challengeId PK
        string title
        Categorie category
        string description
        date startDate
        date endDate
        double targetValue
        string unit
        StatutDefi status
        string createdBy "external user id"
    }

    PARTICIPATION {
        string participationId PK
        string challenge_id FK
        string userId "external user id"
        datetime joinedAt
        double progressValue
        StatutParticipation status
    }

    GOAL {
        string goalId PK
        string userId "external user id"
        Categorie category
        string label
        double targetValue
        double currentValue
        string unit
        StatutObjectif status
        date startDate
        date endDate
    }

    METRIC {
        string metricId PK
        string userId "external user id"
        date periodStart
        date periodEnd
        TypeMetrique metricType
        string label
        double value
        string unit
    }

    CONTENT {
        string contentId PK
        string title
        TypeContenu type
        Categorie category
        StatutContenu status
        datetime publishedAt
        datetime updatedAt
        string authorId "external user id"
    }

    PREFERENCE {
        string preferenceId PK
        string userId UK "external user id"
        Categorie priorityTheme
        boolean notifications
        FrequenceRappel reminderFrequency
        MomentPrefere preferredTime
        boolean challengeParticipation
    }
```

## Common mapping rules

- Primary keys: `String`, **assigned** (no `@GeneratedValue`). Fixture records keep their HAC-DATA-001 ids
  (`chl-001`, `goal-001`, …) because acceptance scenarios reference them. Records created at runtime get a generated id
  set by the service (format: `decisions.md` D6).
- Enums: stored as their name (`@Enumerated(EnumType.STRING)`).
- Enums keep their **French class names** (`Categorie`, `StatutDefi`, …) and their **values are reference values imposed by the
  specs** (RG-PREF-02..04, RG-ADM-04, HAC-DATA-001), kept exactly as-is (`ACTIVITE`, `QUOTIDIEN`, `MATIN`, `FICHE`, …).
  Entity classes, fields, tables and columns are in English.
- Table names are set explicitly with `@Table(name = ...)`; column names follow Spring Boot's default naming strategy (camelCase → snake_case).
- Repositories (`.../repository/`) extend `JpaRepository<Entity, String>`, one per entity.
- "Required" below means `@Column(nullable = false)` (database constraint only — no Bean Validation annotations yet).

## Entities

### Challenge — table `challenge` — `ChallengeRepository`

A challenge that users can join.

| Field | Type | Required | Notes |
|---|---|---|---|
| `challengeId` | String | PK | assigned (e.g. `chl-001`) |
| `title` | String | yes | |
| `category` | `Categorie` | yes | |
| `description` | String | yes | max length 1000 |
| `startDate` | LocalDate | yes | |
| `endDate` | LocalDate | yes | |
| `targetValue` | double | yes | |
| `unit` | String | yes | unit of `targetValue` |
| `status` | `StatutDefi` | yes | |
| `createdBy` | String | yes | external user id of the creator |

### Participation — table `participation` — `ParticipationRepository`

A user's enrolment in a challenge.

| Field | Type | Required | Notes |
|---|---|---|---|
| `participationId` | String | PK | assigned (e.g. `part-001`) |
| `challenge` | `Challenge` | yes | `@ManyToOne(fetch = LAZY)`, column `challenge_id` |
| `userId` | String | yes | external user id |
| `joinedAt` | LocalDateTime | yes | enrolment date |
| `progressValue` | double | yes | progress towards the challenge target |
| `status` | `StatutParticipation` | yes | |

### Goal — table `goal` — `GoalRepository`

A personal goal set by a user.

| Field | Type | Required | Notes |
|---|---|---|---|
| `goalId` | String | PK | assigned (e.g. `goal-001`) |
| `userId` | String | yes | owner (RG-GOAL-01) |
| `category` | `Categorie` | yes | |
| `label` | String | yes | |
| `targetValue` | double | yes | must be > 0 (RG-GOAL-02) |
| `currentValue` | double | yes | must never be negative (RG-GOAL-08) |
| `unit` | String | yes | |
| `status` | `StatutObjectif` | yes | `ACTIVE` at creation (RG-GOAL-03) |
| `startDate` | LocalDate | no | |
| `endDate` | LocalDate | no | |

### Metric — table `metric` — `MetricRepository`

An aggregated indicator computed for a user over a period.

| Field | Type | Required | Notes |
|---|---|---|---|
| `metricId` | String | PK | assigned (e.g. `met-001`) |
| `userId` | String | yes | external user id |
| `periodStart` | LocalDate | yes | |
| `periodEnd` | LocalDate | yes | |
| `metricType` | `TypeMetrique` | yes | |
| `label` | String | yes | |
| `value` | double | yes | column `metric_value` (`value` is reserved in some SQL dialects) |
| `unit` | String | yes | |

### Content — table `content` — `ContentRepository`

Editorial content (article, sheet, tip).

| Field | Type | Required | Notes |
|---|---|---|---|
| `contentId` | String | PK | assigned (e.g. `cnt-001`) |
| `title` | String | yes | |
| `type` | `TypeContenu` | yes | |
| `category` | `Categorie` | yes | |
| `status` | `StatutContenu` | yes | |
| `publishedAt` | LocalDateTime | no | null while not published |
| `updatedAt` | LocalDateTime | yes | last update |
| `authorId` | String | yes | external user id of the author |

### Preference — table `preference` — `PreferenceRepository`

A user's settings. One row per user.

| Field | Type | Required | Notes |
|---|---|---|---|
| `preferenceId` | String | PK | assigned (e.g. `pref-001`) |
| `userId` | String | yes | **unique** — external user id |
| `priorityTheme` | `Categorie` | yes | preferred theme |
| `notifications` | boolean | yes | notifications enabled |
| `reminderFrequency` | `FrequenceRappel` | yes | |
| `preferredTime` | `MomentPrefere` | yes | preferred time of day |
| `challengeParticipation` | boolean | yes | opted in to challenges |

## Enums

| Enum | Values | Used by |
|---|---|---|
| `Categorie` | `ACTIVITE`, `SOMMEIL`, `HYDRATATION`, `STRESS`, `NUTRITION` | Challenge, Goal, Content, Preference |
| `StatutDefi` | `OPEN`, `UPCOMING`, `CLOSED` | Challenge |
| `StatutParticipation` | `ACTIVE`, `LEFT`, `COMPLETED` | Participation |
| `StatutObjectif` | `ACTIVE`, `SUSPENDED`, `CLOSED` | Goal |
| `StatutContenu` | `DRAFT`, `PUBLISHED` | Content |
| `TypeContenu` | `ARTICLE`, `FICHE`, `CONSEIL` | Content |
| `TypeMetrique` | `WEEKLY_ACTIVE_DAYS`, `STREAK_DAYS`, `WELLBEING_CHECKINS`, `CHALLENGES_ACTIVE`, `GOALS_CLOSED`, `HYDRATION_DAYS` | Metric |
| `FrequenceRappel` | `QUOTIDIEN`, `HEBDOMADAIRE`, `AUCUN` | Preference |
| `MomentPrefere` | `MATIN`, `MIDI`, `SOIR` | Preference |

## Gaps between the code and the specs (to fix)

- No Bean Validation yet: RG-GOAL-02 (target > 0), RG-GOAL-08 (progress ≥ 0), RG-ADM-03 (consistent challenge) are not enforced.
- No uniqueness guarantee for "one active participation per user and challenge" (RG-CHAL-05) — must be checked in the service
  (a plain unique constraint on `(challenge, userId)` would block re-joining after `LEFT`).
