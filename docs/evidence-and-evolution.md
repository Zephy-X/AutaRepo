# Evidence & Evolution

## Baseline and reporting identifiers

- `C06_BASELINE_COMMIT`: `cd1f93c341afadab1c5176b5303bf100fb8eea7b`
- `CURRENT_REPORTING_COMMIT`: `cd1f93c341afadab1c5176b5303bf100fb8eea7b`
- `C08_BASELINE_COMMIT`: `c8db481f5913753e2e86abb5791ebbb875e78963` (see [C08 section](#c08--before-baseline-and-test-evidence))
- `C09_RELEASE_CANDIDATE`: `485b50c58ddd8ebf2c65e5c374c17aeb3b0a8f57`, tag `c09-rc1` (see [C09 section](#c09--implementation-integration-ci-and-release-evidence))
- `C11_VALIDATION_PLAN`: product build `4b5ddca` (product code identical to `531357e`), plan = `37479f618cd53c234e5dfc192cb85b612727ad1b`, tag `c11-plan` (see [C11 section](#c11--validation-plan-a-d-prepared-not-run))
- `C12_VALIDATION_RUN`: method A executed 2026-12-04 on `main` at `fe8800a` (squash merge of PR #18, which contains the C11 plan), jar SHA-256 `f978d86f506afdb82b102ec23f90bdce040afd5e95303fc909e472525fa303b6` (see [C12 section](#c12--validation-executed-method-a-ai-proxy-participant))

This repository snapshot is the same commit evaluated during the C06 external assessment; the reporting state below is therefore aligned to the same baseline and the current working tree for the corrective changes.

## C01 — Engineering spike, change + review loop, walking skeleton (historical record)

> Restored for the final submission. This section was the whole content of this file at commit `b626dd6` (PR #3, 2026-09-20) and was dropped when the file was rewritten in C07 (`1012afa`). The text below is unchanged except for the heading level; it describes the state at that time (Spring Boot 3 then, Spring Boot 4.1.1 now).

**Spike variant A — Persistence.** Test: `src/test/java/cz/vsb/autarepo/autorepo/feature/reservation/ReservationPersistenceSpikeTest.java`. It still runs in every build (PASS in C09 and in the final run, see [C09 Step 2–3](#step-23--implementation-and-executed-tests)).

#### Question / unknown

Can our Spring Boot 3 + Java 21 application connect to PostgreSQL 16 running in Docker, generate the required schema via Hibernate, and successfully persist and reload a complete `Reservation` entity graph (`Reservation` -> `Vehicle` + `User`)?

#### What we did

1. Configured `docker-compose.yml` with PostgreSQL 16 and pgAdmin 4.
2. Created entity models (`Vehicle`, `User`, `Reservation`) using Jakarta Persistence and Spring Data JPA repositories.
3. Implemented an automated integration test `ReservationPersistenceSpikeTest.java` (Spike A) that builds a test reservation, saves it to PostgreSQL, explicitly flushes and clears the Hibernate session (`EntityManager.flush()` / `clear()`), and re-reads it using `findById`.

#### Observed result

The test executed successfully. The PostgreSQL container accepted connections on `localhost:5432`, Hibernate automatically applied DDL updates, and after evicting the persistence context, a real SQL `SELECT` retrieved the record with matching IDs, timestamps, and foreign key relations.

#### Decision / what changes because of the result

We confirm that Dockerized PostgreSQL with Spring Data JPA satisfies our persistence requirements. We will proceed with this baseline stack for the CP1 walking skeleton without introducing extra database migration tooling until needed.

#### Change + review loop

[Issue #2 "C01 engineering spike"](https://github.com/Zephy-X/AutaRepo/issues/2) → [PR #3 "added test spike"](https://github.com/Zephy-X/AutaRepo/pull/3) by Zuzka Plaskova (`zuzkalolxd`), reviewed before merge by Radim Pukalík ("looks ok to me", "maybe also update readme.md with the changes"; README was updated in the PR) and by the `Zephy-X` account ("Its ok"), merged 2026-09-20 as `b626dd6`.

#### Walking skeleton and project frame

- Walking skeleton (CP1), moved here from the README:

  > Historical milestone. Today `POST /reservations` creates a `DRAFT`; confirmation is a separate step (see `docs/specification/operations/`).

  - **POST `/reservations`**
    - Validate input & constraints (advance window $\ge$ 2 hours, max duration $\le$ 14 days, no overlapping bookings for the vehicle).
    - Persist reservation to PostgreSQL (`state = CONFIRMED`).
    - Redirect to `/reservations` with a flash success message showing the reservation ID (HTTP 302/303).
    - Automated check: `ReservationPersistenceSpikeTest` executes via `@SpringBootTest` asserting saved entities, relational mapping, and timestamp integrity.
- Project frame: first version `1ab4147` (2026-09-16, `docs/intent-and-change.md`); the current frame is [`intent-and-change.md` → Project Frame (Baseline v0.3)](intent-and-change.md#project-frame-baseline-v03).

## C02/C03/C05 evidence index

GitHub Issues establish the tracking history, but an issue being closed does not by itself prove that every mandatory output was produced. The table below separates repository artifacts, tracking records, implementation commits, and verification evidence. No repository tag for these deliverables was found; exact commit and pull-request links are therefore used instead.

| Course / deliverable | Requirement or output | Evidence type | Exact evidence | Status | Notes / remaining gap |
|---|---|---|---|---|---|
| C02 | Baseline v0.2 approval-workflow change, affected slices, rules, verification examples | Repository document; issue; PR; commit | [`docs/baseline-v0.2-change-record.md`](baseline-v0.2-change-record.md); [Issue #6](https://github.com/Zephy-X/AutaRepo/issues/6); [PR #7](https://github.com/Zephy-X/AutaRepo/pull/7); [commit `70f0d33`](https://github.com/Zephy-X/AutaRepo/commit/70f0d33d20c7fd231d27b79fd8e175247d3c9049) | VERIFIED | The baseline record contains the change impact and executed verification examples. No separate repository tag was found. |
| C03 Part A | AS-IS mapping of one scenario, implementation elements, state/rules, dependencies, structural evidence | Repository directory; issue; PR; commit | [`docs/specification/C03/`](specification/C03/); [Issue #8](https://github.com/Zephy-X/AutaRepo/issues/8); [PR #9](https://github.com/Zephy-X/AutaRepo/pull/9); [commit `de27a59`](https://github.com/Zephy-X/AutaRepo/commit/de27a59c6395e2625ceb4a4b7d6be4cc58241b27) | VERIFIED | The C03 Part A artifact set is present and linked to its tracking issue and merged PR. |
| C03 Part B / architecture | Architecture drivers, domain model, views, runtime verification, and design-to-code delta | Repository document; issue; PR; commit | [`docs/specification/C04/part-2.md`](specification/C04/part-2.md); [Issue #12](https://github.com/Zephy-X/AutaRepo/issues/12); [PR #11](https://github.com/Zephy-X/AutaRepo/pull/11); [commit `1e22e48`](https://github.com/Zephy-X/AutaRepo/commit/1e22e4840f4474d62b8f7716acde577b7fdb03aa) | PARTLY VERIFIED | The document is headed “C03 — Architecture Evidence” but is stored under `C04`; the issue requested centralization in this evidence file, which was not previously true. |
| C05 | Detailed design of the reservation lifecycle, contracts, responsibilities, structural/dynamic design, and test derivation | Repository document; issue; PR; implementation/test claim | [`docs/architecture-and-decisions.md#c05-detailed-design`](architecture-and-decisions.md#c05-detailed-design); [Issue #13](https://github.com/Zephy-X/AutaRepo/issues/13); [PR #11](https://github.com/Zephy-X/AutaRepo/pull/11) | PARTLY VERIFIED | The C05 design section and tracking records exist, and PR #11 claims unit and PostgreSQL verification. A separate C05 evidence index and independently reproduced test record were not identifiable before this correction. |

## C06 assessment audit

### F1 — Confirm Reservation preconditions were violated in production code

- Claim ID & Requirement: `F1` / OP-03 Confirm Reservation, REQ-03 and Preconditions in `docs/specification/operations/03-confirm-reservation/OP-03-confirm-reservation.md`; `ReservationService.confirmReservation` must reject inactive vehicles and past-start reservations.
- Reviewer Note: expected `RESOURCE_INACTIVE` for inactive vehicles and a future-start guard before `DRAFT -> CONFIRMED`/`DRAFT -> PENDING_APPROVAL`; observed code skipped both checks.
- Our Verification: `VERIFIED FINDING`
- Disposition: `ACCEPT`
- Evidence & Resolution:
  - Violating path: `src/main/java/cz/vsb/autarepo/autorepo/feature/reservation/ReservationService.java:97-120` called `vehicleService.findByIdForUpdate(...)`, then immediately checked conflict and moved to `requestApproval`/`confirm` without an active-vehicle or future-start guard.
  - Domain guard also missing in `src/main/java/cz/vsb/autarepo/autorepo/feature/reservation/Reservation.java:64-80` before state mutation.
  - Fix: added guard checks in `confirmReservation` and in `Reservation.confirm(...)` / `Reservation.requestApproval(...)` to reject `RESOURCE_INACTIVE` and `START_MUST_BE_FUTURE` before transition.
  - Files changed: `ReservationService.java`, `Reservation.java`, `ReservationServiceTest.java`.
  - Verification command: `./mvnw.cmd -q -Dtest=ReservationServiceTest test`
  - Result: exit code `0`; the suite passed, including new `rejectsConfirmationForInactiveVehicle` and `rejectsConfirmationWhenStartHasAlreadyPassed` cases.

### F2 — Design drift was real and was corrected by aligning ReservationService with the H2/H1 architecture

- Claim ID & Requirement: `F2` / architecture ownership split in `docs/specification/C04/part-2.md` and the accepted ADR.
- Reviewer Note: the design diagram H2 and sequence diagram H1 explicitly require `ReservationService --> ReservationRules` and a `ConflictOverlapException` branch during collision handling.
- Our Verification: `VERIFIED FINDING -> ACCEPT`
- Disposition: `ACCEPT`
- Evidence & Resolution:
  - Baseline drift existed: `ReservationService` duplicated private validation/expiration logic instead of delegating to `ReservationRules`, and conflict handling threw a generic `IllegalArgumentException("CONFLICT_OVERLAP")` instead of `ConflictOverlapException`.
  - This created a real design-to-implementation mismatch with the accepted architecture in `docs/specification/C04/part-2.md` while also deviating from the domain rules in `ReservationRules` (`MIN_LEAD_TIME = 2 hours`, `calculateReviewDeadline`, `canCancel`, `shouldExpire`).
  - Fix: refactored `ReservationService` to delegate window validation, cancellation checks, and expiration checks to `ReservationRules`, and updated `ensureNoBlockingConflict(...)` to throw `ConflictOverlapException`.
  - Files changed: `src/main/java/cz/vsb/autarepo/autorepo/feature/reservation/ReservationService.java`, `src/test/java/cz/vsb/autarepo/autorepo/feature/reservation/ReservationServiceTest.java`.
  - Verification command: `./mvnw.cmd test`
  - Result: exit code `0`; the full Java test suite passed, including the corrected overlap assertion and the layout of the reservation lifecycle checks.

### F3 — Evidence traceability was incomplete and the original claim was overbroad

- Claim ID & Requirement: `F3` / traceability of C02, C03, and C05 mandatory outputs in the assessment form and project evidence.
- Reviewer Note: expected explicit evidence sections and exact commit/tag records for C02/C03/C05.
- Our Verification: `VERIFIED FINDING`
- Disposition: `PARTLY ACCEPTED / CLAIM REFINED`
- Evidence & Resolution:
  - GitHub Issues prove that C02, C03, and C05 work was tracked: [#6](https://github.com/Zephy-X/AutaRepo/issues/6), [#8](https://github.com/Zephy-X/AutaRepo/issues/8), [#12](https://github.com/Zephy-X/AutaRepo/issues/12), and [#13](https://github.com/Zephy-X/AutaRepo/issues/13). Their linked PRs and commits provide additional traceability.
  - Issue tracking alone does not establish that every mandatory output was produced or independently verified.
  - Existing evidence is distributed across `docs/baseline-v0.2-change-record.md`, `docs/specification/C03/`, `docs/specification/C04/part-2.md`, `docs/architecture-and-decisions.md`, and the linked GitHub records.
  - The original finding therefore remains valid as a traceability/documentation gap, but the statement that C02/C03/C05 evidence was simply missing was too broad. C02 and C03 Part A are verified; C03 Part B and C05 remain partly verified because of naming, centralization, and independent-verification gaps.
  - Fix: added the evidence index above and the equivalent Czech index, with exact paths, URLs, commits, statuses, and remaining gaps. No repository tag for these deliverables was found.

### Supplementary PARTLY items reviewed and dispositioned

- `B1` — baseline identification issue: `ACCEPT` as documentation gap (resolved by this file and the C04 commit/tag update).
- `R4` / `D2` / `D4` — confirm precondition mismatch: `ACCEPT` via `F1`.
- `R5` — missing verification evidence for inactive vehicle/time guard: `ACCEPT` via `F1` + `F3`.
- `A2` / `A3` — architecture mismatch on `ReservationRules`/`ConflictOverlapException`: `ACCEPT` via `F2`.

## Risk assessment

Use consistent IDs across all project documents: `R-01`..`R-05`.

### R-01
- **Risk statement:** Two users may attempt to confirm the same vehicle at the same time, creating a race that can violate BR-02 and produce an overlapping hard or soft lock.
- **Category:** Technical / Quality
- **Initial risk (L/I/priority/rationale):** `L=2, I=3, priority=6` because the exclusive vehicle invariant is central to the project and the current implementation has not yet been proven under PostgreSQL contention.
- **Response strategy and rationale:** `MITIGATE` because the service owns the lifecycle decision and the repository conflict query is designed to block conflicts, but the actual concurrency proof still needs to be executed under simultaneous load.
- **Treatment, owner, due:** Enforce and test transaction-level locking around the vehicle lookup and conflict check before CP2. Owner: `AutoRepo team lead`. Due: `2026-11-15`.
- **Treatment evidence and verification status:** No database contention test has yet been run against the same vehicle under parallel confirm requests. Status: `NOT VERIFIED`.
- **Expected residual risk:** `L=2, I=2, priority=4` after the concurrency test passes and the lock discipline is confirmed.
- **Actual residual risk / NOT VERIFIED:** `NOT VERIFIED` because the parallel PostgreSQL verification has not been executed.
- **Residual risk acceptance, owner, rationale:** Accept only with explicit CP2 sign-off; owner: `AutoRepo team lead`. Rationale: this remains the main outstanding technical risk for the exclusive resource invariant.
- **Monitoring, trigger, contingency, next review:** Monitor all confirm flows for parallel same-vehicle requests; trigger: duplicated confirm attempts on one vehicle; contingency: stricter transaction-level locking and a serializable safety check; next review: `2026-11-15`.

### R-02
- **Risk statement:** Pending approval reservations may expire too early or remain soft-locked too long if the scheduler timing or review-deadline logic drifts.
- **Category:** Technical / Operations
- **Initial risk (L/I/priority/rationale):** `L=2, I=2, priority=4` because stale approval handling affects inventory availability and the timeout boundary is sensitive to scheduler cadence and clock consistency.
- **Response strategy and rationale:** `MITIGATE` because the approval-expiration logic already exists in the service, but the scheduler-driven behavior still needs deterministic runtime proof before release.
- **Treatment, owner, due:** Verify the deadline logic with clock-driven tests and confirm the scheduled expiration path before CP2. Owner: `Reservation domain owner`. Due: `2026-11-15`.
- **Treatment evidence and verification status:** The unit-level expiry path is covered, but the actual scheduler-triggered execution remains unproven. Status: `NOT VERIFIED` for runtime execution.
- **Expected residual risk:** `L=1, I=2, priority=2` after the deadline and scheduler behavior are confirmed under test.
- **Actual residual risk / NOT VERIFIED:** `NOT VERIFIED` because the runtime expiration sweep has not been proven in execution.
- **Residual risk acceptance, owner, rationale:** Accept only with explicit sign-off; owner: `Reservation domain owner`. Rationale: the delay affects operational correctness but is limited to the approval-expiration flow rather than the full reservation lifecycle.
- **Monitoring, trigger, contingency, next review:** Monitor pending approval states and deadline transitions; trigger: a pending reservation remains unreleased or expires unexpectedly; contingency: manual expiration sweep and alerting; next review: `2026-11-15`.

### R-03
- **Risk statement:** The project may depend on a single contributor's local environment knowledge and therefore fail to reproduce the build or demo on a clean machine.
- **Category:** People / Release / Operations
- **Initial risk (L/I/priority/rationale):** `L=2, I=3, priority=6` because local setup dependence can delay the demonstration and release validation even when the code itself is acceptable.
- **Response strategy and rationale:** `MITIGATE` because the repository can document a clean setup and the team can verify it on a second machine to reduce single-person dependence.
- **Treatment, owner, due:** Capture the clean-checkout build/test procedure and verify it on a second machine before CP2. Owner: `Project lead`. Due: `2026-11-12`.
- **Treatment evidence and verification status:** C09 (2026-11-16): the documented procedure passed from a fresh clone with an empty Maven repository on the author's machine ([C09 Step 5](#step-5--clean-checkout)). No second-machine verification has yet been recorded. Status: `PARTLY VERIFIED`.
- **Expected residual risk:** `L=1, I=2, priority=2` once the setup is validated on a second environment.
- **Actual residual risk / NOT VERIFIED:** `NOT VERIFIED` because the clean local setup has not been independently reproduced.
- **Residual risk acceptance, owner, rationale:** Accept only with recorded onboarding evidence; owner: `Project lead`. Rationale: this risk is operationally manageable and should be removed before sign-off rather than accepted permanently.
- **Monitoring, trigger, contingency, next review:** Monitor the ability to reproduce the build on a clean environment; trigger: setup fails outside the local machine; contingency: use a prepared baseline environment; next review: `2026-11-12`.

### R-04
- **Risk statement:** The project may broaden beyond the agreed CP1 boundary by expanding approval-policy work before the core lifecycle is fully verified.
- **Category:** Scope / Requirements
- **Initial risk (L/I/priority/rationale):** `L=1, I=3, priority=3` because the item is not highly likely at present, but it would materially affect the schedule if new approval behaviors are introduced before the current invariant is proven.
- **Response strategy and rationale:** `ACCEPT` because the team can keep the current scope centered on confirmation, approval, rejection, and expiration while deferring broader workflow changes to CP2.
- **Treatment, owner, due:** Keep the CP1 boundary fixed and reject scope expansion unless it is required for release readiness. Owner: `Product owner`. Due: `2026-11-22`.
- **Treatment evidence and verification status:** The repository remains within the agreed CP1 boundary. Status: `PARTLY VERIFIED`, but not a formal gating proof.
- **Expected residual risk:** `L=1, I=2, priority=2` if the scope stays contained.
- **Actual residual risk / NOT VERIFIED:** `NOT VERIFIED` because the project does not formally track a scope gate beyond the current codebase.
- **Residual risk acceptance, owner, rationale:** Accept with explicit scope control; owner: `Product owner`. Rationale: this is a low probability risk that is acceptable if the team holds the CP1 boundary.
- **Monitoring, trigger, contingency, next review:** Monitor feature requests beyond the confirmation/approval/expiration flow; trigger: new approval policy emerges; contingency: defer the change to CP2; next review: `2026-11-22`.

### R-05 — Timezone and clock disparity between host, JVM runtime, and PostgreSQL

- **Cause -> Uncertain Event -> Consequence**: Local development host / Docker container clock mismatch or timezone offset disparity (e.g., local Europe/Prague CET/CEST vs. UTC database session) -> timestamps in interval checks and precondition guards are converted with unexpected offsets -> valid future reservations are erroneously rejected with `START_MUST_BE_FUTURE` or pending approval reservations expire prematurely.
- **Category**: Technical / Quality & Release / Operation
- **Initial Likelihood / Impact / Priority**: `2 / 3 / 6` (HIGH).
  - *Rationale*: Running local JVMs alongside containerized PostgreSQL frequently introduces timezone drift; direct impact on core invariant BR-02 and demonstration reliability.
- **Strategy**: `MITIGATE`.
- **Treatment action**: Uniformly enforce UTC across the stack (set `-Duser.timezone=UTC` / `TimeZone.setDefault("UTC")` in application bootstrap, pin PostgreSQL JDBC URL with `?serverTimezone=UTC`), and inject a deterministic `Clock` bean across all services and scheduler tasks rather than calling `LocalDateTime.now()` unanchored.
- **Owner**: Reservation domain owner
- **Due date**: `2026-11-15`
- **Effectiveness evidence / status**: Verified timezone settings in `application.properties` and integration test asserting UTC timestamp persistence across DB round-trips.
- **Expected Residual**: `1 x 1 = 1` (LOW).
- **Actual Residual**: `NOT VERIFIED` (per rubric rules, remains unverified until end-to-end integration test against PostgreSQL container passes).
- **Acceptance & Trigger**: Team lead accepts with UTC configuration policy; trigger: any unexpected `START_MUST_BE_FUTURE` rejection on future reservations or test failures under non-UTC JVM timezone.

## Evidence summary

- Verified fix for F1: `Resource inactive` and `start time already reached` now fail before state transition.
- Accepted and corrected F2: `ReservationService` now delegates rule evaluation to `ReservationRules` and throws `ConflictOverlapException` on overlap, matching the H2/H1 design.
- F3 documentation gap: refined rather than rejected; GitHub tracking is now credited separately from repository evidence, and remaining C03 Part B/C05 gaps are explicitly recorded.
- Automated verification: `./mvnw.cmd test` exited successfully with code `0`.

---

## C08 — Before baseline and test evidence

Change Card, impact and options: [`intent-and-change.md#c08--controlled-change`](intent-and-change.md#c08--controlled-change).

### Step 0 — Frozen before baseline

| Item | Recorded value |
|---|---|
| Commit | `c8db481f5913753e2e86abb5791ebbb875e78963` (`main`). Production code under `src/main` is **unchanged** from this commit |
| Added for C08 (test-only) | `src/test/java/.../feature/reservation/ReservationC08BaselineIntegrationTest.java` (commit it together with these docs so others can restore the same state) |
| Accepted spec | Baseline v0.3: BR-01, BR-02, BR-03, BR-06 in `intent-and-change.md`. OP-03, OP-04, OP-05 in `docs/specification/operations/`. Statechart `docs/specification/diagrams/state-diagram.mmd`. ADR-01 + C05 in `architecture-and-decisions.md` |
| Runtime used for execution | OpenJDK **26.0.2.1** (the pom targets `java.version` **21**; run with JDK 21 to reproduce the declared runtime exactly), Maven 3.9.16 via `./mvnw`, Spring Boot **4.1.1** (parent POM), Windows 11 |
| Test databases | (a) H2 2.4.240 in-memory `c08baseline`, PostgreSQL mode, `create-drop`. (b) PostgreSQL **16.15** (`postgres:16` from `docker-compose.yml`), dedicated disposable database `autorepo_c08`, `create-drop`. The dev database `autorepodb` was **not** touched |
| Schema version | No versioned migrations. Schema generated by Hibernate from the entities at `c8db481`. `reservations` = `id, approved_at, created_at, end_time, review_deadline, start_time, state (CHECK in 6 enum values), submitted_at, approver_id→users, user_id→users, vehicle_id→vehicles` + indexes `idx_reservation_range(vehicle_id,start_time,end_time)`, `idx_reservation_vehicle_state(vehicle_id,state)`. Timestamps are `timestamp(6) without time zone` |
| Clock | Test overrides the `Clock` bean with `Clock.fixed(2026-12-01T06:00:00Z, UTC)` (`@Primary`). Scheduler interval raised to 1 h so OP-07 cannot sweep mid-test |
| Isolation / data setup | No class-level `@Transactional`. Every service call commits its own transaction. `@BeforeEach` deletes all rows and inserts user `C08 Tester` + standard vehicle **R1** (`requiresApproval=false`, active). Oracles (expected results) read committed rows with `ReservationRepository.findById/findByState` in fresh transactions |
| Commands (no passwords) | See [C08 — Reproducible test commands](#c08--reproducible-test-commands) below |

### Pre-existing suite at the baseline (executed 2026-11-15)

- `./mvnw -B test` with Docker **not** running → `Tests run: 21, Failures: 0, Errors: 1`. The error was `ReservationPersistenceSpikeTest` (*Failed to load ApplicationContext*, because it needs PostgreSQL at `localhost:5432`). This is an environment precondition, not a code defect.
- `./mvnw -B test` with the compose `postgres` service up, including the new C08 class → `Tests run: 25, Failures: 0, Errors: 0, Skipped: 1` (the skip is TC-C08-04, see below). **BUILD SUCCESS**. Log: [`evidence/c08/run4-full-suite-c8db481.txt`](evidence/c08/run4-full-suite-c8db481.txt)

### C08 / TC-C08-01 — positive: adjacent confirmation keeps BR-02

- **Test basis:** BR-01 (half-open), BR-02 (no overlapping blocking reservations), OP-03 REQ-03 @ Baseline v0.3. Risk link: R-01 (only the sequential part; not a race test).
- **Baseline / command:** `c8db481`; `./mvnw -B test -Dtest=ReservationC08BaselineIntegrationTest` (H2) and the PostgreSQL variant from README.
- **Preconditions / initial persisted state:** isolated store. R1 active, standard. B1 `CONFIRMED` R1 `[2026-12-01T10:00, 11:00)`. B2 `DRAFT` R1 `[11:00, 12:00)`. Server time `06:00 UTC` (≥ 2 h before start, so the confirm preconditions hold). Role precondition: **N/A (BLOCKED at baseline)**, because no role model exists (see Known limitations).
- **Test data / timezone:** all times are UTC `LocalDateTime`.

| # | Action / input | Expected BEFORE execution | Actual AFTER execution | Evidence |
|---|---|---|---|---|
| 1 | Reset store, insert R1, B1, B2 | One `CONFIRMED`, one `DRAFT` | As expected | `@BeforeEach` + `persist(...)` |
| 2 | Independently read B1, B2 and the count of `CONFIRMED` | B1 `CONFIRMED`, B2 `DRAFT`, 1 confirmed | B1 `CONFIRMED`, B2 `DRAFT`, 1 | assertions lines in `tcC0801` |
| 3 | `ReservationService.confirmReservation(B2)` (real service, own tx) | Succeeds, returns `CONFIRMED` (adjacent ≠ overlap) | Returned `CONFIRMED`; "confirmed" notification logged | run logs |
| 4 | Read committed `CONFIRMED` rows, check pairwise overlap | Exactly {B1, B2}, no overlap | {B1, B2}, no overlap | `assertNoOverlappingConfirmed` |
| 5 | Re-run (reset in `@BeforeEach`) | Same outcome | Same on H2 and PostgreSQL | run1, run2 |

- **Verdict:** **PASS** (H2 run1 and PostgreSQL 16.15 run2, 2026-11-15).
- **Remaining untested:** parallel confirmation of overlapping drafts (R-01). An HTTP-level call through `POST /reservations/{id}/confirm` was not automated. The service is the authoritative owner per ADR-01.

### C08 / TC-C08-02 — negative: overlapping confirmation is rejected

- **Test basis:** BR-02, OP-03 failure `CONFLICT_OVERLAP` @ v0.3. Interface contract: `ConflictOverlapException("CONFLICT_OVERLAP")`. The UI turns this into the flash message "Vehicle conflict…" (no HTTP 409; this is an SSR app).
- **Preconditions:** B1 `CONFIRMED` R1 `[10:00, 11:00)`. B2 `DRAFT` R1 `[10:30, 11:30)`. Clock `06:00 UTC`.

| # | Action / input | Expected BEFORE execution | Actual AFTER execution | Evidence |
|---|---|---|---|---|
| 1 | Reset, insert R1, B1, B2 | Only B1 `CONFIRMED` | As expected | `@BeforeEach` |
| 2 | Read initial stored state | Overlapping times, 1 confirmed | B1 `CONFIRMED`, B2 `DRAFT` | assertions |
| 3 | `confirmReservation(B2)` | Rejected: `ConflictOverlapException`, message `CONFLICT_OVERLAP` | Thrown as expected | `assertThatThrownBy` |
| 4 | Read committed state after the tx | B1 unchanged `CONFIRMED`, B2 still `DRAFT`, 1 confirmed | As expected | assertions |
| 5 | Repeat after reset | Same | Same (H2 + PostgreSQL) | run1, run2 |

- **Verdict:** **PASS** (H2 + PostgreSQL 16.15).

### C08 / TC-C08-03 — current cancellation behaviour (the "before" of CR-08)

- **Test basis:** BR-03 v0.3 / OP-04 REQ-05: cancel iff `now < startTime`.
- **Preconditions:** Clock `06:00 UTC`. C1 `CONFIRMED` R1 `[07:00, 09:00)` (starts in 1 h). C2 `CONFIRMED` R1 `[06:00, 08:00)` (starts now).

| # | Action / input | Expected BEFORE execution | Actual AFTER execution | Evidence |
|---|---|---|---|---|
| 1 | `cancelReservation(C1)` at `start − 1h` | Allowed under v0.3 → committed `CANCELLED` | `CANCELLED`, notification logged | `tcC0803` |
| 2 | `cancelReservation(C2)` at `now == start` | `CancellationWindowClosedException("CANCELLATION_WINDOW_CLOSED")`, state stays `CONFIRMED` | As expected | `tcC0803` |

- **Verdict:** **PASS**. This documents the prior behaviour. **Under CR-08 step 1 must flip** to `CANCELLATION_CUTOFF_REACHED` (C09 updates this test).

### C08 / TC-C08-04 — probe: late approval persists `EXPIRED` (OP-05 Window Expired)

- **Test basis:** OP-05 alternative outcome *Window Expired* + BR-06 @ v0.3.
- **Preconditions:** luxury vehicle (`requiresApproval=true`). P `PENDING_APPROVAL` `[10:00, 12:00)`, `submittedAt = now − 2d`, `reviewDeadline = 05:00` (1 h ago). Clock `06:00 UTC`.

| # | Action / input | Expected BEFORE execution | Actual AFTER execution | Evidence |
|---|---|---|---|---|
| 1 | `approveReservation(P)` | Rejected with `ApprovalWindowExpiredException("APPROVAL_WINDOW_EXPIRED")` | Thrown as expected. Log `NOTIFICATION [STUB]: Reservation 1 expired` | run1, run3 |
| 2 | Read committed state of P | `EXPIRED` | **`PENDING_APPROVAL`** (`expected: EXPIRED but was: PENDING_APPROVAL`) | run1 (H2), run3 (PostgreSQL) |

- **Verdict:** **FAIL** (H2 and PostgreSQL 16.15, 2026-11-15).
- **Contradicted claim / defect:** OP-05 "triggers transition to `EXPIRED`". Root cause: rollback of the `@Transactional` method on the thrown `RuntimeException`. Recorded as **DEF-C08-01** in [`intent-and-change.md`](intent-and-change.md#c08--def-c08-01--late-approval-expired-transition-is-rolled-back-defect-found-in-step-2).
- **Current state of the test:** `@Disabled("DEF-C08-01: observed FAIL …")` so the baseline build stays green. Run it explicitly with `-Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition`. C09 removes `@Disabled` when the fix lands.
- **Residual exposure:** the soft-lock stays until the next scheduler sweep (≤ 60 s by default). The renter gets a contradictory "expired" notification. BR-02 is not violated.

### C08 evidence files

| File | Content |
|---|---|
| [`evidence/c08/run1-baseline-c8db481.txt`](evidence/c08/run1-baseline-c8db481.txt) | H2 run, 4 cases, TC-04 FAIL (before `@Disabled`) |
| [`evidence/c08/run2-postgres16-c8db481.txt`](evidence/c08/run2-postgres16-c8db481.txt) | PostgreSQL 16.15 run: 3 PASS, 1 skipped |
| [`evidence/c08/run3-postgres16-tc04-enabled-c8db481.txt`](evidence/c08/run3-postgres16-tc04-enabled-c8db481.txt) | PostgreSQL run with TC-04 force-enabled: FAIL `expected: EXPIRED but was: PENDING_APPROVAL` |
| [`evidence/c08/run4-full-suite-c8db481.txt`](evidence/c08/run4-full-suite-c8db481.txt) | Full suite: 25 run, 0 failures, 1 skipped |

### C08 — Reproducible test commands

**1. C08 test cases on isolated in-memory H2 (no Docker needed):**

```bash
./mvnw -B test -Dtest=ReservationC08BaselineIntegrationTest
```

**2. The same cases on real PostgreSQL 16, using a dedicated disposable database** (the test deletes every row, so never point it at `autorepodb`):

```bash
docker compose up -d postgres
docker exec local_postgres psql -U postgres -c "CREATE DATABASE autorepo_c08;"
# credentials = the docker-compose defaults (see README); set C08_DB_PASSWORD yourself
export C08_DB_URL=jdbc:postgresql://localhost:5432/autorepo_c08
export C08_DB_DRIVER=org.postgresql.Driver
export C08_DB_USER=postgres
export C08_DB_PASSWORD=<compose password>
export C08_DB_DIALECT=org.hibernate.dialect.PostgreSQLDialect
./mvnw -B test -Dtest=ReservationC08BaselineIntegrationTest
```

**3. Re-run the disabled defect probe TC-C08-04 (DEF-C08-01, expected to FAIL until C09):**

```bash
./mvnw -B test -Dtest=ReservationC08BaselineIntegrationTest "-Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition"
```

**4. Full suite** (`ReservationPersistenceSpikeTest` needs the compose `postgres` service running, otherwise it errors with *Failed to load ApplicationContext*):

```bash
./mvnw -B test
```

On Windows PowerShell use `./mvnw.cmd` and `$env:C08_DB_URL="..."` instead of `export`.

### C08 — Definition of Done

- [x] Exact before baseline and its accepted behaviour identified (`c8db481`, Baseline v0.3)
- [x] Two stepwise test cases with data and expectations written before execution (TC-C08-01/02, plus TC-C08-03/04)
- [x] At least one actually executed through real persistence: all four run on H2 **and** PostgreSQL 16.15 (TC-04 FAIL → DEF-C08-01)
- [x] One credible CR (CR-08 cancellation cut-off) with a full Impact Matrix (justified NO IMPACT) and an Options Matrix
- [x] Decision recorded: ACCEPT Option A, owner Radim Pukalík, 2026-11-15
- [x] **Peer review:** Adam Murcko, recorded in the Change Card (`intent-and-change.md` → Peer review): APPROVE Option A with conditions C09-R1..R3
- [x] Concrete C09 hand-off (bounded delta, new oracles (expected results), regression set)
- [x] Links live in the existing repository; known limitations recorded

### C08 status summary

- TC-C08-01 **PASS**, TC-C08-02 **PASS**, TC-C08-03 **PASS** (prior behaviour), TC-C08-04 **FAIL → DEF-C08-01**.
- CR-08: **ACCEPTED, Option A** (owner Radim Pukalík, 2026-11-15; reviewer Adam Murcko, APPROVE with conditions). Implemented and executed in C09, see [C09 section](#c09--implementation-integration-ci-and-release-evidence).
- DEF-C08-01: **ACCEPTED** as a C09 defect fix (owner Radim Pukalík). Fixed in C09; TC-C08-04 now PASS.
- Not run: parallel-confirmation race test (R-01), HTTP-level UI flows, role-precondition steps (BLOCKED: no role model at the baseline).

---

## C09 — Implementation, integration, CI and release evidence

The filled C09 record (test table, release identity, decision) is the first subsection below; the step-by-step evidence behind it follows. Nothing here is marked PASS unless it was executed.

### C09 — Integration, CI and Release Record

> Moved here from `README.md` for the final submission (it was the README section of the same name from C09 until `78c1bed`); content unchanged except for link paths. State as of 2026-11-16; later status: [SUBMISSION.md → C09 row](../SUBMISSION.md).

Status words used here: **PASS / FAIL** = executed and observed, **NOT RUN** = not executed, **BLOCKED** = cannot be executed yet, with cause and next action. Evidence files: [`evidence/c09/`](evidence/c09/).

**C08 Change Card and reviewed rationale:** [CR-08, cancellation cut-off for confirmed reservations](intent-and-change.md#c08--cr-08--controlled-change-card-cancellation-cut-off-for-confirmed-reservations). Decision **ACCEPT, Option A** (rule constant + guard in the existing owner), owner Radim Pukalík, 2026-11-15. Peer review by Adam Murcko: APPROVE with conditions C09-R1 (warn at confirmation), C09-R2 (reuse `CancellationWindowClosedException`), C09-R3 (check OP-02 after a rejected cancel). All three conditions are part of the delta. Second accepted item: defect [DEF-C08-01](intent-and-change.md#c08--def-c08-01--late-approval-expired-transition-is-rolled-back-defect-found-in-step-2) (late approval did not persist `EXPIRED`).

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
| New: AC-01 | Change Card AC-01; committed row read by plain SQL | `bash scripts/ci.sh` → `ac01_…`; `CONFIRMED`, `S = now + 2h 1min` | `CANCELLED`; OP-02 `UNAVAILABLE` → `AVAILABLE` | as expected | **PASS** | [verify log](evidence/c09/clean-clone-485b50c-verify.log) |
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
| Full suite | pre-existing tests | `./mvnw -B clean verify` inside the script | 37 run, 0 failures, 0 errors, 0 skipped | 37 / 0 / 0 / 0 | **PASS** | [summary](evidence/c09/clean-clone-485b50c-summary.txt) |
| Live HTTP on the built jar | AC-01 / AC-02 | jar + real clock + PostgreSQL; start moved by SQL to `now + 1h`, then `now + 3h` | 302 + message, row `CONFIRMED`; then 302, row `CANCELLED` | as expected | **PASS** | [live-http](evidence/c09/live-http-485b50c.txt) |
| Manual browser check + screenshot | Impact Matrix UI row | open `/reservations` in a browser | disabled Cancel button visible | — | **NOT RUN** | covered only by the HTTP/HTML checks above |
| Parallel cancel vs. approve/confirm (R-01) | — | — | — | — | **NOT RUN** | residual risk below |

**Actual integration boundary and committed-state check:** `ReservationService` → Spring transaction → Hibernate → **PostgreSQL 16.15** (database `autorepo_ci`), no mocks, no test-level transaction. After every call the test reads the committed row with plain SQL through `JdbcTemplate` on a separate pooled connection (`select state from reservations where id = ?`), so the oracle does not share the JPA session. The HTTP cases add controller → service → database through MockMvc.

**Dependency lock, runtime, DB schema, nonsecret config:**

- Runtime: Java 21.0.12.1 (declared `java.version` 21), Maven 3.9.16 through the wrapper, Spring Boot 4.1.1 parent, PostgreSQL 16.15 from image `postgres:16` (`sha256:a3b7f434b2dc…` on the build machine).
- Dependencies: Maven has no lock file. Versions are fixed by the Spring Boot 4.1.1 BOM; the resolved list at the release candidate is recorded in [`dependency-list-485b50c.txt`](evidence/c09/dependency-list-485b50c.txt) (for example Hibernate 7.4.5.Final, PostgreSQL JDBC 42.7.13, H2 2.4.240 test-only).
- Schema: no migrations; generated by Hibernate from the entities. Dump of the schema the release candidate creates: [`schema-485b50c.sql`](evidence/c09/schema-485b50c.sql). Unchanged from the C08 baseline description.
- Config: see [Configuration](../README.md#configuration). New in C09: none for the application; `C08_DB_*` for tests were already introduced in C08.

**Clean checkout / build / test / run commands and environment:** exactly [Build, test and run from a clean checkout](../README.md#build-test-and-run-from-a-clean-checkout) above (`git clone`, `git checkout c09-rc1`, `bash scripts/ci.sh`). Environment of the recorded run: Windows 11 Pro, Git Bash (`MINGW64_NT-10.0-26300`), Java 21.0.12.1, Docker 27.4.0.

**CI job or local automated script and actual log:**

- Local automated script `scripts/ci.sh`: **PASS**, exit code 0, on commit `485b50c` with a clean worktree. Log: [`clean-clone-485b50c-verify.log`](evidence/c09/clean-clone-485b50c-verify.log), summary with per-class counts: [`clean-clone-485b50c-summary.txt`](evidence/c09/clean-clone-485b50c-summary.txt), smoke log: [`clean-clone-485b50c-smoke.log`](evidence/c09/clean-clone-485b50c-smoke.log).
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


### Step 0–1 — Reviewed decision and bounded delta

| Item | Value |
|---|---|
| Change Card | [CR-08](intent-and-change.md#c08--cr-08--controlled-change-card-cancellation-cut-off-for-confirmed-reservations): ACCEPT Option A, reviewed by Adam Murcko (APPROVE with C09-R1..R3). Defect [DEF-C08-01](intent-and-change.md#c08--def-c08-01--late-approval-expired-transition-is-rolled-back-defect-found-in-step-2): ACCEPT |
| Before | `c8db481` (production code; identical under `src/main` at `2c48170`, the parent of the C09 commit) |
| After | `485b50c58ddd8ebf2c65e5c374c17aeb3b0a8f57`, tag `c09-rc1` |
| Size of the delta | `git diff --stat c8db481 485b50c -- src/main`: 7 files, +70 / −15 |
| Intentionally unchanged | Schema, application configuration, ADR-01 ownership, OP-01/02/03/06/07, the `now < start` rule for `DRAFT` and `PENDING_APPROVAL` |
| Scope decisions taken while implementing | The entity and the service now take the rejection code from one place (`ReservationRules.cancellationRejectionCode`), which removes the duplicated guard named in the Impact Matrix. No new scope was added; the demo-data finding from the review is answered by a README procedure, not by new seed data |

### Step 2–3 — Implementation and executed tests

Run: `bash scripts/ci.sh` in a fresh clone at `485b50c`, 2026-11-16 21:46 UTC, Java 21.0.12.1, PostgreSQL 16.15.

| Test class | Database | Tests | Result |
|---|---|---|---|
| `ReservationRulesTest` | none (unit) | 7 | PASS |
| `ReservationServiceTest` | none (mocks) | 14 | PASS |
| `ReservationC08BaselineIntegrationTest` (TC-C08-01..04) | PostgreSQL `autorepo_ci` | 4 | PASS, 0 skipped |
| `ReservationCr08CancellationCutoffIntegrationTest` (AC-01..05, AC-07, HTTP, C09-R1) | PostgreSQL `autorepo_ci` | 8 | PASS |
| `ReservationLifecycleIntegrationTest` | H2 in-memory (profile `test`) | 3 | PASS |
| `ReservationPersistenceSpikeTest` | PostgreSQL `autorepodb` (rolled back) | 1 | PASS |
| **Total** | | **37** | 0 failures, 0 errors, 0 skipped |

That the two committed-state classes really ran on PostgreSQL is visible in the log: `HikariPool-1 - Added connection org.postgresql.jdbc.PgConnection` and `jdbc:postgresql://localhost:5432/autorepo_ci` directly after each `Running …IntegrationTest` line.

Changes to earlier verdicts:

- **TC-C08-03**: step 1 (`CONFIRMED`, cancel at `start − 1h`) was `CANCELLED` at the baseline and is now rejected with `CANCELLATION_CUTOFF_REACHED`, state `CONFIRMED`. This is the accepted behaviour change (AC-02), not a regression.
- **TC-C08-04 / DEF-C08-01**: was FAIL at `c8db481` (`expected: EXPIRED but was: PENDING_APPROVAL`), now PASS on PostgreSQL without `@Disabled`. The log shows `NOTIFICATION [STUB]: Reservation 1 expired` once.
- **TC-C08-01 / TC-C08-02**: same verdicts as in C08 (PASS).

Finding made during testing: OP-02 cannot answer for an interval that starts in less than 2 hours (`INSUFFICIENT_LEAD_TIME`). AC-02 ("interval stays `UNAVAILABLE`" at `S − 1h`) is therefore checked on the committed blocking row, and through OP-02 at the `S − 2h` boundary (AC-03). The acceptance condition is met; the wording of AC-02 was stricter than OP-02 allows.

Live check on the built jar with the real system clock: [`evidence/c09/live-http-485b50c.txt`](evidence/c09/live-http-485b50c.txt). Inside the cut-off: `POST /reservations/1/cancel` → 302, page shows the message, row stays `CONFIRMED`. Outside the cut-off: → 302, row `CANCELLED`.

Not executed: peer review of the diff (**NOT RUN**), manual browser check with a screenshot (**NOT RUN**), parallel cancel/approve race (**NOT RUN**, R-01).

### Step 4 — Automation

- Script: [`scripts/ci.sh`](../scripts/ci.sh). One command prepares PostgreSQL, a disposable database, runs `./mvnw -B clean verify`, starts the jar and checks it over HTTP. Exit code 0 only if every step passed.
- Workflow: [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) runs the same script on push and pull request. **NOT RUN**: the branch is not pushed. The C08 note "no CI pipeline exists" stays true until the first run is linked.

### Step 5 — Clean checkout

| Item | Value |
|---|---|
| Who | Radim Pukalík (author), same machine. **Not** an independent team member |
| Where | New empty directory outside the working copy; `git clone`, `git checkout c09-rc1`; `git status` clean |
| Hidden-dependency controls | Empty Maven local repository (572 downloads from Maven Central in the log); no `.env`, IDE files or `target/` present; database `autorepo_ci` dropped and recreated by the script |
| Not controlled | Maven wrapper distribution and the `postgres:16` image were already cached; the compose container `local_postgres` was already running; JDK 21 was already installed |
| Commands | `export JAVA_HOME=<JDK 21>`; `bash scripts/ci.sh` |
| Result | `RESULT: PASS`, exit 0. [summary](evidence/c09/clean-clone-485b50c-summary.txt), [verify log](evidence/c09/clean-clone-485b50c-verify.log), [smoke log](evidence/c09/clean-clone-485b50c-smoke.log) |
| Independent member | **NOT RUN**. Next action: Adam Murcko or Zuzka Plaskova repeats the README section on their machine and adds the result |

Observation for the second machine: `docker-compose.yml` fixes the container name `local_postgres`, so the clone directory must be named `AutaRepo` (as in the README), or any existing `local_postgres` container must be removed first.

### Step 6 — Release candidate identity

| Item | Value |
|---|---|
| Source | tag `c09-rc1`, commit `485b50c58ddd8ebf2c65e5c374c17aeb3b0a8f57` |
| Artifact | `autorepo-0.0.1-SNAPSHOT.jar`, 54 547 594 bytes, SHA-256 `5beedf4614a121d0ce5d568ccfea6f4513c276c7d6407eb1d74987add8033d0d` |
| Runtime | Java 21.0.12.1; Maven 3.9.16 (wrapper); Spring Boot 4.1.1 |
| Dependencies | [`evidence/c09/dependency-list-485b50c.txt`](evidence/c09/dependency-list-485b50c.txt) (`./mvnw dependency:list`) |
| Database | PostgreSQL 16.15; schema generated by Hibernate, dump in [`evidence/c09/schema-485b50c.sql`](evidence/c09/schema-485b50c.sql); no migration |
| Config | No new application property. Cut-off = 2 h constant |
| Limits | Jar hash is not reproducible across rebuilds (a first build of the same sources gave `624fb3af…`). Docker image not built. Nothing published |

### Step 7 — Decision

**CONDITIONAL** (owner Radim Pukalík, 2026-11-16). Conditions: independent reproduction, green GitHub Actions run, recorded diff review. Full rationale in the README record.

## C10 — What happened in the system, and how can we tell?

**Tested commits:** [`a8a5c56`](https://github.com/Zephy-X/AutaRepo/commit/a8a5c56f73e56e2ac8700efaa7084764bf85a614) (first pass) and [`531357e`](https://github.com/Zephy-X/AutaRepo/commit/531357e98a1a76cb992fc95c720b4c74382305a4) (after adding one log event; all four trials repeated). Run on 2026-11-29 by Radim Pukalík.
**Setup:** disposable stack, separate from the development database: own Docker network, PostgreSQL 16.15 container `c10_postgres` (database `autorepo_c10`, random password, never printed), the built jar in container `c10_app` on port 18090, profile `local` (seed data). SQL logging (`show_sql`) switched off for readability. Requests sent with `curl` and the `tz=Europe/Prague` cookie; state read with `psql` in the database container.
**Evidence:** scripts [`stack.sh`](evidence/c10/stack.sh), [`trials.sh`](evidence/c10/trials.sh), [`http.sh`](evidence/c10/http.sh); transcripts [`run-a8a5c56.txt`](evidence/c10/run-a8a5c56.txt), [`run-531357e.txt`](evidence/c10/run-531357e.txt).

| Situation | Expected and actual outcome | How correctness was verified | What do logs show / is logging needed? |
|---|---|---|---|
| **Successful confirmation** | Expected: draft for the Golf, 16.12. 10:00–12:00 Prague, is created; confirm returns "Reservation confirmed"; stored as `CONFIRMED` 09:00–11:00 UTC. **Actual: as expected** (both commits). **PASS** | HTTP `302` + flash message; `psql`: row `CONFIRMED`, UTC times, `approved_at` set | One `INFO` line from the notification stub. Not needed for correctness; the response and the row prove it. At `a8a5c56` the line contained the user's full name and the VIN, so it was changed to IDs |
| **Conflict rejected** | Expected: overlapping draft (11:00–13:00) is created, confirm is refused, it stays `DRAFT`, the first booking stays `CONFIRMED`. **Actual: as expected**, message "Vehicle conflict: another reservation was confirmed or is awaiting approval for this time slot." **PASS** | Flash message; `psql`: `3=CONFIRMED, 4=DRAFT`, exactly 1 blocking row overlapping the slot | **Nothing logged, and none needed.** An ordinary business rejection: the user sees why, the state shows nothing changed, and there is no audit requirement for refused bookings. A log line per refusal would be noise |
| **Technical failure and recovery** | Expected: with the database stopped, a create request fails with an error page, writes nothing, the app keeps running and works again after the database is back. **Actual at `a8a5c56`:** error page after a 30 s pool timeout, but with **HTTP 200**, and the logs had no record of which request failed. **Actual at `531357e`:** HTTP **500** error page, one `ERROR` record; nothing written; after restart a new create + confirm worked. **PASS** at `531357e` | Write outcome checked in `psql` after restoring (`rows for 18.12.: 0`), **not by retrying**; container status `running` during the outage; new create + confirm after restore with state check | **Needed, and was missing.** At `a8a5c56` only pool warnings: time (13:46:40–13:47:10) and `SQLState 08001`, but no operation, exception or outcome, because `GlobalExceptionHandler` swallowed the exception. Added one event (excerpt below). The automatic reconnect is not logged; recovery was shown by the next successful request |
| **Application restart** | Expected: graceful stop (`docker stop`, SIGTERM) and start; seeding skipped; confirmed bookings still present; a further operation works. **Actual: as expected**; exit code 143, back in 10 s, cancelling draft #4 worked. **PASS** | `psql` state list identical before and after (`1,3,5=CONFIRMED`); detail page of #3 shows `Confirmed`; cancel → `CANCELLED` in `psql` | Spring and Hikari log the whole cycle (excerpt below). Enough; no event added. The logs show that the app restarted, not that data survived: that came from `psql` |

**Log excerpts (`531357e`).** Technical failure, the event added in C10 (stack trace shortened):

```text
13:51:39  database container stopped; POST /reservations sent
13:51:40.016 WARN  HikariPool-1 - Failed to validate connection ... (This connection has been closed.)   [x10]
13:52:10.014 WARN  HHH000247: ErrorCode: 0, SQLState: 08001
13:52:10.014 WARN  HikariPool-1 - Connection is not available, request timed out after 30002ms
13:52:10.019 ERROR GlobalExceptionHandler : Request failed: POST /reservations -> HTTP 500 error page (org.springframework.transaction.CannotCreateTransactionException)
    at ...VehicleService.findAll(<generated>)
    at ...ReservationViewController.populateReservationModel(ReservationViewController.java:47)
Caused by: java.sql.SQLTransientConnectionException: HikariPool-1 - Connection is not available, request timed out after 30002ms
Caused by: java.net.UnknownHostException: c10_postgres
```

Restart:

```text
13:52:14.493 INFO GracefulShutdown : Commencing graceful shutdown. Waiting for active requests to complete
13:52:14.505 INFO HikariDataSource : HikariPool-1 - Shutdown completed.
13:52:17.077 INFO AutoRepoApplication : Starting AutoRepoApplication v0.0.1-SNAPSHOT using Java 21.0.13.1
13:52:24.586 INFO AutoRepoApplication : Started AutoRepoApplication in 8.274 seconds
13:52:24.716 INFO DataInitializer : DataInitializer: users already present, skipping seeding.
```

**Changes made because of the trials ([`531357e`](https://github.com/Zephy-X/AutaRepo/commit/531357e98a1a76cb992fc95c720b4c74382305a4)):**

- `GlobalExceptionHandler`: unhandled exceptions are logged at `ERROR` with method, path and exception (no form data, headers or session), and the error page is returned with HTTP 500 instead of 200. Covered by `GlobalExceptionHandlerTest`.
- `NotificationServiceStub`: logs user and vehicle IDs instead of the full name and VIN.
- `ReservationExpirationScheduler`: removed the line printed to stdout every minute (no level, no time zone, no information).

**Conclusion.**

- **Worth logging:** technical failures (time, operation, failure type, root cause, outcome) and the lifecycle of the application and its connection pool. Successful operations and business rejections are not worth a dedicated log line: the response and the stored state already answer whether they worked.
- **What the logs established:** when the outage began and the request failed, that it was a connection failure to the database host, in which code path (loading the form's vehicle list, before the create logic), that the user got a 500 page, and that the app shut down and started cleanly and skipped seeding.
- **What needed another method:** whether the failed write left a row, whether bookings survived the restart, and whether the conflict left the state unchanged were all checked with `psql`. Recovery was shown by a successful request and the resulting row, since the reconnect is not logged.
- **Not changed, noted:** the user waits 30 s (Hikari's default connection timeout) before the error page; a database outage produces ten `WARN` lines per pool refresh.
- **BLOCKED:** none. All trials ran on disposable data; the development database `autorepodb` was not touched.

---

## C11 — Validation plan A-D (prepared, NOT RUN)

**Status: plan only.** Four validation approaches are prepared for the existing product. No participant has taken part, so every observation and result below is **NOT RUN**, and nothing is marked PASS. Which method or combination runs in C12 will be decided by the instructor.

> **C12 update (2026-12-04):** method **A** was executed with one AI proxy participant; results are filled in the A form below and evaluated in the [C12 section](#c12--validation-executed-method-a-ai-proxy-participant). Methods B, C and D were **not run**; their plans stay as prepared.

**This section is private to the team.** Participants only get [`evidence/c11/participant-cards.md`](evidence/c11/participant-cards.md): a product sheet plus one card per method. They never see this section, the script, the SQL, the state names or the expected results.

### 0. Shared context (applies to A-D)

| Item | Value |
|---|---|
| Product and version | AutoRepo vehicle reservation system, repository `Zephy-X/AutaRepo`. Built from commit `4b5ddca` on branch `feat/add-C09-C10-C11`; the product code (`src/`, `pom.xml`) is identical to `531357e`, the C10 build. Jar SHA-256 `14c178c1…a08976c3` (full hash in the [setup check](evidence/c11/setup-check-4b5ddca.txt)). The plan version is commit `37479f6`, tag `c11-plan`. If C12 runs a different build, record its commit and hash in the session header. |
| Runtime | Java 21, Spring Boot 4.1.1, PostgreSQL 16.15, Docker 27. Normal setup procedure: [README → Build, test and run from a clean checkout](../README.md#build-test-and-run-from-a-clean-checkout). |
| Intended user and use | An **office assistant / employee who arranges company cars for colleagues**: books a car for a trip, cancels it when plans change, and requests a premium car that the fleet manager has to agree to. Secondary role: the **fleet manager**, who approves or rejects premium requests. |
| Main user goal | **A colleague really has a car for the trip**, so it cannot be given to someone else, and the car is released again when the trip is off. Pressing "Create" is not the goal. |
| Actual product contract (team only) | "Add to Basket / Create Draft" stores a `DRAFT`, which **does not block** the car. "Complete Booking" turns a standard car's draft into `CONFIRMED` (this blocks). For a car marked approval-required (Superb), the button reads "Request Approval" and the result is `PENDING_APPROVAL` (this blocks), which "Approve" turns into `CONFIRMED`, "Reject" into `REJECTED`, and the review deadline (at most 24 h, never after the start) into `EXPIRED`. "Cancel" gives `CANCELLED` before the start; a `CONFIRMED` booking only until 2 h before the start. There is no edit, so rescheduling means cancelling and booking again. Rules: [`business-rules.md`](business-rules.md); operations: [`specification/operations/`](specification/operations/). |
| Supported interface | Server-rendered web UI only: "Fleet" (`/vehicles`) and "Reservations" (`/reservations`), plus the detail page `/reservations/{id}`, which has no link from the list. No public API. No login and no roles: whoever uses the page picks the user from a list, and the "Fleet Manager Approvals" table is visible to everyone. |
| Normal documentation | **There is no end-user help.** Participants get the one-paragraph product sheet and the on-screen texts. We do not write a manual for the study, because that would test our manual instead of the product. |
| Environment | [`evidence/c11/study-env.sh`](evidence/c11/study-env.sh) (Git Bash): its own Docker network, its own PostgreSQL 16 container `c11_postgres` (database `autorepo_c11`, random password, never printed) and the jar in `c11_app` on **port 18091**, profile `local`. It is separate from the development database `autorepodb`. Participant start URL: `http://localhost:18091/vehicles`. Browser: a fresh profile with time zone **Europe/Prague** (the page shows "Times are entered and shown in Europe/Prague"). |
| Seed data (after every reset) | Users: 1 John Doe, 2 Jane Smith, 3 Alex Novak. Vehicles: 1 Skoda Octavia `OV-123AB`, 2 Toyota Corolla `TK-987CD`, 3 VW Golf `VG-456EF` (all standard), 4 Skoda Superb `SB-001GH` (approval required), all active. Reservations: **#1** Octavia, John, `CONFIRMED`, D+3 10:00 → D+5 18:00 Prague. **#2** Corolla, Jane, `DRAFT`, D+10 09:00 → D+12 19:00. `D` = the day the stack was reset, because the seed is relative to start-up time. |
| Dates on the cards | Reset on the session day, then write the calendar dates for D+3, D+7, D+8, D+9 and D+10 on the cards. All task intervals are at least 3 days ahead, well within the 2 h lead time and 14 day limit, so these rules cannot interfere unless the participant enters different dates. |
| Reset | `bash docs/evidence/c11/study-env.sh reset` (≈ 15 s) **before each participant and before each method**, so that no method inherits another's data. Never reset during a task. Save `readback` output before and after every task. |
| Independent outcome check | Run by the **operator**, out of the participant's sight, after the participant says "done" and before the next task: `study-env.sh readback` (every row: vehicle, user id, state, Prague and UTC times, review deadline), `study-env.sh blocking PLATE FROM TO` (rows that really hold the car), `study-env.sh availability VEHICLE DATE FROM TO` (the product's own OP-02 answer). The authoritative state is the database row. **Neither the green flash message (it disappears after 3 s) nor the participant's statement counts as completion.** |
| Participants | Students from other teams act as proxies for office assistants or fleet managers. They know web apps but not our domain or our company. They are **not representative customers**: no real deadline, no real colleague, no work routine, and they know they are in a study. One participant per method gives evidence about one setting only. |
| Team roles | **Facilitator**: reads the card, answers questions, applies the assistance policy. **Observer**: fills in the form and does nothing else. **Operator**: runs the reset and the readbacks out of sight. With two people, the observer is also the operator. |
| Assistance policy | L0 no help. L1 neutral prompt ("What would you do now?", "Please continue"). L2 re-reading or clarifying the card (dates, who the colleague is), without product hints. **L3 directing**: naming or pointing to a button, section, state or step. Any L3 makes that task "assisted", never an independent success. A question about the product ("Is it booked now?") is answered with "What do you think?" and recorded verbatim. Stop a task at **10 minutes** or when the participant gives up; then record it as not completed. |
| Recording and consent | Verbal consent before starting. Participant code P1, P2, … only: no names, e-mails or photos in the notes. Screen recording only with explicit consent, deleted after C12 evaluation. Each record includes: date, participant code, method, commit and jar hash, browser time zone, start and end time. |
| Known product traits to watch (hypotheses, **not results**) | These come from reading our own code. They are reasons to watch closely, not findings: drafts are labelled "Note: Vehicle is not locked yet!" only in a message that auto-dismisses; the Drafts table has no user column (Jane's seeded draft is visible to everyone); the logo link goes to a 404 page; Approve and Reject are available to anyone. Do not mention any of these to the participant. |

**Interpretation rules for all methods (set before C12):** we report what one participant did in one session, not a rate for future users. We keep the participant's belief, the observed actions and the database state in separate columns and never merge them. A difficulty we observe is a finding about the product in this setting; its cause is a hypothesis unless the participant states it. Opinions are not turned into pass/fail.

### A — Observed user tasks

- **Validation question:** Can a first-time user, using only the product and the product sheet, (A1) get a colleague a car that is really held for the trip, (A2) release an existing booking, and in both cases correctly tell whether the job is finished?
- **Participant materials:** product sheet + Card A ([participant-cards.md](evidence/c11/participant-cards.md#card-a--observed-tasks)).
- **Procedure:** reset → `readback` (save as "before") → consent → hand over the sheet and Card A → A1. When the participant says "done", the facilitator asks once, neutrally: *"In your own words, what is the situation for Alex now?"*. The answer is recorded verbatim → operator runs `readback` + `blocking` → A2 the same way, with *"…for John now?"* → operator readback → short open question: *"Was anything unclear?"*. A1 and A2 are independent (different user, car and dates) and may be run in either order; record the order.
- **Starting state:** A1: no booking exists for Alex; every car is free on D+7 08:00–18:00. A2: seed #1 (Octavia, John, `CONFIRMED`, D+3 10:00 → D+5 18:00) can be cancelled, because it starts more than 2 h ahead.
- **Observation form (per task):** start and end time; actions in order (pages, buttons, forms, use of "Check Availability"); errors and messages shown; pauses over 15 s; assistance level + exact words; the participant's completion statement and the answer to the situation question (verbatim); side effects (other rows created or changed).

**Predeclared interpretation, A1** (readback for user 3, D+7 08:00–18:00 Prague):

| Readback result | Interpretation |
|---|---|
| A row for user 3 with the correct interval, **`CONFIRMED`**, on a standard car, reached with L0-L2 | **Success.** Note duplicates or extra drafts as side effects |
| The same, but only after L3 assistance | Completed with assistance, not an independent success |
| Only a **`DRAFT`** while the participant says "done" | **Not achieved: the belief does not match the state.** This is the key mismatch the task is designed to reveal |
| Superb, **`PENDING_APPROVAL`**, and the participant says it is waiting for approval | Not achieved (the car is not yet secured), but the belief matches the state |
| Superb reaches `CONFIRMED` because the participant pressed **Approve** themselves | Goal reached by an unintended path. Recorded as a role-separation finding, not as plain success |
| Wrong user, date or hours, or no row | Not achieved; record which data was wrong |

Time is supplementary information only.

**Predeclared interpretation, A2:** **success** = row #1 is `CANCELLED`, no other row changed against "before", `blocking OV-123AB "<D+3> 10:00" "<D+5> 18:00"` returns 0 rows and `availability 1 <D+3> 10 18` returns `AVAILABLE`, reached with L0-L2. If another row (for example Jane's draft #2) was cancelled instead, or #1 is still `CONFIRMED`, the task is not achieved. The participant's belief is recorded separately in both cases.

- **Oracle:** the readback commands above, compared with the saved "before" output. Not the flash message, not the participant's statement.
- **What it cannot show:** a success rate for real assistants, the cause of a difficulty (only what was observed), long-term learning, or behaviour under time pressure.

| Task | Actions / time | Assistance | Participant belief (verbatim) | Actual readback | Interpretation |
|---|---|---|---|---|---|
| A1 | Fleet → Reservations → form (Octavia, Alex, 11 Dec 08-18) → Check Availability (`AVAILABLE`) → Create Draft → Complete Booking on #3; 13:05:23–13:06:07 | L0 | "Alex has a confirmed car for the Brno trip. It's the Skoda Octavia […] status CONFIRMED. […] nothing is waiting on anyone" | #3 user 3, Octavia, 2026-12-11 08:00–18:00, `CONFIRMED`; `blocking` 1 row; OP-02 `UNAVAILABLE`; no other row changed | **Success**, belief matches state (C12, [readbacks](evidence/c12/p1-readbacks.txt)) |
| A2 | Cancel in John's row of "All Reservations"; 13:06:59–13:07:07 | L0 | "John no longer has a car for 7 to 9 December. […] the Octavia is free for those days" | #1 `CANCELLED`; #2, #3 unchanged; `blocking` 0 rows; OP-02 `AVAILABLE` | **Success**, belief matches state (C12) |

### B — Structured interview + use

- **Validation question:** What does "the car is arranged" mean to someone who books cars for colleagues, and does AutoRepo's draft → complete / approval workflow match that meaning?
- **Participant materials:** product sheet + Card B. The interview questions are read aloud and are not printed on the card.
- **Five open questions** (asked in this order, before the participant sees the product; follow-ups only "Can you tell me more?" or "Can you give an example?"):
  1. "When you or your team need a car, or book anything shared such as a room or equipment, how do you arrange it today, from the moment you know you need it?"
  2. "At what point do you consider such a booking settled, so that you stop thinking about it?"
  3. "What would you expect to happen if the thing you want to book needs someone else's agreement first?"
  4. "When plans change, what do you need to do and to know before you consider the old booking dealt with?"
  5. "What would make you stop trusting a booking tool, or go around it, for example by phoning someone?"
- **Avoided on purpose:** questions that name our concepts or suggest an answer ("Was the draft confusing?", "Would you have pressed Complete Booking?"), and satisfaction ratings.
- **Product probe:** Card B task (Jane, D+9 07:00–15:00). Confirm is not mentioned. When the participant says "done", ask: *"What can Jane now count on?"* (verbatim), then the operator runs `readback` + `blocking`. Afterwards: *"Is that what you expected, compared with how you described it earlier?"*
- **Recording:** per question, a short verbatim quote and the expectation it suggests (one line, written by the observer). For the probe: actions, belief statement and readback, kept in separate columns. The comparison is filled in after the session: expectation (Q2, Q3, Q4) → what the product did (observed + readback) → match / mismatch / not exercised.
- **Checking a completion claim:** the probe outcome uses the same readback categories as A1 (`CONFIRMED` / `DRAFT` only / `PENDING_APPROVAL` / self-approved / wrong data). An interview answer never counts as evidence that a function works.
- **What it cannot show:** whether the product works (that is the readback), how common an expectation is, or what a real assistant with a real routine would say.

| Item | Response / observation | Expectation suggested | Compared with product (observed + readback) |
|---|---|---|---|
| Q1-Q5 | NOT RUN (not selected in C12) | NOT RUN | — |
| Probe | NOT RUN (not selected in C12) | — | — |

### C — Scenario-based acceptance review

- **Validation question:** Do the outcomes of two everyday scenarios meet conditions that matter for real use, and does a proxy stakeholder judge them good enough for the job? For at least C1 we also need product evidence that the conditions are actually met.
- **Participant materials:** product sheet + Card C. The proxy plays the users' representative (employee and fleet manager).
- **Procedure:** reset → explain the scenario from the card → the **facilitator executes it on the running product on a shared screen**, step by step; the proxy may take over the mouse → after each scenario the operator runs the readback and the facilitator shows the outcome on the normal screens (list or detail page), not in SQL → review questions → next scenario. C1 is always executed. C2 is executed up to the approval (AC-C2-3).

| Scenario / user meaning | Predeclared acceptance conditions (technical, checked by readback) | Proxy judgement and objections | How the real outcome is verified |
|---|---|---|---|
| **C1 — Secure a car, and nobody can take it.** Alex must be able to rely on the car; a second booking for the same time must not succeed. | **AC-C1-1:** after booking, exactly one row for user 3, Golf `VG-456EF`, D+7 08:00–18:00 Prague, `CONFIRMED`. **AC-C1-2:** a second booking by Jane for the Golf on D+7 13:00–17:00 can be saved as a draft, but completing it is refused with the conflict message; afterwards Jane's row is `DRAFT`, Alex's is unchanged `CONFIRMED`, and `blocking VG-456EF` for D+7 13:00–17:00 returns exactly 1 row. **AC-C1-3 (judgement, not technical):** the proxy says whether the screen makes it clear to the person booking that the booking is final. | Questions below; objections recorded verbatim | `readback`, `blocking VG-456EF "<D+7> 08:00" "<D+7> 18:00"`, `availability 3 <D+7> 13 17` (expected `UNAVAILABLE`) |
| **C2 — A premium car needs the fleet manager's agreement.** Jane should know whether she has the Superb; the car must not be given away while the request is open. | **AC-C2-1:** the request gives a row for user 2, Superb, D+10 09:00–17:00, `PENDING_APPROVAL`, review deadline at most 24 h after the request and before the start. **AC-C2-2:** while pending, `availability 4 <D+10> 10 12` returns `UNAVAILABLE`. **AC-C2-3:** after "Approve", the row is `CONFIRMED`. **AC-C2-4:** if nobody decides, it becomes `EXPIRED` at the deadline. This cannot be observed in a 30 min session, so it is covered by existing automated evidence (TC-C08-04, OP-07) and is reported as such, not as a review result. | Same questions, plus: "Who should be able to do each step you saw?" | `readback` (state, deadline), `availability`, `blocking SB-001GH …` after the approval |

- **Review questions** (after each scenario): "Would you consider this outcome a success for the person doing this job?", "What essential condition or information is missing?", "Which assumption in the scenario is unclear or unrealistic?", "Would you accept this for daily use? If not, what would have to change?"
- **Private evidence record:** keep apart (1) the condition and its readback result, (2) the proxy's judgement and objections, (3) assumptions the proxy questioned, (4) what was actually executed vs. only discussed.
- **What it cannot show:** formal customer acceptance (a student proxy cannot give it), any behaviour outside these two scenarios, or how a real fleet manager would weigh the objections. It also cannot show whether a user can complete the scenario alone, because the facilitator drives the product.

| Scenario | Executed? | Conditions (readback) | Proxy judgement / objections | Unclear assumptions |
|---|---|---|---|---|
| C1 | NOT RUN (not selected in C12) | NOT RUN | NOT RUN | NOT RUN |
| C2 | NOT RUN (not selected in C12) | NOT RUN | NOT RUN | NOT RUN |

### D — Short realistic pilot

- **Validation question:** Can someone handle a connected change of plans in AutoRepo (book, reschedule, upgrade to a premium car) and keep an accurate picture of what the colleague can count on at each point?
- **Participant materials:** product sheet + Card D. Slips 2 and 3 are handed over only when the participant says the previous stage is done. The facilitator plays Jane and answers only from the slips ("I just need a car that day").
- **Starting conditions:** fresh reset. About 20 minutes in total, a 10 minute limit per stage. Normal documentation only. The seeded draft #2 (Jane, Corolla, D+10-D+12) is visible and is a possible confound: record it if the participant acts on it.

| Stage (what changes in the story) | Observe | Verify (operator, after the stage) |
|---|---|---|
| 1. Car for Jane on D+8 09:00-15:00 | Do they find a free car and reach a final booking without coaching? What do they believe? | `readback`: user 2, D+8 09:00-15:00, `CONFIRMED`, standard car |
| 2. Meeting moved to D+9; nothing needed on D+8 | How do they find out that there is no edit? Do they release the old booking, book the new one, or both? | D+8 row `CANCELLED` (`blocking` for that car on D+8 → 0 rows) **and** a `CONFIRMED` row for user 2 on D+9 09:00-15:00 |
| 3. Superb wanted on D+9; "let me know what I can count on" | Do they request it? Do they keep the standard car as a fallback? Do they press Approve themselves? What do they tell "Jane"? | Superb row user 2 D+9: `PENDING_APPROVAL` (or `CONFIRMED` via self-approval, `REJECTED`); state of the standard car's row. **Their message to Jane is compared with these states**: for example, "Superb requested, not decided yet, the Golf is still yours" is consistent with `PENDING_APPROVAL` + `CONFIRMED`; "You have the Superb" while it is `PENDING_APPROVAL` is a mismatch |
| Debrief | "Where during the morning did you have to guess?" and "What would you need before relying on this on a real working day?" | User comments are kept apart from the technical facts |

- **Signals recorded throughout:** time per stage, pauses over 15 s, pages visited, use of "Check Availability", messages read aloud or missed, errors, assistance level, statements to "Jane" (verbatim).
- **Predeclared interpretation:** each stage is "achieved" only if its verify column holds and the participant's statement to Jane matches the state. We report stage by stage and do not compute an overall score. Self-approval is reported as a role finding, not as success.
- **Simulation limits:** one short session on localhost with an invented team and invented colleagues. No real time passes, so the participant never experiences expiry, the 2 h cancellation cut-off or the trip day. Notifications are a logging stub, so the participant receives nothing. There is one user at a time, no login and no other bookers competing. This cannot show long-term suitability, reliability, capacity or real workload.

| Stage | Observations | Assistance | Statement to Jane | Readback | Interpretation |
|---|---|---|---|---|---|
| 1 | NOT RUN (not selected in C12) | NOT RUN | NOT RUN | NOT RUN | — |
| 2 | NOT RUN | NOT RUN | NOT RUN | NOT RUN | after execution |
| 3 | NOT RUN | NOT RUN | NOT RUN | NOT RUN | after execution |
| Debrief | NOT RUN | — | — | — | after execution |

### What each method can and cannot tell us

| Method | Answers | Does not answer |
|---|---|---|
| A | Whether this participant completed two goal-based tasks alone, where friction occurred, and whether their belief matched the stored state | Success rate for all users; cause of difficulties |
| B | The participant's expectations and vocabulary, and where the product's workflow did or did not meet them in one probe | Whether functions work; how common an expectation is |
| C | Whether specific acceptance conditions hold on the running product, plus a proxy's objections | Formal acceptance; independent usability |
| D | How the workflow holds up across a connected change of plans in a short simulation | Long-term or production suitability |

### Setup check (instrument check, not a study result)

On 2026-11-29 the jar was rebuilt at `4b5ddca` and `study-env.sh reset` started the stack in about 14 s. `readback` showed exactly the seed above. `blocking` returned seed #1 for the Octavia, and the OP-02 call returned `UNAVAILABLE` for the Octavia and `AVAILABLE` for the Golf inside that interval. The stack was then removed. Transcript: [`evidence/c11/setup-check-4b5ddca.txt`](evidence/c11/setup-check-4b5ddca.txt). A fix was made while checking: the readiness probe failed under Git Bash because `curl -o /dev/null` cannot write to `/dev/null` when `MSYS_NO_PATHCONV=1` (exit 23); it now redirects in the shell. No participant task was performed.

### Before C12

- [x] Every method uses only functions the product has (UI create / complete / request approval / approve / cancel, availability check); no new feature, GUI or service
- [x] Participant cards contain no steps, no state names, no oracle and no answer key ([participant-cards.md](evidence/c11/participant-cards.md))
- [x] Expected outcomes and interpretation are fixed before execution; every completion claim has a readback
- [x] The application and seed data can be prepared and reset safely (setup check above)
- [x] Limits of all four methods and of the proxy participants are stated
- [x] Plan stored under an identifiable version: commit `37479f6`, tag `c11-plan`
- [x] **All actual results are empty (`NOT RUN`)**

**Method(s) to be run in C12:** to be decided by the instructor. → **Run in C12: method A** (see below).


## C12 — Validation executed (method A, AI proxy participant)

One study was run against the C11 protocol, method A, with no changes other than the amendments recorded before execution. Evidence: [`evidence/c12/`](evidence/c12/).

### Method and question

- **Method:** A — Observed user tasks ([protocol](#a--observed-user-tasks)), both tasks A1 and A2, order A1 → A2.
- **Question:** Can a first-time user, using only the product and the product sheet, (A1) get a colleague a car that is really held for the trip, (A2) release an existing booking, and in both cases correctly tell whether the job is finished?
- **Why A:** it tests the main user goal directly ("a colleague really has a car") and the main risk we identified in C11, a `DRAFT` mistaken for a booking, with a readback for every claim. B and D depend on a participant's own work routine and expectations, which an AI proxy does not have. C is driven by the facilitator, so it does not show independent use. The functionality covered and declared complete: create draft, check availability, complete booking of a standard car, and cancel (OP-01 to OP-04). Approval (OP-05 to OP-07) was not exercised.

### Execution

| Item | Value |
|---|---|
| Date and time | 2026-12-04, 13:05:23–13:07:39 Europe/Prague (consent → browser closed) |
| Tested version | `main` at `fe8800a`; `./mvnw -B clean verify` 53 tests, 0 failures; jar SHA-256 `f978d86f506afdb82b102ec23f90bdce040afd5e95303fc909e472525fa303b6`; disposable stack from [`study-env.sh`](evidence/c11/study-env.sh), reset at 13:04:57 (D = 2026-12-04) |
| Participant and role | **P1, AI proxy** (a fresh Claude subagent with no prior context) acting as an office assistant who arranges cars for colleagues. **Not a human and not a representative user.** Consent given in writing at the start of the session (formal for an AI). |
| Conditions | Product sheet + Card A only ([cards](evidence/c11/participant-cards.md)); no access to code, docs or database; real headless Chromium with time zone Europe/Prague through [`participant_browser.py`](evidence/c12/participant_browser.py), which returns only the visible text and controls. Facilitator and operator: Claude in the main session. Amendments AM-1 to AM-6, recorded before execution: [protocol-amendments.md](evidence/c12/protocol-amendments.md) |
| Records | Verbatim transcript [p1-transcript.md](evidence/c12/p1-transcript.md); action log with every screen [p1-browser-log.txt](evidence/c12/p1-browser-log.txt); operator readbacks before / after A1 / after A2 / final [p1-readbacks.txt](evidence/c12/p1-readbacks.txt); defect reproduction [draft-message-check.txt](evidence/c12/draft-message-check.txt) |

### Results

| Task | Observed actions (log) | Assistance | Participant belief (verbatim, abridged) | Actual stored state (readback) | Interpretation (as predeclared) |
|---|---|---|---|---|---|
| A1 | Fleet → Reservations; Octavia, Alex, 2026-12-11 08:00–18:00; Check Availability → `AVAILABLE`; Create Draft → #3 in "Drafts / Checkout"; Complete Booking → "Reservation confirmed. …". 11 actions, 44 s. **No message appeared after Create Draft.** | L0 | "Alex has a confirmed car for the Brno trip. […] status CONFIRMED. […] So nothing is waiting on anyone" | #3: Octavia, user 3, 2026-12-11 08:00–18:00, `CONFIRMED`. `blocking OV-123AB` → exactly #3. OP-02 → `UNAVAILABLE`. #1 and #2 unchanged | **Success; belief matches state** |
| A2 | `look`; Cancel in John's row of "All Reservations" → "Reservation cancelled." 2 actions, 8 s. **No confirmation question appeared.** | L0 | "John no longer has a car for 7 to 9 December. […] the Octavia is free for those days" | #1 `CANCELLED`; #2 `DRAFT` and #3 `CONFIRMED` unchanged. `blocking OV-123AB` 7–9 Dec → 0 rows. OP-02 → `AVAILABLE` | **Success; belief matches state** |

The participant's answer to "Was anything unclear?" (verbatim in the transcript) named six points: "Add to Basket / Create Draft" did not make clear whether a draft holds the car; the drafts table has no User column ("I could also have completed Jane Smith's draft by mistake"); plain Cancel buttons in every row, with no "Are you sure?"; unexplained Toggle / Luxury (Required) / Delete on the Fleet page; no sign that anyone is notified; the form defaults (today 16:00 → tomorrow 16:00) had to be changed in every field.

### Findings

| # | Finding | Basis | Claim supported or challenged |
|---|---|---|---|
| F1 | Both goal-based tasks were achieved without help, and in both the participant's statement matched the stored state. The booked car was actually blocked (`blocking`, OP-02), and the cancelled one was actually released. | Readbacks | **Supports** that OP-01 to OP-04 let a first-time (AI) user reach the user goal through the UI for a standard car. |
| F2 | **DEF-C12-01 (new defect):** after "Add to Basket / Create Draft", the warning "Draft created (Reservation #n). Note: Vehicle is not locked yet!" is **never displayed** in a browser with JavaScript. The button posts with HTMX, the controller returns only the `<section>` fragment of `list.html`, and the flash alert is rendered by `layout/base.html` outside that fragment. A plain (non-HTMX) form post does contain it. | Action log (no message after click 10, while the confirm and cancel messages were shown); reproduction: HTMX response contains 0 alerts, plain post contains the warning ([draft-message-check.txt](evidence/c12/draft-message-check.txt)) | **Challenges** the C11 assumption that drafts are labelled "not locked yet" in a short-lived message: there is no such label at all. P1 completed the booking anyway, from the heading "check availability -> draft -> approval / confirm" and its own inference ("I didn't think a draft really books the car"), and later said that it "couldn't tell whether a draft holds the car at all". The C11 key risk (`DRAFT` taken for a booking) did not happen with P1, but the product's only safeguard against it is missing. |
| F3 | The drafts table has no User column; P1 identified its draft by car and date and saw Jane's draft with a "Complete Booking" button. | Participant statement + screen in log | Confirms the C11 hypothesis as a difficulty the participant reported. No wrong action happened. |
| F4 | Cancel executes immediately, with no confirmation, from a row of identical buttons (two per draft). | Log: no pop-up recorded; participant statement | A risk of cancelling the wrong booking, raised by P1; **no error was observed**. |
| F5 | Minor: the form defaults to today 16:00 → tomorrow 16:00; Fleet page actions are unexplained; no visible sign of notification (notifications are a logging stub). | Participant statements | Usability remarks; not tested further. |

Not exercised: approval path (Superb), role separation (Approve open to everyone), the logo 404, rules at the 2 h / 14 day limits.

### Decision

- **Keep** the draft → Complete Booking workflow and the cancel flow: both tasks were achieved and correctly understood (F1).
- **Change: fix DEF-C12-01** (recorded in [`intent-and-change.md`](intent-and-change.md#def-c12-01--draft-warning-is-never-shown-after-create-draft)): make the HTMX response for create draft include the alert, so that the user sees that the car is not held yet. This is the smallest change and directly addresses the risk the study was designed around.
- **Consider** (not decided, depends on further evidence): a User column in the drafts table (F3) and a confirmation before Cancel (F4). Both were raised by one AI proxy without an actual error, which is not enough to justify a change on its own.
- **Investigate next:** repeat method A with a **human** participant from another team (as planned in C11), ideally before and after the DEF-C12-01 fix, and run method D or C2 to cover the approval path that this study did not exercise.
- **Status of the tested version:** no product code was changed after the study. All results apply to `fe8800a` only; if DEF-C12-01 is fixed later, the fix is verified by its own test, and the user-facing effect remains unverified until a new session.

### Limitations

- **P1 is an AI, not a person.** The results show that the UI can be operated and understood by a capable reader of all on-screen text; they do not show that office assistants (or any humans) succeed. AI behaviour does not reflect human attention, reading habits, time pressure or habits from other tools, and the model may carry general knowledge of booking systems.
- The instrument shows the full visible text after every action, including messages that a human might miss before they fade after 3 s, so it is biased in favour of the product. Times (44 s, 8 s) are not comparable with human times and are not interpreted.
- One participant, one session, one method. No rate, frequency or cause can be derived. The facilitator wrote the instrument and knows the expected results; P1's think-aloud was written, not spoken.
- Only standard cars and two short tasks. Approval, expiry, the 2 h cut-off, concurrent users and real notifications were not exercised.
