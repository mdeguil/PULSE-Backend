# PULSE V1 — backend API

Spring Boot 4.2 (Java 17, Maven) REST API for PULSE V1 – Coach & Challenges.
Project documentation: [`../docs/README.md`](../docs/README.md).

## Prerequisites

- JDK 17 or later (`java -version`). Maven is not needed: use the wrapper (`mvnw` / `mvnw.cmd`).
- A PostgreSQL database with the PULSE schema: run [`../db/pulse-supabase.sql`](../db/pulse-supabase.sql) once in
  Supabase → SQL Editor (or [`../db/pulse.sql`](../db/pulse.sql) on a local PostgreSQL).
  **The application never creates or alters tables** (`ddl-auto=validate`): it refuses to start if the entities do not
  match the schema.
- The authentication service, or its simulator (`../Mock/`), reachable over HTTP.

## Configuration

Everything comes from environment variables, or from a `pulse/.env` file (git-ignored, `KEY=value` lines).
Never commit real values.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | built from the 3 below | full JDBC URL, e.g. `jdbc:postgresql://<host>:5432/postgres?sslmode=require` |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `pulse` | used when `DB_URL` is not set |
| `DB_USERNAME` / `DB_PASSWORD` | — (required) | database credentials |
| `DB_SCHEMA` | `public` | schema that holds the PULSE tables |
| `AUTH_BASE_URL` | `http://localhost:8081` | base URL of the auth service / simulator |
| `AUTH_ME_PATH` | `/api/v1/auth/me` | identity endpoint called with the bearer token |
| `AUTH_CONNECT_TIMEOUT` / `AUTH_READ_TIMEOUT` | `2s` / `3s` | auth service timeouts (beyond them → 503) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | origins of the React front, comma-separated |
| `SERVER_PORT` | `8080` | HTTP port |

## Run

From this folder (`pulse/`):

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
./mvnw test                     # unit + web-layer tests, no database needed
./mvnw clean package            # build target/pulse-backend-0.0.1-SNAPSHOT.jar
```

`PulseBackendApplicationTests` (full context against the real database) runs only when `DB_URL` is set in the environment.

Health check: `GET http://localhost:8080/actuator/health`.

## Authentication

Every `/api/v1/**` request needs `Authorization: Bearer <accessToken>` (token issued by the auth service).
For each request the backend calls `GET <AUTH_BASE_URL><AUTH_ME_PATH>` and takes the `userId` and `role` from the
response. A `userId` sent by the front is never used.

```bash
curl -H "Authorization: Bearer <accessToken>" http://localhost:8080/api/v1/me/goals
```

## Endpoints

| Role | Method | Path |
|---|---|---|
| any | GET | `/api/v1/me` (current identity) |
| `USER` | GET, PUT | `/api/v1/me/preferences` |
| `USER` | GET, POST | `/api/v1/me/goals` |
| `USER` | GET, PUT | `/api/v1/me/goals/{goalId}` |
| `USER` | PUT | `/api/v1/me/goals/{goalId}/progress` |
| `USER` | POST | `/api/v1/me/goals/{goalId}/suspend`, `/api/v1/me/goals/{goalId}/close` |
| `USER` | GET | `/api/v1/me/metrics` |
| `USER` | GET | `/api/v1/challenges`, `/api/v1/challenges/{challengeId}` |
| `USER` | POST | `/api/v1/challenges/{challengeId}/join`, `/api/v1/challenges/{challengeId}/leave` |
| `FUNCTIONAL_ADMIN` | GET, POST | `/api/v1/admin/challenges` |
| `FUNCTIONAL_ADMIN` | GET, PUT | `/api/v1/admin/challenges/{challengeId}` |

Details and rules: [`../docs/api-conventions.md`](../docs/api-conventions.md), [`../docs/business-rules.md`](../docs/business-rules.md).

## Errors

Every error has the same body: `{ "code": "...", "message": "..." }` (plus `fields` for validation errors).

| HTTP | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | invalid body or parameter |
| 401 | `AUTH_INVALID_TOKEN` | missing or invalid token |
| 403 | `AUTH_ACCOUNT_DISABLED`, `ACCESS_DENIED` | disabled account, role not allowed |
| 404 | `NOT_FOUND` | unknown resource, or another user's resource |
| 409 | `GOAL_NOT_MODIFIABLE`, `INVALID_STATUS_TRANSITION`, `CHALLENGE_NOT_JOINABLE`, `PARTICIPATION_NOT_ACTIVE`, `PARTICIPATION_ALREADY_ACTIVE`, `DATA_CONFLICT` | business rule violation |
| 502 | `AUTH_INVALID_RESPONSE` | the auth service answered something unexpected |
| 503 | `AUTH_SERVICE_UNAVAILABLE` | the auth service is down or unreachable |

## Code layout

`src/main/java/com/pulse/backend/`: `controller` → `service` → `repository` → `entity`, with `dto` (request/response
records), `auth/client` (the only HTTP client of the auth service), `security` (bearer token and role checks),
`exception` (uniform errors), `config` (CORS, interceptor).
