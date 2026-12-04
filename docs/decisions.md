# Decisions & open questions

The specs leave several choices to the squad and require them to be documented. Record each one here with its date.

## Open questions for the Product Direction

| # | Question | Source | Status |
|---|---|---|---|
| Q1 | `RG-CHAL-09` and `ACC-CHAL-09` are referenced but never defined. What do they cover? | HAC-BACKLOG-001 US-CHAL-02/03 | open |
| Q2 | Mission order HAC-PULSE-V1-001 is referenced as the reference document but was not provided. | all specs | open |

## Squad decisions to take

| # | Topic | Options | Decision |
|---|---|---|---|
| D1 | Re-joining a challenge after `LEFT` (HAC-PROD-001 §6.4 note) | new participation · reactivate the old one | new participation (see log) |
| D2 | Reactivating a `SUSPENDED` goal (RG-GOAL-06) | not supported · `SUSPENDED` → `ACTIVE` | _TODO_ |
| D3 | How to trigger the simulator 503 (HAC-API-001 §9) | config flag · admin endpoint on the simulator · magic email · stop the simulator | _TODO_ |
| D4 | Storage for V1 | H2 in-memory · H2 file · Supabase | Supabase, existing schema (see log) |
| D5 | Fixtures mechanism | `data.sql` · `CommandLineRunner` + JSON | SQL scripts `db/*.sql` (see log) |
| D6 | Ids of records created at runtime | UUID · prefixed (`goal-<uuid>`) · sequence (`goal-011`) | _TODO_ |
| D7 | How the backend validates a token | call `/me` on every request · call `/me` once and cache for `expiresIn` | call `/me` on every request (see log) |
| D8 | Challenge status: stored or derived from dates | stored (admin sets it, checked for consistency) · computed from `startDate`/`endDate` | stored, set by the admin (see log) |

## Decision log

| Date | # | Decision | Why |
|---|---|---|---|
| 2026-11-28 | D1 | Re-joining after `LEFT` creates a **new** participation. | Partial unique index `uq_participation_active` in `db/pulse-supabase.sql` allows it and keeps history. |
| 2026-11-28 | D4 | Supabase PostgreSQL, existing schema, `ddl-auto=validate` (see `database.md`). | Squad brief for the API: connect to the existing database, never create or alter tables. |
| 2026-11-28 | D5 | HAC-DATA-001 data loaded by the SQL scripts `db/pulse.sql` / `db/pulse-supabase.sql`, run once on the database. | The schema already exists and PULSE never writes DDL; the data ships with the schema. |
| 2026-11-28 | D7 | Call `GET /me` on **every** request, no cache. | Squad brief for the API; simplest, and a disabled account is refused immediately. |
| 2026-11-28 | D8 | Challenge status is **stored** and set by the admin; only `startDate <= endDate` is checked. | Squad brief (admin CRUD with `OPEN`/`UPCOMING`/`CLOSED`). |

D6 is still open: runtime ids currently use `<prefix>-<uuid>` (`goal-…`, `chl-…`), generated in one place (`service/IdGenerator`).
