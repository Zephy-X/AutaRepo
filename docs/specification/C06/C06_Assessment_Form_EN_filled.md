# C06 — Assessment Form (EN) — filled

## Project

```text
Reviewing team: AutoRepo
Assessed team: ParkAndGo
Project: Campus Parking Reservation System
Assessed commit/tag: main working tree (no commit/tag supplied; worktree not clean)
Date: 2026-10-25
```

## Status

`YES / PARTLY / NO / N/A`

## Baseline

| ID | Answer | Evidence / comment |
|---|---|---|
| B1 Same identified baseline for docs/code/tests | PARTLY | The repository contains the documentation, `src/` and `tests/` together, and Git reports branch `main`. However, no assessed commit/tag is named and the worktree is not clean (`parking.db` modified and `ParkAndGo.iml` untracked). Therefore the exact assessment baseline is not reproducible from the submission alone. |
| B2 Relevant product or tests can be executed | YES | `.venv\Scripts\python.exe -m pytest -q` completed successfully: **23 passed**. `README.md` documents the API command `uvicorn src.main:app --reload`; the test suite imports the application/service modules successfully. |

## C02 — Engineering Specification

Selected operation: **OP-03 Confirm Reservation**  
Selected business rule / invariant: **BR-02 — two CONFIRMED reservations for the same resource must not overlap.**

| ID | Answer | Evidence / comment |
|---|---|---|
| R1 Operation: input + precondition + postcondition/state | PARTLY | `docs/parking_reservation_specification.md` defines `POST /reservations/{reservation_id}/confirm`, the DRAFT precondition and the CONFIRMED postcondition. The current implementation adds the documented approval branch: an approval-required resource becomes `PENDING_APPROVAL`, not immediately CONFIRMED. The specification's OP-03 section is not fully updated for that branch. |
| R2 Business rule/invariant is unambiguous | YES | BR-02 is explicitly stated in `docs/parking_reservation_specification.md`; `src/availability.py:46-63` implements overlap against CONFIRMED rows only. |
| R3 Operation/rule is consistent with state model | YES | `src/models.py:21-27` defines the extended states; `docs/evidence-and-evolution.md` and `docs/architecture-and-decisions.md` document DRAFT/PENDING_APPROVAL/CONFIRMED/REJECTED/EXPIRED/CANCELLED ownership and transitions. |
| R4 Implementation matches specified semantics | YES | `src/services.py:151-183` validates DRAFT, checks overlap, then confirms or routes to PENDING_APPROVAL; `src/approval.py:59-92` re-checks the invariant before approval. |
| R5 Suitable verification evidence exists | YES | `tests/test_reservation_service.py` verifies overlapping confirmations are rejected and adjacent intervals are allowed; `tests/test_approval_workflow.py::test_concurrent_overlapping_approvals_second_is_rejected` verifies the delayed approval re-check. The full suite passed. |

## C03 — Architecture

Selected responsibility: **Approval outcome ownership**  
Selected interaction: **`approval.approve()` → `availability.has_overlap()` → database query**  
Selected ADR/decision: **ADR-01 — Approval Workflow ownership**

| ID | Answer | Evidence / comment |
|---|---|---|
| A1 Responsibility + owner are explicit | YES | `docs/architecture-and-decisions.md` ADR-01 and the `src/approval.py` module documentation explicitly assign all transitions out of PENDING_APPROVAL to Approval Workflow. |
| A2 Actual code ownership matches architecture | YES | `tests/test_architecture_rule.py` mechanically checks that `services.py` does not decide REJECTED/EXPIRED or PENDING_APPROVAL → CONFIRMED; the test passed. |
| A3 Dynamic interaction matches actual call path | YES | `src/approval.py:72-86` calls the shared `has_overlap()` contract before `:88-91` commits CONFIRMED and sends notification. This matches the C05 interaction/sequence description in `docs/architecture-and-decisions.md`. |
| A4 ADR/decision matches current implementation | YES | ADR-01, the C03 architecture evidence and current `services.py`/`approval.py` all preserve the same ownership split. |

## C04 — Quality & Measurement

Quality concern: **10× concurrent reservation requests / prevention of double booking**  
Criterion: **The system must preserve the no-overlapping-CONFIRMED-reservations invariant under the declared concurrent workload.**

| ID | Answer | Evidence / comment |
|---|---|---|
| Q1 Criterion is actually evaluable | PARTLY | `docs/intent-and-change.md` states the 10× concurrency pressure and identifies the race condition, but it does not define a measurable workload, duration, success threshold or p95 target. |
| Q2 Measurement evaluates the criterion in the declared context | NO | The repository contains unit/component tests and a sequential two-approval scenario, but no load/concurrency measurement exercising the declared 10× workload. |
| Q3 Decision follows from the measurement result | NO | No C04 measurement result or engineering decision based on such a result was found. The documentation only records the risk as future work. |

## C05 — Detailed Design & Unit Verification

Selected software unit: **Approval Workflow (`src/approval.py`) and its Availability Policy contract**

| ID | Answer | Evidence / comment |
|---|---|---|
| D1 Design intent is explicit and understandable | YES | `docs/architecture-and-decisions.md`, section “C05 Detailed Design”, specifies responsibilities, contracts, algorithm ordering, states and side effects. |
| D2 DD matches actual implementation | YES | `src/approval.py` checks state, deadline and overlap, then commits the outcome; `src/availability.py` provides the declared shared overlap contract. |
| D3 Unit/component tests are derivable from DD | YES | `tests/test_approval_workflow.py` maps tests to state transitions, deadline branch, failure behavior, collaboration and expiration batch behavior. |
| D4 Relevant branches/boundaries/states/failures are verified | PARTLY | Tests cover approval, rejection, expired approval, invalid state, overlapping delayed approval and expiration sweep. They do not prove safety under true simultaneous database transactions; the remaining concurrency limitation is explicitly recorded in `docs/evidence-and-evolution.md`. |
| D5 Selected test has a meaningful oracle/expected result | YES | `test_concurrent_overlapping_approvals_second_is_rejected` asserts the required BR-02 failure after the first approval, not merely an implementation detail. |

## Candidate findings

### F1

```text
Source: docs/intent-and-change.md; C04 quality evidence
Engineering claim: the design addresses a 10x concurrent reservation pressure
Expected: a declared measurable workload, criterion and result
Observed: the pressure and race risk are described, but no load/concurrency measurement, p95 threshold or decision based on measured data exists
Evidence: no C04 measurement artifact or load test; only sequential pytest coverage
Verification performed: searched all project Markdown documentation and ran the complete test suite (23 passed)
Result: VERIFIED FINDING
```

### F2

```text
Source: repository baseline metadata
Engineering claim: documentation, code and tests represent one assessable version
Expected: a supplied commit/tag or clean reproducible baseline
Observed: branch main has a modified parking.db and untracked ParkAndGo.iml; no assessed commit/tag is stated
Evidence: Git status at assessment time
Verification performed: inspected repository status and matched docs/src/tests
Result: VERIFIED FINDING
```

### F3

```text
Source: docs/ParkAndGo_consistency_checks.md
Engineering claim: the consistency table describes the current implementation
Expected: the table matches current code and C05 documentation
Observed: it refers to the old private overlap helper and says Prolong is missing from the use-case diagram, while current src/availability.py and the _ult document show the C05/shared-policy and updated-diagram state
Evidence: docs/ParkAndGo_consistency_checks.md:8-11 versus src/availability.py:13-17 and docs/ParkAndGo_consistency_checks_ult.md:11
Verification performed: compared the cited documentation with current source and ran tests
Result: VERIFIED FINDING
```

## Owner disposition

| Finding | ACCEPTED / REJECTED / DEFERRED | Reason/evidence | Action / no-change |
|---|---|---|---|
| F1 |  |  |  |
| F2 |  |  |  |
| F3 |  |  |  |
