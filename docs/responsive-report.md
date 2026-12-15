# ProjectGuard Frontend Responsive Audit & Verification Report

**Branch:** `ui-polish`  
**Scope:** Frontend only (`E:\ProjectGuard\frontend`) — no backend, database schema, auth/JWT/OAuth/RBAC, ML, or 50-record gate changes.  
**Test Database Verified:** `projectguard_test` (`jdbc:mysql://localhost:3306/projectguard_test`, `SELECT DATABASE() = projectguard_test`), live servers on `127.0.0.1:5173` (Vite), `127.0.0.1:8080` (Spring Boot), and `127.0.0.1:8000` (FastAPI ML service).  
**Viewports Tested:** `360`, `390`, `768`, `1024`, `1280`, `1536` px (`30` routes × `6` widths = `180` viewport checks, `180` PNG screenshots saved under `...\scratch\screenshots\final\`).

---

## 1. Checkpoint Progression Summary

| Checkpoint | Routes Audited | Full-Pass Routes (`0` issues across all 6 widths) | Overflow Route-Widths | `<44px` Touch Targets (`360`/`390` px) | `<14px` Readable Text (`360`/`390` px) | Console Errors |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Baseline (Checkpoint 1)** | 30 | 0 / 30 | 26 | 434 (374 visible + 60 `.sr-only` skip links) | 904 | 0 |
| **After Shared Layer (Checkpoint 2)** | 30 | 0 / 30 | 1 | 212 (152 visible + 60 `.sr-only` skip links) | 804 | 0 |
| **Final Verified (Checkpoints 3 & 4)** | 30 | **30 / 30** | **0** | **0** *(visible interactive controls)* | **0** | **0** |

> **Measurement Note:** Baseline and Checkpoint 2 counted the visually hidden `1x1` `"Skip to main content"` (`sr-only`, visible on keyboard `:focus`) accessibility anchor twice per route (`360` and `390` px = `60` total hits across 30 routes). Before Checkpoint 3/4 re-verification, `el.classList.contains('sr-only')` was excluded from touch-target warnings in `responsive_audit.py`.

---

## 2. Root Causes Identified & Resolved

### Checkpoint 2 — Shared Layout & Design System Layer
1. **`PageHeader` & `ProjectPicker` horizontal overflow (`873px` at `768px` tablet across `/plan*`, `/roadmap`, `/workspace`, `/changes`, `/finish*`):**
   - `PageHeader.jsx` used `md:flex-row` alongside `<div className="shrink-0 w-full md:w-auto">` without `min-w-0` or `max-w-full`, while `<select>` in `ProjectPicker.jsx` expanded to the intrinsic width of long project titles (`808px`).
   - **Fix:** Switched `PageHeader.jsx` header layout to `lg:flex-row lg:items-center` with `min-w-0 max-w-full w-full lg:w-auto lg:max-w-sm lg:shrink-0`, constrained `ProjectPicker.jsx` `<select>` controls with `w-full max-w-full min-w-0 truncate min-h-[44px]`, and replaced `min-w-[260px]` / `min-w-64` wrappers in `ActiveProjectWorkspace.jsx`, `FinishWorkspace.jsx`, and `ProjectReadinessReport.jsx` with `min-w-0 w-full`.
2. **Phone Badge & Button horizontal overflow (`368px`–`554px` at `360`/`390` px on `/assessments`, `/predict`, `/recommendations`):**
   - `Badge.jsx` enforced `whitespace-nowrap` on multi-word status pills and requirement badges; `Button.jsx` enforced `whitespace-nowrap` globally.
   - **Fix:** Updated `Badge.jsx` to `max-w-full whitespace-normal text-left leading-snug` (`shrink-0` icons) and `Button.jsx` to `max-w-full whitespace-normal sm:whitespace-nowrap text-center leading-snug` with `min-h-[44px]` on `sm` buttons at `<640px`.
3. **Shared Interactive Touch Targets `<44px` & Sub-14px Phone Text:**
   - Updated `Navbar.jsx` brand link (`min-h-[44px]`), `Breadcrumbs.jsx` (`min-w-[44px] min-h-[44px]` hit areas on phone with `-my-2` compact spacing and `text-sm sm:text-xs`), `Tabs.jsx` (`min-h-[44px]` on pill & underline tabs on phone, `text-sm sm:text-xs`), `Card.jsx` (`min-w-0`, `CardDescription` `text-sm`), `Input.jsx` (`hint` / `error` `text-sm sm:text-xs`), `Modal.jsx` (`text-sm`), `Table.jsx` (`w-full min-w-0 max-w-full`, `TableHead` `text-sm sm:text-xs`), `States.jsx` (`text-sm`), and `index.css` (`.pg-table-wrapper` `inline-size: 100%; min-inline-size: 0;`).

### Checkpoint 3 — Page-by-Page Fixes
- **Auth & Get Started / Projects:**
  - `Landing.jsx`, `Login.jsx`, `Register.jsx`: Upgraded `"Show/Hide"` password toggle buttons (`min-h-[44px] sm:min-h-[32px]`) and helper captions (`text-sm sm:text-xs`).
  - `Dashboard.jsx`: Upgraded compact action links (`Edit`, `View all`, `View Readiness Report`) to `min-h-[44px]` hit targets on mobile, stacked 7-stage grid cleanly from `1 -> 2 -> 4 -> 7` columns, and raised phone helper text to `>=14px`.
  - `StudentProfile.jsx`, `Assessments.jsx`: Upgraded secondary metadata & timestamps to `text-sm sm:text-xs`.
  - `ProjectRecommendations.jsx`: Upgraded `"Count"` `<select>` and `"Skill gap"` `<Link>` pills to `min-h-[44px]` and readable `text-sm sm:text-xs` cards.
  - `ProjectFeasibilityPredictor.jsx`: Upgraded Public Risk disclaimer/metrics/simulation/submissions copy and table rows (`text-sm sm:text-xs`) while preserving `HIDE_ML_TRAINING_STATUS` and `"Estimated from public IT-project data. Not a ProjectGuard-verified model."`.
- **Plan & Build:**
  - `ProjectPlanningRoadmap.jsx`: Upgraded custom-stack input, `"Evaluate Custom Stack"`, effort numeric inputs & complexity `<select>`, `"Recalculate Schedule"`, and milestone `"Manage tasks and log effort →"` links to `min-h-[44px]`; converted effort grid to `grid-cols-1 sm:grid-cols-2 lg:grid-cols-4` and copy to `text-sm sm:text-xs`.
  - `PlanWorkspace.jsx`, `LearningAssistant.jsx`, `ActiveProjectWorkspace.jsx`: Upgraded status selects, score inputs, workspace quick-links, and helper copy (`min-h-[44px]`, `text-sm sm:text-xs`).
  - `ProjectRiskDashboard.jsx`: Upgraded tab navigation buttons, `Add Milestone`, `Add Task`, task status `<select>`, `Blocker`, and `Log Effort` controls (`min-h-[44px]` on phone) and risk/milestone copy (`text-sm sm:text-xs`).
  - `TeamCollaboration.jsx` and `ChangeImpactAnalysis.jsx` passed all 6 widths after Checkpoint 2 shared-layer fixes with zero page edits needed.
- **Finish & Admin:**
  - `TraceabilityMatrix.jsx`, `ProjectQualityDefense.jsx`, `ProjectReadinessReport.jsx`, `FinishWorkspace.jsx`: Upgraded matrix rows, audit refresh button (`min-h-[44px]`), readiness picker container (`min-w-0 w-full`), and footer/subtext (`text-sm sm:text-xs`).
  - `AdminDashboard.jsx`: Fixed `MetricRow` (`w-44` label squeezing `w-10` percentage 9px past `360px` viewport) by wrapping cleanly on narrow screens (`flex-wrap sm:flex-nowrap`), upgraded `Refresh Stats` / `Dataset Studio →` / `ML Models (Phase 10) →` to `min-h-[44px]` on phone, and upgraded card subtext to `text-sm sm:text-xs`.
  - `AdminRiskOverview.jsx`, `MlDatasetManagement.jsx`, `MlModelManagement.jsx`, `PlatformAdmin.jsx`: Upgraded tabs, filters (`min-h-[44px]`), table `Evaluate` / pagination buttons, links, and table/card copy (`text-sm sm:text-xs`).

---

## 3. Final 30-Route Verification Matrix (`final` Run)

All 30 routes were verified in headless Google Chrome across `360`, `390`, `768`, `1024`, `1280`, and `1536` px after the final code edit (`MlModelManagement.jsx`).

| Route | Baseline Fails (`ovW` / `touch` / `text` / `ce`) | Final (`360, 390, 768, 1024, 1280, 1536`) | Status |
| :--- | :---: | :---: | :--- |
| `/roadmap` | `1 / 46 / 86 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/recommendations` | `3 / 38 / 36 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/workspace` | `3 / 26 / 14 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/admin/ml-dataset` | `0 / 34 / 238 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/plan?tab=skill-gap` | `3 / 18 / 28 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/risks` | `0 / 26 / 38 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/risks/2?tab=milestones` | `0 / 26 / 38 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/plan?tab=effort` | `1 / 20 / 20 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/plan` | `1 / 18 / 18 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/finish` | `3 / 10 / 24 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/finish?tab=viva` | `3 / 10 / 24 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/plan?tab=learning` | `1 / 16 / 12 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/predict` | `2 / 10 / 10 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/admin` | `1 / 10 / 98 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/changes` | `1 / 10 / 4 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/finish?tab=quality` | `1 / 10 / 10 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/finish?tab=readiness` | `1 / 10 / 10 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/dashboard` | `0 / 12 / 14 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/predict?tab=simulator` | `0 / 10 / 6 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/predict?tab=submit_outcome` | `0 / 10 / 10 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/teams` | `0 / 10 / 4 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/assessments` | `1 / 6 / 6 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/predict?tab=my_submissions` | `0 / 8 / 14 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/admin/ml-model` | `0 / 6 / 18 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/admin/platform` | `0 / 6 / 106 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/admin/risks` | `0 / 6 / 8 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/profile` | `0 / 6 / 4 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/register` | `0 / 6 / 4 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/login` | `0 / 6 / 0 / 0` | `0 / 0 / 0 / 0` | **PASS** |
| `/` | `0 / 4 / 2 / 0` | `0 / 0 / 0 / 0` | **PASS** |

---

## 4. Live Chrome Keyboard Accessibility & Print Verification

Executed via `...\scratch\keyboard_verify.py` against the running Vite dev server:
1. **Desktop `Navbar` Dropdown (`1280px`):** Focused `"Plan"`, `Enter` opened `[role="menu"]`, `ArrowDown` moved focus to `[role="menuitem"]`, `Escape` closed menu and restored focus to trigger — **PASS**.
2. **Mobile `Navbar` Slide-Over Drawer (`360px`):** Focused hamburger button, `Enter` opened `#mobile-slide-over-menu`, `Escape` closed drawer cleanly — **PASS**.
3. **Accessible `Tabs` (`/plan`, `1280px`):** `ArrowRight` advanced from `"Tech Stack Validation"` to `"Skill Gap"`, `Home` returned to `"Tech Stack Validation"` — **PASS**.
4. **`Modal` Viewport Fit & `Escape` (`/recommendations`, `360px`):** Opened project dossier modal (`328 × 699` px inside `360 × 760` viewport), `Escape` closed dialog — **PASS**.
5. **`@media print` Readiness View (`/readiness`, `1024px`):** Navbar hidden (`display: none`), `#main-content` rendered with `overflowPx = 0` (`sw=1024, cw=1024`) — **PASS**.

---

## 5. Production Build & Automated Frontend Test Suite

Executed in `E:\ProjectGuard\frontend` after all edits:
- **`.\node_modules\.bin\vite.cmd build`:** Succeeded (`158` modules transformed, built in `3.70s`, exit code `0`).
- **`node --test tests/*.test.mjs`:** **`37 / 37` tests passed** across **`9` suites** (`0` failures, `0` skipped, `0` cancelled).

---

## 6. Observational Notes (Out-of-Scope Items Left Untouched)
- `FinishWorkspace.jsx` uses tab key `'defense'` in `FINISH_TABS` (`?tab=defense`), whereas `?tab=viva` is accepted as an unmapped query param that falls back to `'traceability'`. Left untouched per scope rule preserving existing route/tab contracts.
