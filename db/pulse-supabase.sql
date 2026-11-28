-- =====================================================================
-- PULSE V1 - Full re-creation of the schema + HAC-DATA-001 data on SUPABASE
-- Paste it ENTIRELY into Supabase > SQL Editor > New query > Run.
-- Re-runnable. Everything runs in one transaction: on error, nothing is changed.
-- WARNING: drops the old tables (French and English versions) and their data.
-- Source: 06_HAC-DATA-001 - Jeux de donnees fictives - Finale.xlsm (v1.2)
-- Model: PULSE V1 conceptual model (Merise), translated to English.
-- 100 % synthetic data (RG-CONF-03).
-- Tables / columns in English; enum values kept as in the specs
-- (ACTIVITE, QUOTIDIEN, FICHE, ...).
--
-- KEEP IN SYNC: the schema and data part (CREATE TABLE ... INSERT) is identical
-- in db/pulse.sql. Any change must be made in both files.
-- =====================================================================

BEGIN;

SET search_path TO public;

-- ---------------------------------------------------------------------
-- Drop the old tables (French versions + English version)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS public.participation CASCADE;
DROP TABLE IF EXISTS public.defi          CASCADE;
DROP TABLE IF EXISTS public.objectif      CASCADE;
DROP TABLE IF EXISTS public.metrique      CASCADE;
DROP TABLE IF EXISTS public.progression   CASCADE;
DROP TABLE IF EXISTS public.contenu       CASCADE;
DROP TABLE IF EXISTS public.utilisateur   CASCADE;
DROP TABLE IF EXISTS public.preference    CASCADE;
DROP TABLE IF EXISTS public.challenge     CASCADE;
DROP TABLE IF EXISTS public.goal          CASCADE;
DROP TABLE IF EXISTS public.metric        CASCADE;
DROP TABLE IF EXISTS public.content       CASCADE;
DROP TABLE IF EXISTS public.users         CASCADE;

-- ---------------------------------------------------------------------
-- Schema (PULSE V1 conceptual model: 6 entities, no USER table)
-- Users come from the authentication service (HAC-API-001): user_id, author_id
-- and created_by are plain ids (VARCHAR), without foreign key.
--   preference.user_id   (UNIQUE: one preference record per user)
--   goal.user_id, metric.user_id, participation.user_id
--   content.author_id, challenge.created_by
-- Only foreign key: participation.challenge_id -> challenge.
-- ---------------------------------------------------------------------
CREATE TABLE preference (
    preference_id           VARCHAR(255) PRIMARY KEY,
    user_id                 VARCHAR(255) NOT NULL UNIQUE,
    priority_theme          VARCHAR(255) NOT NULL CHECK (priority_theme IN ('ACTIVITE','SOMMEIL','HYDRATATION','STRESS','NUTRITION')),
    notifications           BOOLEAN      NOT NULL,
    reminder_frequency      VARCHAR(255) NOT NULL CHECK (reminder_frequency IN ('QUOTIDIEN','HEBDOMADAIRE','AUCUN')),
    preferred_time          VARCHAR(255) NOT NULL CHECK (preferred_time IN ('MATIN','MIDI','SOIR')),
    challenge_participation BOOLEAN      NOT NULL
);

CREATE TABLE goal (
    goal_id       VARCHAR(255) PRIMARY KEY,
    user_id       VARCHAR(255) NOT NULL,
    category      VARCHAR(255) NOT NULL CHECK (category IN ('ACTIVITE','SOMMEIL','HYDRATATION','STRESS','NUTRITION')),
    label         VARCHAR(255) NOT NULL,
    target_value  DOUBLE PRECISION NOT NULL CHECK (target_value > 0),
    current_value DOUBLE PRECISION NOT NULL CHECK (current_value >= 0),
    unit          VARCHAR(255) NOT NULL,
    status        VARCHAR(255) NOT NULL CHECK (status IN ('ACTIVE','SUSPENDED','CLOSED')),
    start_date    DATE,
    end_date      DATE
);

CREATE TABLE metric (
    metric_id    VARCHAR(255) PRIMARY KEY,
    user_id      VARCHAR(255) NOT NULL,
    period_start DATE         NOT NULL,
    period_end   DATE         NOT NULL,
    metric_type  VARCHAR(255) NOT NULL CHECK (metric_type IN ('WEEKLY_ACTIVE_DAYS','STREAK_DAYS','WELLBEING_CHECKINS','CHALLENGES_ACTIVE','GOALS_CLOSED','HYDRATION_DAYS')),
    label        VARCHAR(255) NOT NULL,
    metric_value DOUBLE PRECISION NOT NULL,
    unit         VARCHAR(255) NOT NULL
);

CREATE TABLE content (
    content_id   VARCHAR(255) PRIMARY KEY,
    title        VARCHAR(255) NOT NULL,
    type         VARCHAR(255) NOT NULL CHECK (type IN ('ARTICLE','FICHE','CONSEIL')),
    category     VARCHAR(255) NOT NULL CHECK (category IN ('ACTIVITE','SOMMEIL','HYDRATATION','STRESS','NUTRITION')),
    status       VARCHAR(255) NOT NULL CHECK (status IN ('DRAFT','PUBLISHED')),
    published_at TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL,
    author_id    VARCHAR(255) NOT NULL
);

CREATE TABLE challenge (
    challenge_id VARCHAR(255) PRIMARY KEY,
    title        VARCHAR(255)  NOT NULL,
    category     VARCHAR(255)  NOT NULL CHECK (category IN ('ACTIVITE','SOMMEIL','HYDRATATION','STRESS','NUTRITION')),
    description  VARCHAR(1000) NOT NULL,
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    target_value DOUBLE PRECISION NOT NULL,
    unit         VARCHAR(255)  NOT NULL,
    status       VARCHAR(255)  NOT NULL CHECK (status IN ('OPEN','UPCOMING','CLOSED')),
    created_by   VARCHAR(255)  NOT NULL,
    CHECK (end_date >= start_date)
);

-- Association PARTICIPATE (USER 0,n - CHALLENGE 0,n) carrying joined_at, progress_value, status.
-- participation_id keeps the HAC-DATA-001 ids (part-001...) used by the acceptance scenarios.
CREATE TABLE participation (
    participation_id VARCHAR(255) PRIMARY KEY,
    user_id          VARCHAR(255) NOT NULL,
    challenge_id     VARCHAR(255) NOT NULL REFERENCES challenge (challenge_id) ON DELETE CASCADE,
    joined_at        TIMESTAMP    NOT NULL,
    progress_value   DOUBLE PRECISION NOT NULL CHECK (progress_value >= 0),
    status           VARCHAR(255) NOT NULL CHECK (status IN ('ACTIVE','LEFT','COMPLETED'))
);

-- Only one ACTIVE participation per user and challenge (RG-CHAL-05);
-- joining again stays possible after LEFT.
CREATE UNIQUE INDEX uq_participation_active ON participation (user_id, challenge_id) WHERE status = 'ACTIVE';

CREATE INDEX idx_participation_challenge ON participation (challenge_id);
CREATE INDEX idx_participation_user      ON participation (user_id);
CREATE INDEX idx_goal_user               ON goal (user_id);
CREATE INDEX idx_metric_user             ON metric (user_id);
CREATE INDEX idx_content_author          ON content (author_id);
CREATE INDEX idx_challenge_created_by    ON challenge (created_by);

-- ---------------------------------------------------------------------
-- Data (HAC-DATA-001)
-- ---------------------------------------------------------------------
-- Users (usr-10027..., adm-10001) are provided by the authentication service /
-- simulator (HAC-API-001): they are not stored in PULSE.
INSERT INTO preference (preference_id, user_id, priority_theme, notifications, reminder_frequency, preferred_time, challenge_participation) VALUES
  ('pref-001', 'usr-10027', 'ACTIVITE', TRUE, 'QUOTIDIEN', 'MATIN', TRUE),
  ('pref-002', 'usr-10028', 'STRESS', TRUE, 'HEBDOMADAIRE', 'SOIR', TRUE),
  ('pref-003', 'usr-10029', 'SOMMEIL', FALSE, 'AUCUN', 'SOIR', FALSE),
  ('pref-004', 'usr-10030', 'NUTRITION', TRUE, 'HEBDOMADAIRE', 'MIDI', TRUE),
  ('pref-005', 'usr-10031', 'HYDRATATION', TRUE, 'QUOTIDIEN', 'MATIN', TRUE);

INSERT INTO goal (goal_id, user_id, category, label, target_value, current_value, unit, status, start_date, end_date) VALUES
  ('goal-001', 'usr-10027', 'ACTIVITE', 'Atteindre 8000 pas par jour', 8000, 6250, 'pas/jour', 'ACTIVE', '2026-01-05', '2026-03-31'),
  ('goal-002', 'usr-10027', 'SOMMEIL', 'Dormir au moins 7 h 30 par nuit', 7.5, 7.1, 'h/nuit', 'ACTIVE', '2026-01-10', '2026-03-15'),
  ('goal-003', 'usr-10028', 'HYDRATATION', 'Boire 1,8 L par jour', 1.8, 1.6, 'L/jour', 'ACTIVE', '2026-01-20', '2026-03-20'),
  ('goal-004', 'usr-10028', 'STRESS', 'Réaliser 3 séances de respiration par semaine', 3, 2, 'séances/semaine', 'SUSPENDED', '2026-01-12', '2026-02-28'),
  ('goal-005', 'usr-10030', 'NUTRITION', 'Prendre 5 petits-déjeuners équilibrés par semaine', 5, 4, 'jours/semaine', 'ACTIVE', '2026-02-01', '2026-04-01'),
  ('goal-006', 'usr-10030', 'ACTIVITE', 'Faire 150 minutes d’activité par semaine', 150, 165, 'min/semaine', 'CLOSED', '2026-01-06', '2026-02-06'),
  ('goal-007', 'usr-10031', 'SOMMEIL', 'Se coucher avant 23 h 30', 5, 3, 'jours/semaine', 'ACTIVE', '2026-02-03', '2026-04-03'),
  ('goal-008', 'usr-10031', 'HYDRATATION', 'Boire 2 L par jour', 2, 1.7, 'L/jour', 'ACTIVE', '2026-02-05', '2026-04-05'),
  ('goal-009', 'usr-10027', 'STRESS', 'Faire 10 minutes de respiration par jour', 10, 10, 'min/jour', 'CLOSED', '2026-01-01', '2026-01-31'),
  ('goal-010', 'usr-10028', 'ACTIVITE', 'Marcher 7000 pas par jour', 7000, 5400, 'pas/jour', 'ACTIVE', '2026-02-10', '2026-04-10');

INSERT INTO metric (metric_id, user_id, period_start, period_end, metric_type, label, metric_value, unit) VALUES
  ('met-001', 'usr-10027', '2026-02-09', '2026-02-15', 'WEEKLY_ACTIVE_DAYS', 'Jours avec activité enregistrée', 5, 'jours'),
  ('met-002', 'usr-10027', '2026-02-09', '2026-02-15', 'STREAK_DAYS', 'Série de suivi en cours', 4, 'jours'),
  ('met-003', 'usr-10028', '2026-02-09', '2026-02-15', 'WELLBEING_CHECKINS', 'Check-ins bien-être complétés', 3, 'check-ins'),
  ('met-004', 'usr-10028', '2026-02-09', '2026-02-15', 'CHALLENGES_ACTIVE', 'Défis collectifs actifs', 2, 'défis'),
  ('met-005', 'usr-10030', '2026-02-09', '2026-02-15', 'WEEKLY_ACTIVE_DAYS', 'Jours avec activité enregistrée', 6, 'jours'),
  ('met-006', 'usr-10030', '2026-02-09', '2026-02-15', 'GOALS_CLOSED', 'Objectifs clôturés', 1, 'objectif'),
  ('met-007', 'usr-10031', '2026-02-09', '2026-02-15', 'HYDRATION_DAYS', 'Jours ayant atteint l’objectif hydratation', 4, 'jours'),
  ('met-008', 'usr-10031', '2026-02-09', '2026-02-15', 'STREAK_DAYS', 'Série de suivi en cours', 6, 'jours');

INSERT INTO content (content_id, title, type, category, status, published_at, updated_at, author_id) VALUES
  ('cnt-001', 'Bien démarrer sa journée', 'ARTICLE', 'SOMMEIL', 'PUBLISHED', '2026-01-05 00:00:00', '2026-01-05 00:00:00', 'adm-10001'),
  ('cnt-002', '3 exercices de respiration', 'FICHE', 'STRESS', 'PUBLISHED', '2026-01-12 00:00:00', '2026-01-20 00:00:00', 'adm-10001'),
  ('cnt-003', 'Hydratation au quotidien', 'ARTICLE', 'HYDRATATION', 'PUBLISHED', '2026-01-18 00:00:00', '2026-01-18 00:00:00', 'adm-10001'),
  ('cnt-004', 'Idées de petit-déjeuner équilibré', 'ARTICLE', 'NUTRITION', 'DRAFT', NULL, '2026-02-02 00:00:00', 'adm-10001'),
  ('cnt-005', 'Préparer une marche active', 'CONSEIL', 'ACTIVITE', 'PUBLISHED', '2026-02-08 00:00:00', '2026-02-08 00:00:00', 'adm-10001'),
  ('cnt-006', 'Routine de déconnexion du soir', 'FICHE', 'SOMMEIL', 'DRAFT', NULL, '2026-02-14 00:00:00', 'adm-10001');

INSERT INTO challenge (challenge_id, title, category, description, start_date, end_date, target_value, unit, status, created_by) VALUES
  ('chl-001', '10 000 pas ensemble', 'ACTIVITE', 'Atteindre 10 000 pas par jour pendant la période du défi', '2026-02-01', '2026-02-28', 10000, 'pas/jour', 'OPEN', 'adm-10001'),
  ('chl-002', 'Défi hydratation 7 jours', 'HYDRATATION', 'Boire au moins 1,8 L d’eau par jour pendant 7 jours', '2026-02-10', '2026-02-16', 1.8, 'L/jour', 'OPEN', 'adm-10001'),
  ('chl-003', 'Semaine sommeil régulier', 'SOMMEIL', 'Atteindre au moins 7 heures de sommeil par nuit', '2026-03-02', '2026-03-08', 7, 'h/nuit', 'UPCOMING', 'adm-10001'),
  ('chl-004', 'Pause respiration', 'STRESS', 'Réaliser deux séances de respiration guidée par jour', '2026-01-12', '2026-01-18', 2, 'séances/jour', 'CLOSED', 'adm-10001'),
  ('chl-005', '5 fruits et légumes', 'NUTRITION', 'Atteindre cinq portions de fruits et légumes par jour', '2026-02-15', '2026-02-28', 5, 'portions/jour', 'OPEN', 'adm-10001'),
  ('chl-006', 'Bouger 30 minutes', 'ACTIVITE', 'Cumuler au moins 30 minutes d’activité physique par jour', '2026-03-15', '2026-03-21', 30, 'min/jour', 'UPCOMING', 'adm-10001');

INSERT INTO participation (participation_id, user_id, challenge_id, joined_at, progress_value, status) VALUES
  ('part-001', 'usr-10027', 'chl-001', '2026-02-01 00:00:00', 7800, 'ACTIVE'),
  ('part-002', 'usr-10028', 'chl-001', '2026-02-01 00:00:00', 6200, 'ACTIVE'),
  ('part-003', 'usr-10030', 'chl-001', '2026-02-02 00:00:00', 9100, 'ACTIVE'),
  ('part-004', 'usr-10028', 'chl-002', '2026-02-10 00:00:00', 1.6, 'ACTIVE'),
  ('part-005', 'usr-10031', 'chl-002', '2026-02-10 00:00:00', 1.9, 'ACTIVE'),
  ('part-006', 'usr-10027', 'chl-002', '2026-02-11 00:00:00', 1.7, 'LEFT'),
  ('part-007', 'usr-10027', 'chl-004', '2026-01-12 00:00:00', 2, 'COMPLETED'),
  ('part-008', 'usr-10031', 'chl-004', '2026-01-12 00:00:00', 2, 'COMPLETED'),
  ('part-009', 'usr-10030', 'chl-005', '2026-02-15 00:00:00', 4, 'ACTIVE'),
  ('part-010', 'usr-10028', 'chl-005', '2026-02-15 00:00:00', 5, 'ACTIVE');

-- ---------------------------------------------------------------------
-- Security: block access through the public Supabase API (PostgREST / anon key).
-- The Spring backend connects over JDBC with the postgres role, which bypasses RLS.
-- ---------------------------------------------------------------------
ALTER TABLE preference ENABLE ROW LEVEL SECURITY;
ALTER TABLE goal ENABLE ROW LEVEL SECURITY;
ALTER TABLE metric ENABLE ROW LEVEL SECURITY;
ALTER TABLE content ENABLE ROW LEVEL SECURITY;
ALTER TABLE challenge ENABLE ROW LEVEL SECURITY;
ALTER TABLE participation ENABLE ROW LEVEL SECURITY;

COMMIT;

-- ---------------------------------------------------------------------
-- Check: preference 5, goal 10, metric 8, content 6, challenge 6, participation 10
-- ---------------------------------------------------------------------
SELECT 'preference' AS table_name, count(*) AS row_count FROM preference
UNION ALL SELECT 'goal', count(*) FROM goal
UNION ALL SELECT 'metric', count(*) FROM metric
UNION ALL SELECT 'content', count(*) FROM content
UNION ALL SELECT 'challenge', count(*) FROM challenge
UNION ALL SELECT 'participation', count(*) FROM participation;
