# Final project submission / Závěrečné odevzdání

<!-- Fill in CZ or EN. Use paths relative to this project, with sections, pages, IDs or methods as needed. Refer to actual artifacts. Replace ...; mark missing or unverified items honestly. Do not copy entire documents into this file. -->

## 1. Identification / Identifikace

- Project / reservation domain:
- Team / exercise group:
- Members (name, student ID):
- Repository URL:
- Final submitted commit/tag (note any differences from ZIP):
- Build, run, test instructions (path and section):
- Test data/configuration instructions:

## 2. Product status / Stav produktu

<!-- YES / PARTLY / NO; justified N/A only where genuinely applicable. Add Approve if separate; include other agreed functions. The four core operations are not optional. -->

| Function / rule | Specified | Designed | Implemented | Verified | Evidence or known gap |
|---|---|---|---|---|---|
| Create Reservation | ... | ... | ... | ... | ... |
| Check Availability | ... | ... | ... | ... | ... |
| Confirm Reservation | ... | ... | ... | ... | ... |
| Cancel Reservation | ... | ... | ... | ... | ... |
| Approval workflow (C02 v0.2) | ... | ... | ... | ... | ... |
| Relevant business rules / invariant | ... | ... | ... | ... | ... |

## 3. Declared completed functionality / Deklarovaná dokončená funkcionalita

- Selected functionality (at least one; ideally the C03/C05/C07 thread):
- User goal, scope and success outcome (1–3 sentences):
- Relevant main and alternative/failure scenario IDs:

| Existing artifact / claim | Exact path + locator (section, ID, diagram, class, method, test) |
|---|---|
| Requirements, scenarios and acceptance conditions | ... |
| Use case, activity and state views; business rules/invariants | ... |
| Architecture (ownership, interfaces, static/runtime view), relevant ADR | ... |
| Design sequence and class diagram | ... |
| Detailed design (unit, contract, significant logic and branches) | ... |
| Actual implementation and persistent state handling | ... |
| Verification cases (positive + relevant negative/boundary) | ... |
| Executed test results / oracle / tested version | ... |
| Related findings, changes and relevant operational/validation evidence (if applicable) | ... |

- Known limitations / unverified claims within this scope:

## 4. Index of existing deliverables / Index existujících výstupů

<!-- A file or section may cover multiple exercises. Preserve actual historical baselines; give a relevant included extract if an issue, PR or CI log is otherwise private/unavailable. No new standalone report is required. -->

| Assignment | Existing artifact locations, version / evidence / gap |
|---|---|
| C01 — Project Frame, review, engineering spike, walking skeleton | ... |
| C02 — Specification v0.1/v0.2, approval change, behavior verification | ... |
| C03–C04 — AS-IS, architecture, decisions, design, implementation/conformance | ... |
| C05 — Detailed design, derived tests, execution and DD/code consistency | ... |
| C06 — Assessment of another team, received findings and owner disposition | ... |
| C07/C08 (CP1) — A Technical Review, B Risks, C Six-slide Status Report | ... |
| C08 — Controlled Change, baseline tests, impact/options and decision | ... |
| C09 — Change outcome, review, integration/regression, build/CI, clean checkout, release | ... |
| C10 — Four operational situations, observed outcomes and logs | ... |
| C11 — All four validation plans A–D | `docs/evidence-and-evolution.md` → *C11 — Validation plan A-D* (shared context, methods A–D, predeclared interpretation); participant cards `docs/evidence/c11/participant-cards.md`; study stack `docs/evidence/c11/study-env.sh`; setup check `docs/evidence/c11/setup-check-4b5ddca.txt`. Plan commit `37479f6` (feature branch, squash-merged into `fe8800a`). B, C, D prepared, not run |
| C12 — Executed validation, findings and conclusion | `docs/evidence-and-evolution.md` → *C12 — Validation executed (method A, AI proxy participant)*; evidence `docs/evidence/c12/` (amendments recorded before execution, verbatim transcript, browser action log, DB readbacks, defect reproduction). Tested version `fe8800a`, jar SHA-256 `f978d86f…fa303b6`, 2026-12-04. Result: A1 and A2 achieved at L0, belief = stored state; new defect DEF-C12-01 (draft warning never shown) in `docs/intent-and-change.md`, OPEN. Gap: participant was an AI proxy, not a human; approval path not exercised |

## 5. Final engineering conclusion / Závěrečné technické zhodnocení

<!-- Keep concise. Refer to existing decisions/evidence instead of repeating them. This replaces the oral defence for this submission. -->

- What can actually be delivered and demonstrated? Which evidence supports that claim?
- Most important engineering decision and its trade-off (link to existing ADR/decision):
- What is still incomplete, failed, blocked or not verified? What risk or practical limitation follows?
- Release decision (READY / CONDITIONAL / HOLD) for the stated scope, with reasons and evidence references:
