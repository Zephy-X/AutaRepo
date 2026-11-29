# Vehicle Reservation System

**Team Name:** AutaRepo

**Members:**

- Adam Murcko
- Radim Pukalík
- Zuzka Plaskova

## Technology Stack

- **Runtime:** Java 21 (LTS)
- **Framework:** Spring Boot 4.1.1 (parent POM)
  - `spring-boot-starter-web` (Spring MVC controllers & view resolution)
  - `spring-boot-starter-thymeleaf` (Server-side rendered HTML UI)
  - `spring-boot-starter-data-jpa` (Hibernate ORM & automated repositories)
  - `spring-boot-starter-validation` (Jakarta Bean Validation)
  - `postgresql` runtime driver
- **Frontend UI & Styling:**
  - **Template Engine:** Thymeleaf
  - **CSS Framework:** Tailwind CSS (via CDN)
  - **Component Library:** DaisyUI (via CDN, semantic utility classes `btn`, `table`, `card`, `alert`, `badge`)
  - **Theme Preset:** DaisyUI built-in theme `dim` (declared via `data-theme`)
  - **Partial updates:** HTMX (via CDN)
- **Database:** PostgreSQL 16 (executed via Docker Compose)
- **Database Management:** pgAdmin 4 (executed via Docker Compose)
- **Testing:** JUnit 5 + Spring Boot Starter Test
- **Build Tool:** Maven
- **Architectural Style:** Monolithic Server-Side Rendered (SSR) Web App (No detached REST API)
- **Design Pattern:** Package-by-Feature with strict Layered Separation (`Controller` → `Service` → `Repository` → `Database`)

---

## CP1 Walking Skeleton

> Historical milestone. Today `POST /reservations` creates a `DRAFT`; confirmation is a separate step (see `docs/specification/operations/`).

- **POST `/reservations`**
  - Validate input & constraints (advance window $\ge$ 2 hours, max duration $\le$ 14 days, no overlapping bookings for the vehicle).
  - Persist reservation to PostgreSQL (`state = CONFIRMED`).
  - Redirect to `/reservations` with a flash success message showing the reservation ID (HTTP 302/303).
  - Automated check: `ReservationPersistenceSpikeTest` executes via `@SpringBootTest` asserting saved entities, relational mapping, and timestamp integrity.

---

# Quick Start

Choose between running the application locally with your own Java SDK or running the entire environment inside Docker containers.

> **Tip:** Open the integrated terminal in IntelliJ with `Alt + F12`.

---

## Shared Access & Credentials

| Service        | Address                                                          | Credentials                     |
| :------------- | :--------------------------------------------------------------- | :------------------------------ |
| **Web App**    | [http://localhost:8080/vehicles](http://localhost:8080/vehicles) | —                               |
| **pgAdmin 4**  | [http://localhost:5050](http://localhost:5050)                   | `admin@autorepo.com` / `admin`  |
| **PostgreSQL** | `localhost:5432` (`autorepodb`)                                  | `postgres` / `mysecretpassword` |

---

## Option 1: Local Development

Best for active coding with IDE integration, instant reloading, and debugging.

**Prerequisites:** Java 21, Docker

1. **Start database and tools:**

   ```bash
   docker compose up -d postgres pgadmin
   ```

2. **(Optional) Run persistence test:**

   ```bash
   ./mvnw test -Dtest=ReservationPersistenceSpikeTest
   ```

3. **Start the application:**

   ```bash
   ./mvnw spring-boot:run
   ```

   _The `local` profile seeds sample users, vehicles, and reservations automatically on boot._

---

## Option 2: Full Docker (Zero Java Setup)

Best for quick onboarding, demos, or teammates without a local Java/Maven toolchain.

**Prerequisites:** Docker & Docker Compose

1. **Build and start the complete stack:**

   ```bash
   docker compose up -d --build
   ```

2. **Stream application logs:**

   ```bash
   docker compose logs -f app
   ```

   _(Press `Ctrl + C` to stop following logs; containers remain running.)_

3. **Rebuild after making code changes:**

   ```bash
   docker compose up -d --build app
   ```

---

# Build, test and run from a clean checkout

This is the one supported, repeatable procedure. It needs no personal files, no `.env` and no IDE.
The same script runs in GitHub Actions (`.github/workflows/ci.yml`) on every push and pull request.

## Prerequisites

| Tool | Version used by the team | Check |
| :--- | :--- | :--- |
| Git | any recent | `git --version` |
| JDK | **21** (declared in `pom.xml`). Point `JAVA_HOME` at it | `java -version` |
| Docker with the compose plugin | Docker 27 | `docker compose version` |
| Bash + curl | Linux/macOS shell, or **Git Bash** on Windows (installed with Git for Windows) | `bash --version` |

Maven is **not** needed: `./mvnw` downloads Maven 3.9.16 (pinned in `.mvn/wrapper/maven-wrapper.properties`).
Free TCP ports: `5432` (PostgreSQL), `18080` (smoke check), `8080` (running the app yourself).

## Configuration

| Name | Secret? | Purpose | Default |
| :--- | :--- | :--- | :--- |
| `C08_DB_URL`, `C08_DB_DRIVER`, `C08_DB_USER`, `C08_DB_DIALECT` | no | Point the committed-state integration tests (`ReservationC08BaselineIntegrationTest`, `ReservationCr08CancellationCutoffIntegrationTest`) at a **disposable** PostgreSQL database. Unset = in-memory H2 | set by `scripts/ci.sh` to database `autorepo_ci` |
| `C08_DB_PASSWORD` | **yes** | Password for that database | read by `scripts/ci.sh` from the running compose container; never written to a log |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` | no | Database of the running application | `application.yml`: `localhost:5432/autorepodb`, user `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | **yes** | Password of the running application's database | local development default from `docker-compose.yml`; replace it anywhere outside a developer machine |
| `SPRING_PROFILES_ACTIVE` | no | `local` seeds sample users, vehicles and reservations into an empty database | none (`local` for `spring-boot:run`) |
| `SMOKE_PORT`, `CI_LOG_DIR` | no | Port and log directory of `scripts/ci.sh` | `18080`, `ci-logs` |

Schema: there are no versioned migrations. Hibernate creates the schema from the JPA entities (`ddl-auto: update` for the application, `create-drop` for the tests).

## 1. Get the exact version

```bash
git clone https://github.com/Zephy-X/AutaRepo.git
cd AutaRepo
git checkout <tag-or-commit>      # for example the release candidate named in the C09 record below
```

## 2. Build, test and smoke-check in one command

```bash
bash scripts/ci.sh
```

The script starts the compose PostgreSQL 16 service, recreates the disposable database `autorepo_ci`, runs `./mvnw -B clean verify` (unit tests, integration tests against PostgreSQL, jar), starts the built jar on port 18080 and requests `/vehicles` and `/reservations`.
Expected last line: `RESULT: PASS`, exit code `0`. `ci-logs/summary.txt` lists the commit, the runtime, every test class with its counts, the jar name and its SHA-256. Full logs: `ci-logs/verify.log`, `ci-logs/smoke.log`.

It only touches the database `autorepo_ci` and (through the rolled-back `ReservationPersistenceSpikeTest`) `autorepodb`.

<details>
<summary>The same steps by hand (for example in PowerShell without Bash)</summary>

```powershell
docker compose up -d postgres
docker exec local_postgres psql -U postgres -c "DROP DATABASE IF EXISTS autorepo_ci WITH (FORCE);"
docker exec local_postgres psql -U postgres -c "CREATE DATABASE autorepo_ci;"
$env:C08_DB_URL = "jdbc:postgresql://localhost:5432/autorepo_ci"
$env:C08_DB_DRIVER = "org.postgresql.Driver"
$env:C08_DB_USER = "postgres"
$env:C08_DB_PASSWORD = docker exec local_postgres printenv POSTGRES_PASSWORD
$env:C08_DB_DIALECT = "org.hibernate.dialect.PostgreSQLDialect"
./mvnw.cmd -B clean verify
```

</details>

## 3. Run the application

```bash
docker compose up -d postgres
java -jar target/autorepo-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
# or, without building the jar first:  ./mvnw spring-boot:run
```

Smoke check: `curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/reservations` prints `200`.

## Time zones

Timestamps are stored and compared in **UTC**. The pages accept and show times in the browser's time zone (`tz` cookie, fallback `Europe/Prague`); direct SQL therefore uses UTC. A database filled before this behaviour (DEF-C09-01) shows old rows shifted by the UTC offset; reset it with `docker compose down -v`, which deletes all local data.

## 4. See the CR-08 cancellation cut-off in the UI

The seeded confirmed reservation starts in three days, so nothing is inside the 2-hour cut-off after a fresh start. To demonstrate it on your **local** database, move a confirmed reservation close to now (direct SQL is an operator-only action; the application itself never creates such a row):

```bash
docker exec local_postgres psql -U postgres -d autorepodb -c "update reservations set start_time = (now() at time zone 'utc') + interval '1 hour', end_time = (now() at time zone 'utc') + interval '5 hours' where state = 'CONFIRMED';"
```

Reload `http://localhost:8080/reservations`: the Cancel button of that row is disabled. Sending the request anyway is rejected and the row stays `CONFIRMED`:

```bash
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/reservations/<id>/cancel     # 302, then the page shows the cut-off message
```

---

## C09 — Integration, CI and Release Record

Status words used here: **PASS / FAIL** = executed and observed, **NOT RUN** = not executed, **BLOCKED** = cannot be executed yet, with cause and next action. Detailed run notes: [`docs/evidence-and-evolution.md`](docs/evidence-and-evolution.md#c09--implementation-integration-ci-and-release-evidence). Evidence files: [`docs/evidence/c09/`](docs/evidence/c09/).

**C08 Change Card and reviewed rationale:** [CR-08, cancellation cut-off for confirmed reservations](docs/intent-and-change.md#c08--cr-08--controlled-change-card-cancellation-cut-off-for-confirmed-reservations). Decision **ACCEPT, Option A** (rule constant + guard in the existing owner), owner Radim Pukalík, 2026-11-15. Peer review by Adam Murcko: APPROVE with conditions C09-R1 (warn at confirmation), C09-R2 (reuse `CancellationWindowClosedException`), C09-R3 (check OP-02 after a rejected cancel). All three conditions are part of the delta. Second accepted item: defect [DEF-C08-01](docs/intent-and-change.md#c08--def-c08-01--late-approval-expired-transition-is-rolled-back-defect-found-in-step-2) (late approval did not persist `EXPIRED`).

**Before and after commit/tag:**

| | Commit | Notes |
|---|---|---|
| Before (C08 baseline, production code) | `c8db481f5913753e2e86abb5791ebbb875e78963` | `src/main` is byte-identical at `2c48170` (`main`, adds only the C08 test class and docs; checked with `git diff --quiet c8db481 2c48170 -- src/main`) |
| After (release candidate) | `485b50c58ddd8ebf2c65e5c374c17aeb3b0a8f57`, tag **`c09-rc1`**, branch `feat/add-C09` | The commit after it only adds this record and the evidence files. Tag and branch exist **locally only** until pushed |

**Affected claims / new AC and unchanged regression basis:** new behaviour AC-01..AC-04 (BR-03 v0.4: `CONFIRMED` can be cancelled only while `now < start − 2h`; at exactly `start − 2h` it is rejected with `CANCELLATION_CUTOFF_REACHED`). Unchanged: AC-05 (`DRAFT` / `PENDING_APPROVAL` keep `now < start`), AC-06 (BR-02 via TC-C08-01/02), AC-07 (terminal states), and the whole pre-existing suite. All expected results were written in the C08 Change Card before this code existed.

**Changed code / data / config / ADR and justified N/A:**

| Area | Change |
|---|---|
| Rule | `ReservationRules`: `CONFIRMED_CANCELLATION_CUTOFF = 2h`, state-aware `canCancel`, `cancellationRejectionCode` |
| Transition | `Reservation.cancel`, `ReservationService.cancelReservation` (same code from both), `findCancellableIds()` for the UI |
| Defect fix | `ReservationService.approveReservation`: `@Transactional(noRollbackFor = ApprovalWindowExpiredException.class)`, "expired" notification after commit |
| Error contract | `DomainErrorMessages`: `CANCELLATION_CUTOFF_REACHED` text. Exception type reused, so `handleAction` and `GlobalExceptionHandler` are unchanged (C09-R2) |
| UI | `list.html`, `detail.html`: Cancel enabled from the service flag (server clock) instead of `#temporals.createNow()`; cut-off warning on drafts and in the confirmation message (C09-R1) |
| Tests | New `ReservationCr08CancellationCutoffIntegrationTest` (8), `ReservationRulesTest` (+2), `ReservationServiceTest` (+2); TC-C08-03 flipped, TC-C08-04 enabled |
| Spec | BR-03 v0.4 (`business-rules`, `intent-and-change`, EN + CZ), OP-04 / REQ-05 + flow, statechart guard, operations summary, C05 contract rows |
| Build / CI | `scripts/ci.sh`, `.github/workflows/ci.yml`, this README |
| Database schema, stored data | **N/A**: the rule is evaluated at call time from `start_time`; no column, constraint or migration changed |
| Application configuration | **N/A**: the cut-off is a constant like `MIN_LEAD_TIME` (Option A); no new property |
| ADR-01 / architecture | **N/A**: ownership unchanged (`ReservationRules` owns the rule, `ReservationService` the transition) |
| Scheduler / OP-07, other operations | **N/A**: they do not call `canCancel`; covered by regression tests |

**Peer review of the implementation:** reviewer Adam Murcko. **NOT RUN** — the C08 review covered the Change Card, not this diff. Assumptions to challenge in the diff review: (1) the 2 h boundary is rejected (AC-03); (2) a `REJECTED`/`EXPIRED` reservation whose start has passed still answers `CANCELLATION_WINDOW_CLOSED` rather than `INVALID_STATE_TRANSITION` (behaviour kept from the baseline); (3) after-commit ordering of the "expired" notification is implemented but not asserted by a test. Disposition: pending; to be recorded on the pull request.

| Test ID | Independent accepted oracle | Exact command / data | Expected | Actual | PASS/FAIL/BLOCKED | Evidence |
|---|---|---|---|---|---|---|
| New: AC-01 | Change Card AC-01; committed row read by plain SQL | `bash scripts/ci.sh` → `ac01_…`; `CONFIRMED`, `S = now + 2h 1min` | `CANCELLED`; OP-02 `UNAVAILABLE` → `AVAILABLE` | as expected | **PASS** | [verify log](docs/evidence/c09/clean-clone-485b50c-verify.log) |
| New: AC-02 | AC-02 | `ac02_…`; `CONFIRMED`, `S = now + 1h` | `CANCELLATION_CUTOFF_REACHED`; row `CONFIRMED`; 1 blocking row for the interval | as expected | **PASS** | same |
| New: AC-03 (boundary) | AC-03 | `ac03_…`; `CONFIRMED`, `S = now + 2h` exactly | rejected, row `CONFIRMED`, OP-02 `UNAVAILABLE` (C09-R3) | as expected | **PASS** | same |
| New: AC-04 | AC-04 | `ac04_…`; `CONFIRMED`, `S = now` | `CANCELLATION_WINDOW_CLOSED`, row `CONFIRMED` | as expected | **PASS** | same |
| Regression: AC-05 | AC-05 | `ac05_…`; `DRAFT` + `PENDING_APPROVAL` at `S − 1h` and at `S` | both `CANCELLED`; at `S` rejected, rows unchanged | as expected | **PASS** | same |
| Regression: AC-07 | AC-07 | `ac07_…`; `CANCELLED`, `REJECTED`, `EXPIRED` rows | `ALREADY_CANCELLED` / `INVALID_STATE_TRANSITION` ×2, rows unchanged | as expected | **PASS** | same |
| New: AC-02 over HTTP | AC-02 message text | `ac02_http…`; `POST /reservations/{id}/cancel` (MockMvc) | redirect, flash error contains the cut-off message, row `CONFIRMED`, Cancel disabled in list, absent in detail | as expected | **PASS** | same |
| New: C09-R1 | Review condition R1 | `r1_…`; `POST /reservations/{id}/confirm` | success message mentions the 2-hour rule, row `CONFIRMED` | as expected | **PASS** | same |
| C08 regression TC-01 | BR-01/BR-02, C08 expected result | `tcC0801_…`; `[10,11)` `CONFIRMED` + adjacent `[11,12)` `DRAFT` | confirm succeeds, 2 `CONFIRMED`, no overlap | as expected | **PASS** | same |
| C08 regression TC-02 | BR-02 | `tcC0802_…`; overlapping `[10:30,11:30)` `DRAFT` | `CONFLICT_OVERLAP`, B2 stays `DRAFT`, 1 `CONFIRMED` | as expected | **PASS** | same |
| C08 TC-03 (flipped) | AC-02 / AC-04 | `tcC0803_…`; `CONFIRMED` at `S − 1h` and at `S` | `CANCELLATION_CUTOFF_REACHED` (was `CANCELLED` at the baseline) / `CANCELLATION_WINDOW_CLOSED` | as expected | **PASS** | same |
| C08 TC-04 (DEF-C08-01) | OP-05 "Window Expired" | `tcC0804_…`; `PENDING_APPROVAL`, deadline 1 h ago | `APPROVAL_WINDOW_EXPIRED` and committed `EXPIRED` (baseline: FAIL, stayed `PENDING_APPROVAL`) | `EXPIRED` committed, notification logged | **PASS** | same |
| Full suite | pre-existing tests | `./mvnw -B clean verify` inside the script | 37 run, 0 failures, 0 errors, 0 skipped | 37 / 0 / 0 / 0 | **PASS** | [summary](docs/evidence/c09/clean-clone-485b50c-summary.txt) |
| Live HTTP on the built jar | AC-01 / AC-02 | jar + real clock + PostgreSQL; start moved by SQL to `now + 1h`, then `now + 3h` | 302 + message, row `CONFIRMED`; then 302, row `CANCELLED` | as expected | **PASS** | [live-http](docs/evidence/c09/live-http-485b50c.txt) |
| Manual browser check + screenshot | Impact Matrix UI row | open `/reservations` in a browser | disabled Cancel button visible | — | **NOT RUN** | covered only by the HTTP/HTML checks above |
| Parallel cancel vs. approve/confirm (R-01) | — | — | — | — | **NOT RUN** | residual risk below |

**Actual integration boundary and committed-state check:** `ReservationService` → Spring transaction → Hibernate → **PostgreSQL 16.15** (database `autorepo_ci`), no mocks, no test-level transaction. After every call the test reads the committed row with plain SQL through `JdbcTemplate` on a separate pooled connection (`select state from reservations where id = ?`), so the oracle does not share the JPA session. The HTTP cases add controller → service → database through MockMvc.

**Dependency lock, runtime, DB schema, nonsecret config:**

- Runtime: Java 21.0.12.1 (declared `java.version` 21), Maven 3.9.16 through the wrapper, Spring Boot 4.1.1 parent, PostgreSQL 16.15 from image `postgres:16` (`sha256:a3b7f434b2dc…` on the build machine).
- Dependencies: Maven has no lock file. Versions are fixed by the Spring Boot 4.1.1 BOM; the resolved list at the release candidate is recorded in [`dependency-list-485b50c.txt`](docs/evidence/c09/dependency-list-485b50c.txt) (for example Hibernate 7.4.5.Final, PostgreSQL JDBC 42.7.13, H2 2.4.240 test-only).
- Schema: no migrations; generated by Hibernate from the entities. Dump of the schema the release candidate creates: [`schema-485b50c.sql`](docs/evidence/c09/schema-485b50c.sql). Unchanged from the C08 baseline description.
- Config: see [Configuration](#configuration). New in C09: none for the application; `C08_DB_*` for tests were already introduced in C08.

**Clean checkout / build / test / run commands and environment:** exactly [Build, test and run from a clean checkout](#build-test-and-run-from-a-clean-checkout) above (`git clone`, `git checkout c09-rc1`, `bash scripts/ci.sh`). Environment of the recorded run: Windows 11 Pro, Git Bash (`MINGW64_NT-10.0-26300`), Java 21.0.12.1, Docker 27.4.0.

**CI job or local automated script and actual log:**

- Local automated script `scripts/ci.sh`: **PASS**, exit code 0, on commit `485b50c` with a clean worktree. Log: [`clean-clone-485b50c-verify.log`](docs/evidence/c09/clean-clone-485b50c-verify.log), summary with per-class counts: [`clean-clone-485b50c-summary.txt`](docs/evidence/c09/clean-clone-485b50c-summary.txt), smoke log: [`clean-clone-485b50c-smoke.log`](docs/evidence/c09/clean-clone-485b50c-smoke.log).
- GitHub Actions workflow `.github/workflows/ci.yml` (push / pull request, runs the same script on `ubuntu-latest` with Temurin 21): **NOT RUN**. The branch has not been pushed yet. Next action: push `feat/add-C09`, open the pull request, link the run here. Until then the workflow file itself is unverified.

**Independent reproducer, exact steps and outcome:**

- Fresh-directory reproduction on the author's machine: **PASS**. `git clone` of the repository into a new empty directory, `git checkout c09-rc1`, `bash scripts/ci.sh` with an **empty Maven repository** (`MAVEN_ARGS=-Dmaven.repo.local=<new dir>`, 572 artifacts downloaded from Maven Central), no files copied from the working copy. Result: 37 tests, smoke `GET /vehicles` 200 and `GET /reservations` 200, `RESULT: PASS`.
- Reproduction by a **different team member**: **NOT RUN**. This is required by C09 and cannot be replaced by the run above (same machine, same person, Docker image and Maven wrapper already cached). Next action: Adam Murcko or Zuzka Plaskova follows the section above on their own machine and records OS, Java version, commands, the `summary.txt` and any blocker here.

**Artifact identity / file / hash / tag and migration assumptions:**

- Source: tag `c09-rc1` = `485b50c58ddd8ebf2c65e5c374c17aeb3b0a8f57`.
- Artifact: `target/autorepo-0.0.1-SNAPSHOT.jar`, 54 547 594 bytes, SHA-256 `5beedf4614a121d0ce5d568ccfea6f4513c276c7d6407eb1d74987add8033d0d` (built in the clean clone, the same file the smoke and live HTTP checks ran).
- The jar is **not bit-reproducible**: an earlier build of the same sources had a different hash because archive timestamps differ. The hash identifies this one file; a rebuild is identified by commit + test log. The jar is not published anywhere; the Maven version is still `0.0.1-SNAPSHOT`.
- Migration assumptions: none needed. Existing `CONFIRMED` rows starting within 2 hours become non-cancellable when this version starts (intended). The Docker image (`Dockerfile`, builds with `-DskipTests`) was **NOT RUN** for this candidate.

**Rollback / recovery limitation, residual risks:**

- Rollback = run the previous jar (build of `2c48170`) or `git revert 485b50c`. No schema change, so nothing to migrate back. **Not tested.**
- Rolling back code does not undo data: reservations cancelled, kept or set to `EXPIRED` while this version ran stay as they are. Under the old code a late approval would have left such a row `PENDING_APPROVAL` until the next scheduler sweep, so the end state is the same within about a minute.
- Direct SQL (pgAdmin) can still write any state; the cut-off is enforced only through the application (declared limitation from C08).
- No role model: anyone can call cancel/approve (known limitation, unchanged).
- Clock: the rule uses the server `Clock` (UTC). `DataInitializer` and two older tests still use JVM-local time (R-05, unchanged).
- Concurrency (R-01): cancel racing a parallel approve/confirm on the same row is not tested.
- OP-02 refuses queries that start in less than 2 hours (`INSUFFICIENT_LEAD_TIME`), so "interval stays `UNAVAILABLE`" at `S − 1h` (AC-02) is verified on the committed blocking row, and through OP-02 only at the `S − 2h` boundary.
- The after-commit ordering of the "expired" notification is implemented, not asserted by a test (the notification service is a logging stub).

**Release decision: CONDITIONAL** — owner Radim Pukalík, 2026-11-16.

- Rationale: every accepted acceptance condition and the C08 regression set were executed against PostgreSQL with committed-state reads and passed; the build is automated in one script; the candidate is identified by tag, jar hash, dependency list and schema dump.
- Conditions before READY: (1) reproduction by a different team member passes; (2) the GitHub Actions run on the pushed branch is green; (3) Adam's review of the diff is recorded.
- What changes the decision: a failure of any of the three conditions, or a reviewer rejecting the AC-03 boundary → **HOLD** until fixed and re-run. A green CI run alone is not approval to deploy.

---

## Teardown & Reset

Stop all running containers and erase the database volume to start fresh:

```bash
docker compose down -v
```
