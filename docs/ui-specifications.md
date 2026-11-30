# AutoRepo — UI Design System & Component Styleguide

## 1. Theme Configuration & Typography

- **Theme:** DaisyUI `dim` theme applied on the root: `<html lang="en" data-theme="dim">`.
- **Surface Layers:**
    - Background / Base Surface: `bg-base-100` (application background)
    - Container / Elevated Surface: `bg-base-200` (cards, sidebars, headers, table headers)
    - Elevated Interactive / Accent Surface: `bg-base-300` (active items, dropdown menus, table stripe)
    - Borders / Dividers: `border-base-300`
- **Brand Accents:**
    - Primary Action: `btn-primary`
    - Secondary / Neutral Action: `btn-secondary` or `btn-neutral`
    - Destructive Action: `btn-error` (or `text-error btn-ghost`)
- **Typography & Numbers:** Standard sans-serif stack. Monospace (`font-mono`) and tabular numbers (`tabular-nums`) are mandatory for technical identifiers (IDs, VINs, plates, currency, dates).

---

## 2. Global Layout Template (`templates/layout/base.html`)

Feature views inject into this layout with their `<title>` and one `<section>`:
`th:replace="~{layout/base :: layout(~{::title}, ~{::section})}"`.

The layout owns:

- **External assets:** Tailwind CDN script, DaisyUI CDN stylesheet and HTMX. Load them only here (the standalone `error/` pages are the exception).
- **Time zone script:** stores the browser's zone in the `tz` cookie and reloads once when it is new or changed.
- **Slots:** navbar, flash alerts (`components/alert :: alerts`), `<main th:insert="${content}">`, footer.
- **Alert dismissal:** `.alert` elements fade out after 3 seconds, also after HTMX swaps. Do not use `.alert` for content that must stay visible.

The file itself is the reference; it is not duplicated here.

---

## 3. Atomic Shared Partials (`templates/components/`)

### 3.1 Flash Alerts (`alert.html`)

- **`alerts`:** shows the `successMessage` (`alert-success`) and `errorMessage` (`alert-error`) model attributes.
- **`alert(message, type)`:** single alert; `error`, `warning`, otherwise success.
- **Wrapper:** `<div class="alert ... shadow-lg">`, text only (no icons).

### 3.2 Navigation Bar (`navbar.html`)

- **Container:** `<div class="navbar bg-base-200 border-b border-base-300 shadow-sm px-4">`
- **Brand:** `<a class="text-xl font-bold tracking-wide text-primary">AutoRepo</a>`
- **Navigation List:** `<ul class="menu menu-horizontal gap-2">`
- **Active State:** Controller sets attribute to conditionally apply `active bg-base-300` to the current item.

### 3.3 Form Control Wrappers (`forms.html`)

Fragments `input(label, field, placeholder, type)` and `select(label, field)`. The input pattern:

```html
<!-- Input Fragment Pattern -->
<div class="form-control w-full mb-4">
  <label class="label">
    <span class="label-text font-medium" th:text="${label}">Label Title</span>
  </label>
  <input
    class="input input-bordered w-full focus:input-primary"
    th:classappend="${#fields.hasErrors(field)} ? 'input-error' : ''"
  />
  <label class="label" th:if="${#fields.hasErrors(field)}">
    <span class="label-text-alt text-error text-xs" th:errors="*{__${field}__}"
      >Validation Error</span
    >
  </label>
</div>
```

---

### 3.4 Other Fragments

- `status.html` — `reservationState(state)`: compact badge used in the reservation list.
- `badge.html` — `reservationStateBadge(state)`: labelled badge used on the detail and approval pages.
- `vehicle-card.html` — `vehicleCard(vehicle)`: not used by any page yet.

---

## 4. UI Patterns for Feature Pages

### 4.1 Dashboard / List Screen Pattern (`list.html`)

Every feature collection overview must use this page structure:

- **Header Action Bar:**
    - Flex container: `<div class="flex justify-between items-center mb-6">`
    - Left: Feature Title (`<h1 class="text-2xl font-bold tracking-tight">`) + total counter badge.
    - Right: Filter group (`join`) and primary action CTA (`<a class="btn btn-primary btn-sm">+ Add Resource</a>`).
- **Data Table Container:**
    - Wrapped in `<div class="overflow-x-auto rounded-box border border-base-300 bg-base-200/50">`.
    - Table class: `<table class="table table-zebra w-full">`.
    - Thead: Upper-case muted labels (`<thead class="bg-base-200 text-xs text-base-content/70">`).
    - Row Actions: Clustered in `<div class="join">` using compact action buttons (`btn-xs btn-ghost join-item`).

### 4.2 Form Screen Pattern (`form.html`)

Every resource creation and update screen must use this card structure:

- **Card Layout:**
    - Centered card wrapper: `<div class="card bg-base-200 border border-base-300 shadow-md max-w-2xl mx-auto">`.
    - Card Body: `<div class="card-body">`.
    - Header: `<h2 class="card-title text-xl font-bold mb-4">`.
- **Form Action Footer:**
    - Bottom button group: `<div class="card-actions justify-end mt-6 gap-2">`.
    - Cancel / Back Button: `<a class="btn btn-ghost">Cancel</a>`.
    - Submit Button: `<button type="submit" class="btn btn-primary">Save Changes</button>`.

### 4.3 Semantic State Badges

Use the shared fragments (3.4) instead of writing badges by hand. Their current colours differ:

| State | `status.html` (list) | `badge.html` (detail, approvals) |
| :--- | :--- | :--- |
| `DRAFT` | `badge-warning` | `badge-ghost` |
| `PENDING_APPROVAL` | `badge-info` | `badge-warning` |
| `CONFIRMED` | `badge-success` | `badge-success` |
| `REJECTED` | `badge-neutral` | `badge-error` |
| `CANCELLED` | `badge-error` | `badge-neutral` |
| `EXPIRED` | `badge-neutral` | `badge-outline badge-secondary` |

Vehicle status uses `badge-success` (active) and `badge-neutral` (inactive).

### 4.4 Dates and Times

- Show timestamps with `${userTime.format(value)}` (`dd.MM.yyyy HH:mm`, viewer's time zone). Do not format stored values with `#temporals`.
- Pages that show or take times name the zone (`userTime.zone`).
