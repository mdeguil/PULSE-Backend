# Database & data

## Constraints from the specs

- The storage mechanism for V1 is the squad's choice — "a simple storage mechanism" (HAC-PROD-001 §9).
  Detailed relational / NoSQL persistence design is **V2** scope (HAC-TECH-001 §3.3).
- PULSE must **not** access the historical HealthAI Coach PostgreSQL database (HAC-TECH-001 §4.3).
- Only the synthetic data of HAC-DATA-001 may be used (RG-CONF-03). No real employee data, ever.
- The application must start and be demonstrable from the repository alone (ACC-GEN-01), and changes must survive
  a page refresh / new read (ACC-PREF-04, ACC-ADM-06).
- No secret in the repository: datasource credentials come from environment variables (ACC-SEC-01).

## Current choice for V1

- **PostgreSQL (Supabase)** over JDBC. The schema and the HAC-DATA-001 data are created by `db/pulse-supabase.sql`
  (run once in the Supabase SQL editor); `db/pulse.sql` is the same for a local PostgreSQL.
- **PULSE never creates or alters tables**: `spring.jpa.hibernate.ddl-auto=validate` only checks at startup that the
  entities match the existing tables. Schema changes go through the SQL scripts (Flyway with the V2 persistence design).
- Connection from environment variables (or `pulse/.env`, git-ignored): `DB_URL` (full JDBC URL) or
  `DB_HOST` / `DB_PORT` / `DB_NAME`, plus `DB_USERNAME`, `DB_PASSWORD`, and `DB_SCHEMA` (default `public`).
- No `users` table: users come from the auth service only. `user_id`, `author_id` and `created_by` are plain
  `VARCHAR` ids without foreign key; the only foreign key is `participation.challenge_id` → `challenge`.
- Claude Code can inspect the database read-only through the `supabase` MCP server (`.mcp.json`).

## Fixtures

_TODO:_ fixtures will be written later from HAC-DATA-001 (the dataset itself is not stored in the repository).

- PULSE fixtures: preferences, goals, challenges, participations, metrics, contents.
- Simulator fixtures (`Mock/`): users and demo credentials — never stored in PULSE.
- Fixtures must keep the ids referenced by the acceptance scenarios (`chl-001`, `chl-004`, `pref-001`, …) — see `acceptance-scenarios.md`.
- Mechanism (`data.sql`, `CommandLineRunner` + JSON, …): `decisions.md` D5.
