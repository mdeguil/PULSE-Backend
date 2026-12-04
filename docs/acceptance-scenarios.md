# Acceptance scenarios

Source: HAC-ACC-001 §11–12. These are the minimum scenarios demonstrated at the version review — each should be covered
by an automated test where possible.

## Minimal scenarios

| ID | Scenario | Data | Expected |
|---|---|---|---|
| REC-01 | Active user login | alex.martin@… | success, `USER` context |
| REC-02 | Wrong credentials | known or unknown email, wrong password | `401 AUTH_INVALID_CREDENTIALS`, same answer whether the email exists or not |
| REC-03 | Disabled account | thomas.roy@… | `403 AUTH_ACCOUNT_DISABLED`, controlled message |
| REC-04 | Auth service unavailable | documented 503 trigger | `503 AUTH_SERVICE_UNAVAILABLE`, distinct message, app keeps working |
| REC-05 | Session check | token from REC-01 | `/api/v1/auth/me` returns the identity |
| REC-06 | Personal preferences | Alex Martin, `pref-001` | read, modify one value, new value persisted |
| REC-07 | Goal management | active user | create, find it in the list, change state or progress |
| REC-08 | Join an open challenge | `chl-001` or `chl-002` (Alex: `chl-005` new, `chl-002` re-join after LEFT) | participation visible |
| REC-09 | Refuse closed challenge | `chl-004` (`CLOSED`) | join refused |
| REC-10 | Progress summary | Alex Martin (`met-001`, `met-002`) | consistent with HAC-DATA-001; no `WELLBEING_CHECKINS` / `HYDRATION_DAYS` → empty state |
| REC-11 | Admin access | lea.bernard@… | `FUNCTIONAL_ADMIN` reaches admin area |
| REC-12 | Admin refused to user | any `USER` calling `/api/v1/admin/**` directly | `403` |
| REC-13 | Create / edit a challenge | Léa Bernard | result visible on next read |

Useful extra cases from HAC-BACKLOG-001: duplicate join on `chl-001` (Alex already `ACTIVE`, `part-001`) → refused / idempotent;
`chl-003` (`UPCOMING`) → join refused; `goal-004` (`SUSPENDED`), `goal-006` / `goal-009` (`CLOSED`) → transition rules.

## Automated coverage of the test book HAC-REC-001

HAC-REC-001 (§8) lists 73 test cases `CT-*`. The backend ones are automated in `pulse/src/test/.../acceptance/`,
with the HAC-DATA-001 records of `testdata/HacData` (copied from `db/pulse.sql`). Each test carries its case id in
`@DisplayName`, so the Maven report reads like the book. Run them with `./mvnw test -Dtest='*Acceptance*'`.

| Cases | Test class | Level |
|---|---|---|
| CT-PREF-01/02/03, CT-PROG-01 (metrics part)/03/04 | `ProgressAndPreferenceAcceptanceTest` | service |
| CT-GOAL-01/02/06/07/09/10/11/12/13 | `GoalAcceptanceTest` | service |
| CT-CHAL-01/02/03/04/05/06/07/08/09/10/11/12 | `ChallengeAcceptanceTest` | service |
| CT-ADM-01/02/04/05/06/07/09/10 | `AdminAcceptanceTest` | service |
| CT-AUTH-09/10/11, CT-ADM-07, CT-PREF-06/07, CT-GOAL-05/13, CT-PROG-05 | `AccessControlAcceptanceWebTest` | web (real `AuthInterceptor`) |
| CT-PREF-05, CT-GOAL-03/04/08, CT-ADM-03/04 | `ValidationAcceptanceWebTest` | web |
| CT-CHAL-04/05/06/09, CT-SEC-02 | `ChallengeAndErrorAcceptanceWebTest` | web |
| CT-ADM-08/11 | `AdminContentControllerWebTest`, `AdminContentServiceTest` | web / service |
| CT-AUTH-07/09/13 (PULSE side: 401, 403, 503, invalid response of `/me`) | `AuthClientTest`, `AuthInterceptorWebTest` | client / web |

Not automated in the backend, to run by hand during the campaign:

- **Auth simulator** (`Mock/`): CT-AUTH-01 to 06, 08, 12 — login, credentials and the 503 trigger belong to the simulator;
  CT-AUTH-14 and CT-QUAL-01 are code reviews.
- **Front end**: screens, badges, empty states and responsive layout — CT-PREF-04, CT-GOAL-14, CT-CHAL-02 (display
  part), CT-PROG-06, CT-GEN-02/04, CT-SEC-04.
- **Progress summary** CT-PROG-01 (2 active goals, 1 active challenge) and CT-PROG-02: they need
  `GET /api/v1/me/progress`, not implemented yet; only the metrics part is tested.
- **Environment and repository**: CT-GEN-01/03, CT-SEC-01/03.

## Blocking conditions

The version is rejected if any of these remains:

- the app cannot be started from the repository and its instructions;
- screens are static / without application logic;
- the auth simulator is missing or not consumed through the HAC-API-001 contract;
- a `USER` can reach `FUNCTIONAL_ADMIN` features;
- the app reads the simulator's internal data directly;
- a password or sensitive individual data appears in a response, a screen or a log;
- the main features cannot be demonstrated with the synthetic data;
- challenge administration cannot create or modify a challenge according to the rules;
- an auth service error crashes the application;
- the demo uses real or identifying data.
