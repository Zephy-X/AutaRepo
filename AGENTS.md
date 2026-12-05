# AutoRepo — Agent Instructions & Workflow Routing

You are an expert full-stack engineer working on the AutoRepo project. Before generating or modifying any code, consult the project documentation in `docs/` according to the task type.

---

## 1. Documentation Index

- **`docs/architecture-and-decisions.md`**: Core engineering baseline. Stack, Package-by-Feature backend rules, boundary constraints, detailed design (C05) and ADRs.
- **`docs/ui-specifications.md`**: Presentation design system. DaisyUI `dim` theme, layout inheritance (`base.html`), reusable components and form/table structures.
- **`docs/business-rules.md`**: Detailed domain rules BR-01 to BR-07 (interval semantics, blocking states, cancellation, approval, expiry).
- **`docs/intent-and-change.md`**: Project frame, domain rule for lead time and duration (BR-Domain), change cards (CR-xx) and defect records (DEF-xx).
- **`docs/specification/`**: Operation specs and flow diagrams (`operations/OP-01` to `OP-07`) and overview Mermaid diagrams (`diagrams/`). `C03/` and `C04/` are records of earlier milestones.
- **`docs/evidence-and-evolution.md`** and **`docs/evidence/`**: Verification history, spike results and execution logs.
- **`README.md`**: Overview, clean-checkout build, test and run procedure, configuration. The C09 release record is in `docs/evidence-and-evolution.md`; the submission index is `SUBMISSION.md`.

Documentation is maintained in English only.

---

## 2. Stack

Java 21, Spring Boot 4 (version in `pom.xml`), Spring MVC, Thymeleaf, Spring Data JPA, Jakarta Bean Validation, PostgreSQL 16 (Docker Compose), Maven wrapper, JUnit 5 with H2 or PostgreSQL for tests.

There are no versioned schema migrations: Hibernate creates the schema from the entities.

---

## 3. Package Layout

Base package: `cz.vsb.autarepo.autorepo`

| Package | Content |
| :--- | :--- |
| `config` | Technical configuration (`TimeConfig`: UTC `Clock` bean) |
| `common.domain` | Shared domain logic (`ReservationRules`, `Interval`) |
| `common.exception` | Domain exceptions, `DomainErrorMessages`, `GlobalExceptionHandler` |
| `common.time` | `UserTime`: conversion between the viewer's time zone and UTC |
| `feature.reservation` | Reservation lifecycle, `dto`, `scheduler` (expiry sweep), notification stub |
| `feature.vehicle` | Vehicle management, `dto` |
| `feature.user` | Users (no UI of its own) |
| `feature.data` | `DataInitializer`: seed data for the `local` and `dev` profiles |

---

## 4. Operating Rules & Constraints

1. **Architecture Enforcement:**
    - Place domain code inside `cz.vsb.autarepo.autorepo.feature.<feature_name>`.
    - Enforce strict downward dependency flow: `ViewController` → `Service` → `Repository`. Controllers must never inject repositories.
    - Cross-feature access must occur through the other feature's `Service`, never its repository. The only exception is the seeding in `feature.data`.

2. **Form & Data Binding:**
    - Never bind HTTP form requests directly to JPA entities. Use Java 21 `record` DTOs with Jakarta Bean Validation (`@Valid`, `@NotNull`, etc.).

3. **Presentation Standards:**
    - Render views via Thymeleaf with CDN-based Tailwind CSS and DaisyUI (`data-theme="dim"`). Do not introduce Node.js or build-time asset pipelines.
    - Return template paths matching the feature directory: `return "feature/<feature_name>/<view_name>";`.
    - Inherit from `templates/layout/base.html` and reuse partials from `templates/components/`.
    - Keep external scripts and stylesheets in `base.html`.

4. **Domain Integrity:**
    - Enforce business constraints in the feature `Service`, using `ReservationRules` for reservation invariants, never only in controllers or templates. UI flags (for example which reservations can be cancelled) are computed by the service.
    - Load a reservation with `findByIdForUpdate` before changing its state; lock the reservation before the vehicle.
    - Approver roles are intentionally not implemented. Do not add role checks unless asked.
    - Add a user-facing message to `DomainErrorMessages` for every new error code. The code and the message key must match exactly.

5. **Time Handling:**
    - Store and compare all timestamps in UTC. Services take "now" from the injected `Clock`; do not call `LocalDateTime.now()` without it.
    - Convert at the web boundary with `UserTime`: form input to UTC, stored values to the viewer's zone (`tz` cookie, fallback `Europe/Prague`).
    - In templates, show timestamps with `userTime.format(...)`, not `#temporals`.
    - Never take the current time from the client.

6. **Logging (C10):**
    - Log technical failures with operation, failure type and outcome; `GlobalExceptionHandler` does this for unhandled exceptions.
    - Do not add log lines for successful operations or ordinary business rejections; the response and the stored state show those.
    - Never log passwords, tokens or personal data (names, e-mails, license numbers). Use IDs.

---

## 5. Key Business Rules (summary)

The documents in section 1 are authoritative; update them together with any rule change.

- Intervals are half-open `[start, end)`.
- A new reservation must start at least 2 hours ahead and last at most 14 days.
- `CONFIRMED` and `PENDING_APPROVAL` block the vehicle; `DRAFT` does not.
- States: `DRAFT` → `CONFIRMED`, or `PENDING_APPROVAL` (vehicle requires approval) → `CONFIRMED` / `REJECTED` / `EXPIRED`. `DRAFT`, `PENDING_APPROVAL` and `CONFIRMED` can become `CANCELLED`.
- Cancellation is allowed before the start; for `CONFIRMED` only until 2 hours before the start.
- A pending request expires at its review deadline (at most 24 hours, never after the start).

---

## 6. Build, Test & Change Workflow

- Build and test: `./mvnw clean verify`
- Full check against PostgreSQL plus smoke test (also run by CI): `bash scripts/ci.sh`
- Run locally: `docker compose up -d postgres`, then `./mvnw spring-boot:run`
- When behaviour changes, update the affected rules, operation specs and Mermaid diagrams in the same change.
