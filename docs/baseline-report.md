# ProjectGuard Baseline Report (Item 1)

**Date:** 2026-12-09  
**Working Branch:** `complete-v1` (branched from `step-b-journey` at `beb12f7`)  
**Remote Backup Verified:** `origin/review-dec10` at `beb12f7`  
**Stack Tested:** Frontend `http://localhost:5173` (Vite 7 dev server) | Backend `http://localhost:8080` (`Spring Boot 3.5.16` / Java 21) | ML Service `http://127.0.0.1:8000` (`FastAPI`, `projectguard-ml 0.9.0`) | MySQL `localhost:3306`

---

## 1.1 Git State, Stashes & Backup Verification

- **Branch checked out:** `complete-v1` created cleanly from `step-b-journey` (`beb12f7`).
- **Pre-existing local branches:** `main` (`0f7517f`, 6 commits ahead of local `origin/main` `8ce5e1a`), `step-b-journey` (`beb12f7`, 28 commits ahead of local `origin/main`), `backup-before-sync` (`2f54667`).
- **Remote backup status (`origin`):** `refs/heads/review-dec10` confirmed at `beb12f7`. (`refs/heads/main` on remote is `537ef6a`.)
- **Existing stashes (left untouched):**
  - `stash@{0}: On main: pre-step-b: untracked e2e docs and evidence`
  - `stash@{1}: On main: e2e-session: non-Step-A fixes (MlModelService, ProjectRiskAnalysisService, AdminDashboard, Login)`
- **Working tree before baseline execution:** Clean.

---

## 1.2 Datasource Settings, Test DB Setup & Student Journey Baseline

### Configured Datasource vs. Isolated Test Database
- **Configured in [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml):**
  - `spring.datasource.url`: `jdbc:mysql://localhost:3306/projectguard?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
  - Database name: `projectguard`
  - `spring.jpa.hibernate.ddl-auto`: `update`
  - Note: `backend/src/test/resources` does not exist, so test runs also inherit `application.yml` unless overridden.
- **Test Database Setup (Rule 5a/5b compliance):**
  - Started Spring Boot backend and executed Maven integration tests with `SPRING_DATASOURCE_URL` overridden to:
    `jdbc:mysql://localhost:3306/projectguard_test?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
  - Schema creation and startup seeding ran via Hibernate `ddl-auto: update`, `DataSeeder`, and `ProjectCatalogSeeder` with zero manual SQL migrations and zero writes to `projectguard`.
- **Cold-Start Seeding Bug Observed in `projectguard_test`:**
  - `ProjectCatalogSeeder` (`@Order(2)`) executed **before** `DataSeeder` (unannotated, default `LOWEST_PRECEDENCE`) on the empty `projectguard_test` schema.
  - Resulting initial DB counts in `projectguard_test`: `10` branches, `25` domains, `163` skills, `80` technologies, `8150` questions, **`25` catalog projects**, **`0` projects with `domain_id` (`projects_with_domain = 0`)**, **`0` `project_skills`**, **`0` `project_technologies`**.

### Live Student Browser Journey (`test_baseline_student_01`)

| # | Step & URL | Expected | Actual Outcome | Exact HTTP / Console Error Text |
|---|---|---|---|---|
| 1 | Register (`/register`) | Create student account (`test_baseline_student_01`, `STUDENT`) and enter authenticated session. | **PASS (UX gap):** `POST /api/auth/register` returns `200 OK` with JWT, `username`, `role="STUDENT"`. UI has no `Name` or `Role` inputs, discards JWT, and redirects to `/login`. | DOM autocomplete notice only; `0` failed requests. |
| 2 | Login & Fresh Dashboard (`/login` -> `/dashboard`) | Log in cleanly and display empty onboarding states without API errors. | **PASS with initial API errors:** Logged in cleanly (`POST /api/auth/login` `200 OK`). `/dashboard` renders empty states, but fires failing calls before profile exists. OAuth button `href` points to `http://localhost:58321/oauth2/authorization/google` instead of backend `8080`. | `GET /api/recommendations?refresh=false` -> **400 Bad Request**: `Please complete your student profile before requesting project recommendations.`<br>`GET /api/students/me` (x2) -> **404 Not Found**: `No student profile found for user: test_baseline_student_01`<br>`GET /api/assessments/my-results?page=0&size=3&sort=createdAt,desc` (x2) -> **404 Not Found**: `Profile not found for user: test_baseline_student_01` |
| 3 | Student Profile (`/profile`) | Create profile (CSE, AI / Machine Learning, Python ML, UG, Team Size 2, 12 weeks, 2 skills) and persist on reload. | **PASS (UI display gap):** `POST /api/students` (`201 Created`) and `PUT /api/students/1/skills` (`200 OK`) persist after reload (`GET /api/students/me` `200 OK`, `technologyName: "Python ML"`). Read-only summary omits `Technology / Stack`; range slider ignores programmatic change unless interacted via pointer/keyboard. | Pre-save initial `GET /api/students/me` (x2) -> **404 Not Found**. Zero errors on save or reload. |
| 4 | Assessment (`/assessments`) | Take one Python quiz and persist score. | **PASS (content defect):** 10-question Python quiz submitted (`POST /api/assessments/submit` -> `200 OK`): `100%`, `10/10`, `20/20 Weighted Pts`, `ADVANCED`. Seeded quiz contains mismatched/near-duplicate questions (Q4/Q5 distributed consistency/GC prompt paired with algorithm complexity answer). | `0` failed HTTP or console errors. |
| 5 | Recommendations (`/recommendations`) | Ranked CSE / AI & ML projects using profile and assessed Python skill. | **PARTIAL / DATA ANOMALY:** Initial `GET /api/recommendations?refresh=false` (`200 OK`) lists 25 un-tagged catalog projects (`domainId: null`, `requiredSkills: []`, `technologies: []`), ranking Cold-Chain & Mechanical Exoskeleton #1/#2 at `49%`. Bottom `"Next: Planning & Roadmap ->"` already links to `/roadmap/4` before project selection. `POST /api/recommendations/generate-fresh` (`200 OK`) generated 3 AI/ML projects (top `83%`: *Privacy-Preserving Federated Learning Pipeline*, `projectId: 27`), though #1 extracted bogus skill `"C"` causing a false skill-gap warning. | `0` failed HTTP/JS errors. |
| 6 | Select Project (`/recommendations` modal) | Select project `27`, save snapshot, navigate to roadmap. | **PASS:** `POST /api/ml-dataset/register` (`201 Created`, `id: 2`, `skillGap: 11.92`, `estimatedEffort: 180.0`) followed by refresh `200 OK`. UI displays confirmation and `"Go to Roadmap ->"` (`/roadmap/27`). | `0` errors. |
| 7 | Roadmap (`/roadmap/27` & `/roadmap`) | Load/compute Tech Check, Effort Estimate, and Roadmap cleanly for project `27`. | **PASS with 404 init noise & domain/task mismatch:** Tech Check (`POST /tech-validation` `200`, `40%`), Effort (`POST /effort-estimation` `200`, `168h`, `15w`), and `Recalculate Schedule` (`200`) work; active project `27` persists on `/roadmap`. Anomalies: dropdown lists only the 3 AI-generated projects; header displays `"Domain: Software"`; tasks use generic Java/React/JUnit templates for Python ML; Effort Team Size defaults to `1` instead of profile's `2`; Effort reports `168h` / `2027-03-24` vs Roadmap `169h` / `2027-02-04`. | Initial load: `GET /api/projects/27/tech-validation` (x2) -> **404 Not Found**: `No technology validation found for project 27`<br>`GET /api/projects/27/effort-estimation` (x2) -> **404 Not Found**: `No effort estimation found for project 27` |
| 8 | Risks (`/risks`) | Load project risk assessment cleanly and allow reassessment. | **BROKEN on initial load (action recovers):** `GET /api/projects/27/risk-score` throws **500** because a read-only transaction executes an `INSERT`; UI masks the 500 error as `"Risk assessment has not been generated for this project yet..."`. Clicking `Reassess Risk` (`POST /api/projects/27/risk-assessment` -> `200 OK`) succeeds (`18.3/100 LOW`, `RULE_BASED`). | `GET /api/projects/27/risk-score` (x2) -> **500 Internal Server Error**: `could not execute statement [Connection is read-only. Queries leading to data modification are not allowed] [insert into project_risk_assessments ...]` |
| 9 | Quality (`/quality`) | Load quality scoring config, audit, evaluation, and viva prep cleanly. | **BROKEN on initial load (actions recover):** `GET /api/quality-evaluation/config` throws **500** (`@Transactional(readOnly=true)` `INSERT`). `POST /quality-audit` (`200`, `31.2%`), `POST /quality-evaluation` (`200`, `37.9%`), and `GET /defense-prep` (`200`, 15 questions) work afterward, though multiple viva questions reference ProjectGuard's internal classes (`ProjectRiskAnalysisService`, `ChangeImpactService`) instead of project `27`. | `GET /api/quality-evaluation/config` (x2) -> **500 Internal Server Error**: `could not execute statement [Connection is read-only. Queries leading to data modification are not allowed] [insert into quality_scoring_configs ...]`<br>`GET /api/projects/27/quality-audit` (x2) -> **404 Not Found**: `No quality audit found for project 27` |
| 10 | Readiness (`/readiness`) | Load readiness config & history cleanly and generate report. | **BROKEN on initial load (action recovers):** `GET /api/readiness-reports/config` fails **400 Bad Request** wrapping the same read-only connection `INSERT` error. Clicking `Generate New Readiness Report` (`POST /api/projects/27/readiness-reports` -> `200 OK`) creates `PG-RPT-695AD029` (`NOT_READY`, `45.5%`, `3` missing dimensions). Return to `/dashboard` shows all requests `200 OK` and stepper updated cleanly. | `GET /api/readiness-reports/config` (x2) -> **400 Bad Request**: `could not execute statement [Connection is read-only. Queries leading to data modification are not allowed] [insert into readiness_report_configs ...]` |

---

## 1.3 Baseline Build & Automated Test Counts

Executed on `complete-v1` (`beb12f7`) with backend tests pointed at `projectguard_test` via `SPRING_DATASOURCE_URL`:

| Suite | Command | Run | Passed | Failed | Errors | Skipped | Notes |
|---|---|---:|---:|---:|---:|---:|---|
| **Backend (`backend/`)** | `mvn -q test` *(using `SPRING_DATASOURCE_URL=.../projectguard_test`)* | **159** | **159** | **0** | **0** | **0** | Verified from all 26 `TEST-*.xml` reports in `backend/target/surefire-reports/`. |
| **ML Service (`ml-service/`)** | `.\.venv312\Scripts\python.exe -m pytest -v` | **30** | **30** | **0** | **0** | **0** | Uses isolated in-memory / `tmp_path` fixtures; `ml-service/models/` remains empty (`0` models). |
| **Frontend Build (`frontend/`)** | `npm run build` | — | **PASS** | **0** | **0** | — | `vite build` transformed 140 modules cleanly into `dist/`. |

---

## 1.4 Provenance & Status of Existing `projectguard.ml_dataset` Records (Read-Only)

Observed directly via read-only `SELECT` against `projectguard.ml_dataset` (`0` rows modified, deleted, or verified). Total rows: **`9`** (`VALIDATED = 0`, `FEASIBLE = 0`, `NOT_FEASIBLE = 0`).

| `id` | Username (`student_profile_id`) | Project ID & Title | `data_source` | `validation_status` | `outcome_status` | `actual_outcome` | `final_completion_status` | Provenance / Notes |
|---:|---|---|---|---|---|---|---|---|
| `1` | `user6` (`590`) | `157` — *Non-Invasive Industrial Machine Health Monitoring...* | `PROJECT_REGISTRATION` | `PENDING` | `PENDING_OUTCOME` | `NULL` | `NULL` | Earlier manual/dev registration (`2026-11-12`); baseline 10 features complete (`hrs=15`, `effort=90`), no outcome submitted. |
| `8` | `user4` (`7`) | `220` — *EduMetric-Adaptive...* | `AI_GENERATION` | `SUBMITTED_FOR_VERIFICATION` | `PENDING_OUTCOME` | `NULL` | `PARTIALLY_COMPLETED` | Legacy dev row (`2026-11-24`); incomplete baseline (`available_hours_per_week=NULL`, `estimated_effort=NULL`), partial outcome (`120h`, `5/11` reqs, `4/5` feats, `+15d`, `label_evidence="it is good"`). |
| `9` | `user4` (`7`) | `221` — *FreightYield-IQ...* | `AI_GENERATION` | `INCOMPLETE` | `PENDING_OUTCOME` | `NULL` | `NULL` | Legacy dev row (`2026-11-24`) sharing student `user4`; missing `available_hours_per_week` and `estimated_effort`. |
| `28` | `test_student_a` (`1383`) | `2` — *Multispectral Crop Stress and Nitrogen Deficiency Detection...* | `PROJECT_REGISTRATION` | `SUBMITTED_FOR_VERIFICATION` | `PENDING_OUTCOME` | `NULL` | `COMPLETED` | **Synthetic QA/E2E test artifact** (`2026-12-05`); evidence prefixed `"TEST DATA: Synthetic E2E outcome submission..."`; mismatched counts (`number_of_requirements=2` vs `requirements_achieved=14`, `1` vs `4` features). |
| `31` | `pg_e2e_261205071540` (`1452`) | `387` — *Predictive IoT Telemetry Cold Chain Spoilage Mitigation Engine (Track 4)* | `PROJECT_REGISTRATION` | `SUBMITTED_FOR_VERIFICATION` | `PENDING_OUTCOME` | `NULL` | `COMPLETED` | **Synthetic E2E test artifact** (`2026-12-05`); evidence prefixed `"TEST DATA (Synthetic)..."`; `5/11` reqs achieved (`120h` vs `210h` est). |
| `36` | `stepb_s1_1796582144954` (`1589`) | `429` — *Autonomous Cloud Microservices Cost-Anomaly & Resource Right-Sizing Controller* | `PROJECT_REGISTRATION` | `PENDING` | `PENDING_OUTCOME` | `NULL` | `NULL` | **Automated Step B UI QA artifact** (`2026-12-06`); awaiting outcome. |
| `37` | `stepb_s1_1796582316731` (`1590`) | `431` — *Autonomous Cloud Microservices... (Track 2)* | `PROJECT_REGISTRATION` | `PENDING` | `PENDING_OUTCOME` | `NULL` | `NULL` | **Automated Step B UI QA artifact** (`2026-12-06`) on cloned catalog track; awaiting outcome. |
| `38` | `stepb_s1_1796660182575` (`1591`) | `433` — *Autonomous Cloud Microservices... (Track 3)* | `PROJECT_REGISTRATION` | `PENDING` | `PENDING_OUTCOME` | `NULL` | `NULL` | **Automated Step B UI QA artifact** (`2026-12-07`) on cloned catalog track; awaiting outcome. |
| `39` | `stepb_s1_1796660370530` (`1592`) | `435` — *Autonomous Cloud Microservices... (Track 4)* | `PROJECT_REGISTRATION` | `PENDING` | `PENDING_OUTCOME` | `NULL` | `NULL` | **Automated Step B UI QA artifact** (`2026-12-07`) on cloned catalog track; awaiting outcome. |

---

*Baseline captured strictly against `projectguard_test` without modifying existing `projectguard` data, stashes, schema SQL, or application code.*
