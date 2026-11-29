# AutoRepo — System Architecture & Engineering Baseline

## 1. Technical Stack

- **Runtime:** Java 21 (LTS)
- **Framework:** Spring Boot 4.x
    - `spring-boot-starter-web` (Spring MVC controllers & view resolution)
    - `spring-boot-starter-thymeleaf` (Server-side rendered HTML UI)
    - `spring-boot-starter-data-jpa` (Hibernate ORM & repositories)
    - `spring-boot-starter-validation` (Jakarta Bean Validation)
    - `postgresql` runtime driver
- **Frontend UI & Styling:**
    - **Template Engine:** Thymeleaf (Standard fragments via `th:replace`)
    - **Styling Delivery:** Tailwind Play CDN + DaisyUI CSS CDN (loaded in `base.html`)
    - **Partial updates:** HTMX (CDN) for the availability check and draft creation
    - **Theme Preset:** DaisyUI built-in theme (`data-theme="dim"`)
- **Database:** PostgreSQL 16 (via Docker Compose)
- **Database Management:** pgAdmin 4 (via Docker Compose)
- **Testing:** JUnit 5 + Spring Boot Starter Test (`@SpringBootTest`, AssertJ), H2 or PostgreSQL
- **Build Tool:** Maven

## 2. Architectural Style & Principles

- **Architectural Style:** Monolithic Server-Side Rendered (SSR) Web Application. No detached REST APIs, SPAs, or client-side hydration frameworks unless explicitly requested.
- **Organization Pattern:** Strict **Package-by-Feature**. Business verticals are modularized independently rather than split across horizontal layer folders.
- **Layered Discipline:** Within each feature, dependencies flow strictly downward: `Controller` → `Service` → `Repository` → `Database`.
- **Base Package:** `cz.vsb.autarepo.autorepo`

## 3. Backend Package Hierarchy & Blueprint

The application root contains technical infrastructure, cross-cutting concerns, and feature modules:

```text
cz.vsb.autarepo.autorepo/
├── AutoRepoApplication.java            # Spring Boot entry point & component scan root
├── config/                             # Technical configuration (TimeConfig: UTC Clock)
├── common/                             # Cross-cutting concerns
│   ├── domain/                         # ReservationRules, Interval
│   ├── exception/                      # Domain exceptions, messages, global handler
│   └── time/                           # UserTime: viewer time zone <-> UTC
└── feature/                            # Domain modules
    └── <feature_name>/                 # Isolated feature package
        ├── <FeatureName>.java          # JPA Entity (mapped to primary table)
        ├── <FeatureName>Repository.java# Spring Data JPA Repository
        ├── <FeatureName>Service.java   # Domain logic & @Transactional boundary
        ├── <FeatureName>ViewController.java # Spring MVC @Controller
        ├── <FeatureName>State.java     # (Optional) Lifecycle enum
        └── dto/
            ├── <FeatureName>Form.java  # Java 21 record for validated form binding
            └── <FeatureName>Response.java # (Optional) Read-only projection record
```

## 4. Architectural Boundaries & Communication Rules

1. **Layer Access Direction:**
    - Strict downward flow: `ViewController` → `Service` → `Repository` → Database.
    - Controllers must never inject or call Repositories directly.
2. **Cross-Feature Isolation:**
    - Inter-feature communication must occur exclusively via public **Service** interfaces.
    - A service in `feature.A` must never directly query or inject a repository belonging to `feature.B`.
    - The only exception is the seed data in `feature.data` (`local` and `dev` profiles).
3. **Data Transfer & Form Binding:**
    - HTTP form submissions must bind to Java 21 `record` DTOs validated via Jakarta Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`, etc.).
    - JPA entities must never serve as direct form-backing objects in controllers.

## 5. Presentation Architecture (Thymeleaf, Tailwind CSS, DaisyUI)

The UI layer is server-side rendered using Thymeleaf and styled via Tailwind CSS and DaisyUI component classes without a Node.js build step.

### View Hierarchy & Layout Pattern

```text
src/main/resources/
└── templates/          # No static/ directory yet; the few scripts live in layout/base.html
    ├── layout/                         # Shared skeleton layouts
    │   └── base.html                   # Master HTML shell (head, CDN links, body slots)
    ├── components/                     # Atomic, reusable UI fragments (alerts, navbars, form inputs)
    ├── error/                          # HTTP status views (404.html, 500.html)
    └── feature/                        # Feature-specific view directories
        └── <feature_name>/             # Screens belonging to domain (list.html, form.html)
```

### UI Integration Standards

- **Controller View Resolution:** MVC controllers must return paths prefixed with the feature folder:
  `return "feature/<feature_name>/<view_name>";`
- **Layout Skeletons:** Standard views must inject their content into `templates/layout/base.html` using standard Thymeleaf layout replacement (`th:replace="~{layout/base :: ...}"`).
- **CDN Loading Order:** All external frontend scripts and stylesheets reside solely in `templates/layout/base.html`. Load Tailwind's CDN script before DaisyUI's CDN link.
- **Component Reuse:** Common UI structures (alert boxes, navbar, form input wrappers with error spans) must be implemented as parameterized Thymeleaf fragments inside `templates/components/`.

## 6. Build, Test and Deployment

| View | Diagram | Shows |
| :--- | :--- | :--- |
| CI pipeline | [`ci-pipeline.mmd`](specification/diagrams/ci-pipeline.mmd) | GitHub Actions job and the steps of `scripts/ci.sh`: PostgreSQL, disposable `autorepo_ci`, `./mvnw clean verify`, jar identity, HTTP smoke test, logs and artifacts |
| Test layers | [`test-layers.mmd`](specification/diagrams/test-layers.mmd) | Which test classes are unit tests and which database each integration test uses (H2, `autorepo_ci` or `autorepodb`) |
| Deployment | [`deployment.mmd`](specification/diagrams/deployment.mmd) | Local development vs. full Docker, the compose services and ports, the multi-stage Dockerfile |

### CI pipeline, step by step

1. **Trigger.** A push to `main` or a `feat/**` branch, or any pull request, starts the GitHub Actions job `verify` (`ubuntu-latest`, 20-minute limit). A developer can run the same steps locally with `bash scripts/ci.sh`.
2. **Prepare (GitHub only).** Check out the commit and install Temurin Java 21 with a Maven cache.
3. **Record identity.** The script writes the commit, whether the working tree is clean, and the OS, Java and Docker versions to `ci-logs/summary.txt`.
4. **Start the database.** `docker compose up -d postgres`, then wait up to 60 s for `pg_isready`.
5. **Recreate the test database.** Drop and create `autorepo_ci`, then set the `C08_DB_*` variables so the PostgreSQL-capable integration tests use it. The password is read from the container and never logged.
6. **Build and test.** `./mvnw -B clean verify` compiles the code, runs every test class and packages the jar. Any failure ends the run with `RESULT: FAIL`.
7. **Identify the artifact.** Record the jar's size and SHA-256.
8. **Smoke test.** Start the built jar on port 18080 against `autorepo_ci` with profile `local`, then require HTTP 200 from `/vehicles` and `/reservations`. The app is stopped afterwards.
9. **Result.** `RESULT: PASS` (exit code 0) or `RESULT: FAIL` (non-zero), with `verify.log` and `smoke.log` next to the summary.
10. **Publish results (GitHub only, always).** The summary is added to the job page; logs, Surefire reports and the jar are uploaded as the artifact `autorepo-ci-<sha>`.

### Test layers, step by step

1. `./mvnw clean verify` runs every test class through Surefire; which database a class uses depends on its configuration.
2. **Unit tests** (`ReservationRulesTest`, `UserTimeTest`, `ReservationServiceTest` with Mockito, `GlobalExceptionHandlerTest`) start no Spring context and touch no database.
3. **H2-only integration tests** (`ReservationLifecycleIntegrationTest`, `ReservationUserTimeZoneIntegrationTest`) start Spring with profile `test` on an in-memory H2 database.
4. **Switchable integration tests** (`ReservationC08BaselineIntegrationTest`, `ReservationCr08CancellationCutoffIntegrationTest`, `ReservationC09DefectIntegrationTest`) use H2 by default and the real PostgreSQL `autorepo_ci` when `scripts/ci.sh` sets `C08_DB_*`. They read committed state, so the PostgreSQL run is the one that proves database behaviour such as row locks.
5. **Persistence spike** (`ReservationPersistenceSpikeTest`) runs against the development database `autorepodb` and rolls its changes back.

### Deployment, step by step

1. **Database first.** `docker compose up -d postgres` starts `local_postgres` (PostgreSQL 16, port 5432, data in the `pgdata` volume). Hibernate creates or updates the schema on application start; there are no migrations.
2. **Option 1, local development.** `./mvnw spring-boot:run` runs the app on the host (port 8080, profile `local`) and connects to `localhost:5432/autorepodb`.
3. **Option 2, full Docker.** `docker compose up -d --build` builds the image with the multi-stage `Dockerfile` and runs it as `autorepo_app` (port 8080). It connects to `postgres:5432` over the compose network.
4. **Image build.** Stage 1 (`maven:3.9.6` with Temurin 21) downloads dependencies and runs `mvn clean package -DskipTests`. Stage 2 (`eclipse-temurin:21-jre`) copies only the jar and starts it with `java -jar`.
5. **Seed data.** With profile `local`, `DataInitializer` inserts sample users, vehicles and reservations into an empty database and skips seeding otherwise.
6. **Use.** The browser opens `http://localhost:8080`, sends its time zone in the `tz` cookie and loads Tailwind, DaisyUI and HTMX from CDNs. pgAdmin on `http://localhost:5050` gives direct database access.
7. **Limits.** Only one of the two options can use port 8080 at a time. No server or cloud deployment exists.

There is continuous integration but no continuous delivery: no step publishes an image or deploys the jar.
`ReservationPersistenceSpikeTest` needs the compose PostgreSQL running, so a plain `./mvnw clean verify` without Docker fails.

## C05 Detailed Design

### Selected architecture unit

**Reservation lifecycle responsibility**, implemented primarily by
`cz.vsb.autarepo.autorepo.feature.reservation.ReservationService`.

Related requirements and scenarios:

- OP-01 Create Reservation
- OP-02 Check Availability
- OP-03 Confirm Reservation
- OP-04 Cancel Reservation
- OP-05 Approve Reservation
- OP-06 Reject Reservation
- OP-07 Expire Pending Reservation
- BR-01/BR-02 half-open interval exclusivity
- BR-03 cancellation cutoff
- BR-04 draft non-allocation
- BR-05 approval routing
- BR-06 pending approval expiration
- BR-Domain minimum lead time (2 hours) and maximum duration

### Detailed responsibilities

| Responsibility | Owner | Why it is needed |
|---|---|---|
| Validate reservation windows | `ReservationService` + `ReservationRules` | Prevent null, zero-length, inverted, less-than-2-hours-ahead, and over-14-day intervals before persistence or availability checks. |
| Resolve vehicle and user references | `VehicleService` / `UserService` | Keep cross-feature access behind `VehicleService` and `UserService`, not foreign repositories. |
| Check exclusive availability | `ReservationRepository` + `ReservationService` | Apply half-open overlap semantics to blocking reservation states and exclude the current reservation during promotion. |
| Route confirmation requests | `ReservationService` | Confirm standard vehicles directly and route approval-required vehicles to `PENDING_APPROVAL`. |
| Execute lifecycle transitions | `ReservationService` + `Reservation` | Approve, reject, cancel, or expire reservations only from permitted states and temporal windows. |
| Persist and notify | `ReservationRepository` + `NotificationServiceStub` | Save state changes, flush transactionally, and invoke the notification boundary for externally visible transitions. |

### Design elements and ownership

| Responsibility | Owner | State/data | Why here? |
|---|---|---|---|
| Lifecycle orchestration and business policy | `ReservationService` | `Clock`, reservation state, start/end, vehicle policy | Centralizes decisions and makes time deterministic in tests. |
| Persistent reservation access | `ReservationRepository` | `Reservation` rows and JPQL overlap query | Encapsulates persistence and blocking-state selection. |
| Vehicle/user lookup and locking | `VehicleService`, `UserService` | `Vehicle.requiresApproval`, `Vehicle.isActive`, user identity | Enforces cross-feature service boundaries. |
| Lifecycle state | `Reservation` and `ReservationState` | `DRAFT`, `PENDING_APPROVAL`, `CONFIRMED`, `REJECTED`, `CANCELLED`, `EXPIRED` | Entity stores the aggregate state and lifecycle timestamps. |
| External notification boundary | `NotificationServiceStub` | Transition event and reservation | Keeps messaging out of persistence and controller code. |
| Time source | `config.TimeConfig` | UTC `Clock` bean | Prevents direct system-time calls in service orchestration. |
| Time zone boundary | `common.time.UserTime` | Converts between the viewer's zone (`tz` cookie) and stored UTC | Rules and storage stay zone-independent (DEF-C09-01). |

### Key interface / contract

The significant persistence contract is `ReservationRepository`:

```text
hasStateConflict(vehicleId, startTime, endTime, ignoreReservationId) : boolean
```

Contract:

- Preconditions: vehicle and interval identify a reservation query; interval has `startTime < endTime`.
- Behavior: return `true` only when another reservation for the vehicle has a blocking state and satisfies
  `existing.startTime < requested.endTime` and `existing.endTime > requested.startTime`.
- Blocking states: `CONFIRMED` and `PENDING_APPROVAL`.
- Postcondition: adjacent intervals return `false`; the ignored reservation ID is not considered a conflict.
- Failure behavior: invalid lifecycle requests are rejected by `ReservationService` with explicit error codes.

State-changing operations and the expiry sweep load reservations with a row lock (`findByIdForUpdate`,
`findByStateForUpdate`), then lock the vehicle row where a conflict check follows.

The public `ReservationService` operations form the application-facing lifecycle contract:
`createReservation`, `isAvailable`, `confirmReservation`, `approveReservation`,
`rejectReservation`, `cancelReservation`, and `expireStaleReservations`.

### Focused structural view

```mermaid
classDiagram
    class ReservationService {
        +createReservation(form, zone) Reservation
        +isAvailable(vehicleId, start, end) boolean
        +confirmReservation(id) Reservation
        +approveReservation(id) Reservation
        +rejectReservation(id) Reservation
        +cancelReservation(id) Reservation
        +expireStaleReservations() List~Reservation~
    }
    class ReservationRepository {
        <<interface>>
        +hasStateConflict(vehicleId, start, end, ignoreId) boolean
        +save(reservation) Reservation
    }
    class VehicleService
    class UserService
    class NotificationServiceStub
    class Reservation
    class Clock
    class UserTime

    ReservationService --> ReservationRepository
    ReservationService --> VehicleService
    ReservationService --> UserService
    ReservationService --> NotificationServiceStub
    ReservationService --> Reservation
    ReservationService --> Clock
    ReservationService --> UserTime
```

### Important methods / operations

| Operation | Preconditions | Postconditions / side effects | Failure behavior |
|---|---|---|---|
| `createReservation(form, zone)` | Valid vehicle/user; `start < end`; `start >= now + 2h`; duration `<= 14 days`. | Converts the times to UTC and persists a `DRAFT` reservation. | `INVALID_INTERVAL`, `INSUFFICIENT_LEAD_TIME`, `MAXIMUM_DURATION_EXCEEDED`, or inactive-resource error. |
| `isAvailable(vehicleId, start, end)` | `start < end`; `start >= now + 2h`; duration `<= 14 days`; vehicle is active. | Returns availability based on blocking overlap query; drafts do not block. | Same interval validation failures. |
| `confirmReservation(id)` | Reservation is `DRAFT`; vehicle is active. | Standard vehicle becomes `CONFIRMED`; approval-required vehicle becomes `PENDING_APPROVAL` with review deadline. Sends the corresponding notification. | `INVALID_STATE_TRANSITION`, `RESOURCE_INACTIVE`, `START_MUST_BE_FUTURE` or `CONFLICT_OVERLAP`. |
| `approveReservation(id)` | Reservation is `PENDING_APPROVAL`; `now < startTime` and review deadline. | Becomes `CONFIRMED`; sends confirmation notification. | At or after expiry boundary, becomes `EXPIRED` (committed: `noRollbackFor`, DEF-C08-01), notifies after commit, and throws `APPROVAL_WINDOW_EXPIRED`. Otherwise `CONFLICT_OVERLAP`, `RESOURCE_INACTIVE` or `INVALID_STATE_TRANSITION`. |
| `rejectReservation(id)` | Reservation is `PENDING_APPROVAL`. | Becomes `REJECTED`; sends rejection notification. | `INVALID_STATE_TRANSITION`, or `REJECTION_WINDOW_CLOSED` at or after the start. |
| `cancelReservation(id)` | Reservation is cancellable and `now < startTime`; for `CONFIRMED` `now < startTime − 2h` (BR-03 v0.4). | Becomes `CANCELLED`; sends cancellation notification and releases its lock. | `CANCELLATION_WINDOW_CLOSED`, `CANCELLATION_CUTOFF_REACHED` (confirmed, inside the cut-off), `ALREADY_CANCELLED` or `INVALID_STATE_TRANSITION`. |

### Algorithm / decision logic

```text
create(form, zone):
    start, end = UserTime(zone).toUtc(form.start, form.end)
    validateWindow(start, end, now)
    persist DRAFT

validateWindow(start, end, now):
    if start or end is null, or start >= end:
        fail INVALID_INTERVAL
    if start < now + 2 hours:
        fail INSUFFICIENT_LEAD_TIME
    if duration(start, end) > 14 days:
        fail MAXIMUM_DURATION_EXCEEDED

confirm(draft):
    if draft.state != DRAFT:
        fail INVALID_STATE_TRANSITION
    lock vehicle row
    if not vehicle.active:
        fail RESOURCE_INACTIVE
    if now >= draft.start:
        fail START_MUST_BE_FUTURE
    if repository.hasStateConflict(vehicle, interval, draft.id):
        fail CONFLICT_OVERLAP
    if vehicle.requiresApproval:
        draft.state = PENDING_APPROVAL
        draft.reviewDeadline = min(now + review SLA, draft.start)
        notify pending approval
    else:
        draft.state = CONFIRMED
        notify confirmed

approve(pending):
    if pending.state != PENDING_APPROVAL:
        fail INVALID_STATE_TRANSITION
    if now >= pending.start or now >= pending.reviewDeadline:
        pending.state = EXPIRED
        notify expired
        fail APPROVAL_WINDOW_EXPIRED
    lock vehicle row
    re-check blocking overlap, else fail CONFLICT_OVERLAP
    if not vehicle.active: fail RESOURCE_INACTIVE
    pending.state = CONFIRMED
    notify confirmed
```

### Detailed sequence: luxury confirmation

```text
ViewController
  -> ReservationService.confirmReservation(id)
  -> ReservationRepository.findByIdForUpdate(id)
  -> VehicleService.findByIdForUpdate(vehicleId)
  -> ReservationRepository.hasStateConflict(vehicleId, start, end, id)
  -> Reservation.requestApproval(now)
  -> ReservationRepository.save + flush
  -> NotificationServiceStub.notifyReservationPendingApproval(reservation)
  <- PENDING_APPROVAL reservation
```

### DD decisions intentionally left to code/frameworks

- JPA entity mapping, generated IDs, fetch strategy, and transaction implementation details.
- Thymeleaf rendering and HTTP redirect mechanics.
- Notification transport beyond the current stub adapter.
- Database-specific DDL generation and connection pooling.
- Scheduler cadence; the service remains the owner of expiration eligibility.

### Design ↔ implementation assessment

The main lifecycle, overlap, approval, cancellation, expiration, UTC clock, and notification decisions are implemented in
`ReservationService`, `ReservationRepository`, `ReservationRules`, `TimeConfig`, and the reservation tests.

Current implementation status:

- `ReservationService` owns the orchestration boundary and delegates rule evaluation to `ReservationRules`.
- `ReservationRules` contains the reusable invariants (`validateReservationWindow`, `shouldExpire`, `canCancel`, overlap helpers), which is consistent with the accepted design rather than a drift.
- `TimeConfig` injects a UTC `Clock` bean, which is used by `ReservationService` for deterministic time handling.
- The repository-level and lifecycle-level tests validate these decisions and are aligned with the architecture as implemented.

In other words, the design and implementation are currently aligned in the repository state that is being assessed, and the remaining risk is not architectural drift but the execution proof of concurrency and scheduler behavior before CP2 sign-off.

---

## ADR-01 — Monolithic SSR architecture with package-by-feature ownership

### Status
Accepted.

### Context
The project must deliver a vehicle reservation system with strong business invariants, including:

- exclusive vehicle allocation for overlapping intervals
- approval-required vehicle routing for luxury or restricted inventory
- cancellation windows and scheduler-based expiry paths
- a simple but evidence-based deployment model for a small team
- a UI that can be verified with server-side rendering and minimal infrastructure setup

The system also needs to remain understandable to a small development group while satisfying strict project constraints around validation, business rules, and testability.

### Decision
We will build the application as a single Spring Boot monolith, using:

- Java 21 + Spring Boot 4
- PostgreSQL as the only persistent data store
- package-by-feature organization (`cz.vsb.autarepo.autorepo.feature.*`)
- strict downward layer flow: `Controller -> Service -> Repository -> Database`
- Thymeleaf + Tailwind CSS + DaisyUI for the UI layer
- service-owned domain logic, with repository access isolated behind feature services

### Alternatives considered

#### Alternative A — Microservice architecture
- Pros: scale, independent deployment, separate ownership boundaries
- Cons: unnecessary complexity for a single-domain booking system; higher operational overhead; more difficult to keep transactional consistency simple for reservation overlaps and approval flows

#### Alternative B — SPA / REST-first frontend with separate API layer
- Pros: modern UI architecture and frontend separation
- Cons: additional complexity and more moving parts for a project with a small team and strong need for direct business-rule verification; not required by the project baseline

#### Alternative C — Monolithic architecture without strict package ownership
- Pros: simpler initial implementation
- Cons: higher risk of coupling, difficult rule enforcement, and architecture drift between business logic and persistence layers

### Consequences

Positive:
- simpler deployment and debugging
- easier alignment between requirement documentation and implementation
- stronger transactional consistency for reservation state transitions
- quicker validation via integration tests and repository evidence

Negative:
- the monolith will need discipline to avoid feature coupling and service sprawl
- concurrency and expiry behavior must still be proven with tests before release sign-off
- the architecture is intentionally simple, so it is not the best choice for large multi-team scale-out scenarios

### Rationale
This project is a bounded business domain with one main transactional workflow and strong business invariants. The monolithic package-by-feature structure is the best fit because it keeps the decision logic easy to test, avoids unnecessary distributed complexity, and directly supports the required evidence model for the C06/C08 project status.

---

