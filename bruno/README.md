# PULSE — Bruno collection

[Bruno](https://www.usebruno.com/) collection to test the project APIs, exported as a single file:
`PULSE_API.json`.

## Import

In Bruno: *Import Collection* → select `bruno/PULSE_API.json`, then choose the **local** environment.

| Folder | Target | Prerequisites |
|---|---|---|
| `mock` | Authentication mock (`mockBaseUrl`, port 5000) | Mock running (`python app.py` in `Mock/`, or Docker) |
| `backend` | PULSE backend (`pulseBaseUrl`, port 8080) | Mock and backend running, database reachable |

## Variables

- `userPassword` and `adminPassword` are **secret variables**: enter them in Bruno's *local*
  environment after the import. Demo passwords are never stored in the repository
  (see `Mock/fixtures/demo-passwords.local.txt`, ignored by Git).
- `userEmail`, `disabledEmail`, `adminEmail`: accounts from `Mock/fixtures/users.json`.

## Usage

1. Run the whole `mock` folder (*Run*): every test should pass.
   The `mock/3 - 503 simulation` requests switch the outage mode on and then off;
   the "disable outage" request puts the mock back in service, so always run it.
2. Run `backend` in order: the `1 - auth` folder logs in and stores the tokens
   (`userToken`, `adminToken`) used by the other requests.
3. `200 or 201 - join open chl-005` accepts 200 (already joined) or 201 (first join).
4. `backend/6 - progress and participations` covers `GET /api/v1/me/progress` and `GET /api/v1/me/participations`
   (`200 - progress of Alex (seeded metrics)` depends on the HAC-DATA-001 seed).

## Starting the backend for the `backend` folder

The backend needs the mock on port 5000 and a PostgreSQL database loaded with `db/pulse.sql`.
Both auth URLs must point to the mock: `PULSE_AUTH_API_BASE_URL` is used by the login relay (`AuthApiClient`) and
has no default value, `AUTH_BASE_URL` by the token check (`AuthClient`, default `http://localhost:8081`).
PowerShell, from `pulse/`:

```powershell
$env:PULSE_AUTH_API_BASE_URL = "http://localhost:5000"
$env:AUTH_BASE_URL = "http://localhost:5000"
$env:DB_USERNAME = "<user>"; $env:DB_PASSWORD = "<password>"
.\mvnw.cmd spring-boot:run
```
