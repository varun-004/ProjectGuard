# ProjectGuard — Stage 9 Final Readiness & Documentation Audit

**Audit Date:** 2026-12-15  
**Git Branch:** `ui-polish` (preserved intact; no commits, pushes, merges, or deployments performed)  
**Verified Environment:** Spring Boot (`:8080`, `jdbc:mysql://localhost:3306/projectguard_test`), FastAPI ML Service (`:8000`), Vite/React UI (`:5173`), MySQL `8.0.44` (`projectguard_test` schema, `59` tables)  

> **Executive Verdict:**  
> - **Academic / Live Demo Readiness:** **READY** (all `24` lifecycle modules, full-stack workflows, DB persistence, UI polish across `37` routes × `6` viewports, and `300/300` unit/integration tests pass when configured with valid runtime credentials).  
> - **Production Deployment Readiness:** **NOT PRODUCTION-READY YET** — critical deployment/secret-default hardening items remain (`C1` hardcoded dev fallbacks in `application.yml`, `H1` live Tomcat `401` on `403` admin RBAC denials, `H2` interactive browser Google OAuth consent verification, `H3` missing container/prod profile/TLS/CORS automation), and supervised production ML feasibility remains intentionally gated at **`0/50`** verified student outcomes (`C2` data readiness gate).

---

## 1. Architecture Review

ProjectGuard follows a clean **3-tier + auxiliary ML microservice** architecture:

- **Presentation Tier ([frontend/](file:///E:/ProjectGuard/frontend)):** React `19.1.0` + Vite `7.0.0` + Tailwind CSS `4.3.3` `@theme` design system. Uses `React.lazy()` route-level code splitting across `23` views (`37` routes including aliases/redirects) behind `ProtectedRoute`, `ErrorBoundary`, `AuthContext`, and `ActiveProjectContext`.
- **Application Tier ([backend/](file:///E:/ProjectGuard/backend)):** Java `21` (`OpenJDK 21.0.12.1`) + Spring Boot `3.5.16` with `21` REST controllers, `@Transactional` domain services across all 24 phases, `51` Spring Data JPA repositories, `PdfReportBuilder` binary PDF generation, `ApiMonitoringFilter` telemetry, `JwtAuthenticationFilter` + `GoogleAuthenticationSuccessHandler`, and `MlServiceClient`.
- **ML Inference & Dataset Tier ([ml-service/](file:///E:/ProjectGuard/ml-service)):** Python FastAPI microservice exposing `/health`, dataset validation/encoding/split utilities, `ModelRegistry` (`ml-service/models/`), Random Forest / Gradient Boosting training & prediction, plus an isolated `PublicRiskService` (`ml-service/public_risk_models/`).
- **Persistence Tier (MySQL `8.0`):** `59` relational tables in `projectguard_test`. Seeded catalog verified live: `10` engineering branches, `25` domains, `80` technologies, `163` skills, `8,150` assessment questions, and `110` project records (`25` curated catalog templates + test projects).

**Architecture Strengths:** Strict separation between production `ml_dataset` governance (`ml-service/models/`) and experimental Mendeley public-data benchmarking (`ml-service/public_risk_models/`); stateless JWT session model; consistent DTO validation; explicit `NOT_AVAILABLE` / `INSUFFICIENT_DATA` honesty guards.  
**Architecture Gaps:** Duplicate AI config blocks in [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml) (`projectguard.ai.*` vs. `gemini.api.*`); synchronous `RestClient` ML calls inside request threads (`MlServiceClient`, `10s` timeout).

---

## 2. Security Audit

*(Values of secrets, keys, `.env.local`, and tokens are never logged or printed.)*

| Control Area | Finding / Implementation Evidence | Status / Severity |
|---|---|---|
| **JWT Signing & Enforcement** | [JwtService.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/service/JwtService.java#L25-L30) enforces `>= 32` byte HS256 secret on boot; `1h` expiration; [JwtAuthenticationFilter.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/security/JwtAuthenticationFilter.java#L58-L61) rejects disabled users (`401`). However, [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml#L54) includes a dev fallback `jwt.secret` string. | **CRITICAL (Prod Config)** if deployed without `JWT_SECRET` override |
| **Database & OAuth Env Vars** | [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml#L7-L8) defaults `DB_PASSWORD:1234` for local dev. `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` have no defaults and must be injected at runtime. | **CRITICAL (Prod Config)** for `DB_PASSWORD` default |
| **External AI Keys** | `AI_API_KEY` / `GEMINI_API_KEY` default to empty string; `AI_PROVIDER` defaults to `none`; never embedded in responses after CP4 UI fix. Dual `projectguard.ai.*` and `gemini.api.*` blocks remain in `application.yml`. | **MEDIUM** (dual config cleanup pending) |
| **Frontend Bundle Secret Scan** | Recursive `Select-String` across `frontend/dist/assets/*.js` for `JWT_SECRET`, `GEMINI_API_KEY`, `AI_API_KEY`, `DB_PASSWORD`, `GOOGLE_CLIENT_SECRET`, `AIzaSy`, `BEGIN PRIVATE KEY` returned **0 matches**. | **PASS** |
| **RBAC & Live Container Status** | [SecurityConfig.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/config/SecurityConfig.java#L181-L263) enforces `ROLE_ADMIN`, `ROLE_STUDENT`, ownership checks, and `ProtectedRoute` UI guards (`8/8` UI RBAC redirects pass). **Live Defect:** When `STUDENT` calls `GET /api/admin/stats`, `ApiMonitoringFilter` audits `403` (`API_ACCESS_DENIED`), then `sendError(403)` forwards to Tomcat `/error` without `ERROR`-dispatch auth preservation (`SecurityConfig.java:268-277`), returning HTTP `401` (`Content-Length: 0`) instead of `403`. | **HIGH** (access blocked securely, HTTP semantics wrong on live Tomcat) |
| **CORS Policy** | Backend [SecurityConfig.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/config/SecurityConfig.java#L91-L107) restricts origins to localhost ports plus `APP_FRONTEND_URL`; [main.py](file:///E:/ProjectGuard/ml-service/app/main.py#L34-L39) allows localhost `5173`/`8080` only. | **HIGH (Deployment)** — ML origins & prod frontend origin need env injection |
| **SQL Injection** | Recursive search across `backend/src/main/java/**/*.java` found zero `nativeQuery = true` or `createNativeQuery` strings. Only static index-cleanup DDL exists in `DataSeeder.java`. All runtime queries use parameterized Spring Data JPA. | **PASS** |
| **Input Validation & Uploads** | Jakarta Bean Validation (`@Size(max = 200)` on `TaskRequest.title`, verified `200=201` / `201=400`) and Pydantic schemas (`422`) validate payloads. [ProfilePhotoService.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/service/ProfilePhotoService.java#L24-L105) enforces 5 MB limit, content-type/extension allowlist (`jpg`, `jpeg`, `png`, `webp`), UUID filenames, and `.normalize().startsWith(uploadRootPath)` traversal check. Note: `/uploads/**` is publicly permitted for avatar serving (`SecurityConfig.java:178`). | **PASS** |
| **Error Disclosure** | No stack traces exposed in JSON responses, and `server.error.include-stacktrace` is disabled. However, [GlobalExceptionHandler.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/exception/GlobalExceptionHandler.java#L220-L288) passes raw `exception.getMessage()` in `safeMessage(...)` for unexpected runtime exceptions (`500`). | **MEDIUM** |
| **Google OAuth E2E** | `/oauth2/authorization/google` returns HTTP `302` to `accounts.google.com` via port `8080` (`OAuth2ClientRegistrationIntegrationTest` passes); interactive Google consent login in a real browser remains manually unverified. | **HIGH (Verification Gap)** |

---

## 3. Performance Audit

### Frontend Bundle & Code Splitting (`vite build`, post-final edit)
- `React.lazy()` in [App.jsx](file:///E:/ProjectGuard/frontend/src/App.jsx#L11-L34) splits all 23 page routes into independent async chunks (`614` modules transformed in `10.89s`).
- Core app bundle: `index-*.js` **`344.86 kB`** (`110.30 kB` gzip) + CSS `index-*.css` **`67.73 kB`** (`11.82 kB` gzip).
- Heaviest route chunks (all lazy-loaded on demand):
  - `HeroNeuralVisual-*.js` (Three.js on landing `/` only): **`532.69 kB`** (`132.94 kB` gzip) — triggers Vite `>500 kB` chunk warning; mobile/low-core/`prefers-reduced-motion` falls back to inline SVG.
  - `Landing-*.js`: **`180.30 kB`** (`60.33 kB` gzip).
  - Workspace modules (`PlanWorkspace` `75.96 kB`, `FinishWorkspace` `65.97 kB`, `ProjectRecommendations` `44.49 kB`, `ProjectRiskDashboard` `43.49 kB`, `ProjectFeasibilityPredictor` `32.29 kB`, `MlDatasetManagement` `31.89 kB`).

### Live Endpoint & ML Latency Measurements (3-run averages on localhost)
| Endpoint | HTTP | Avg Latency (ms) | Payload (bytes) | Assessment |
|---|---:|---:|---:|---|
| Frontend `/` (`text/html`) | `200` | `275.4` | `1,254` | Good (Vite dev on-demand transform) |
| Backend `/actuator/health` | `200` | `30.6` | `15` | Fast |
| ML Service `/health` | `200` | `15.3` | `61` | Fast |
| ML Service `/public-risk/status` | `200` | `17.3` | `2,440` | Fast |
| `GET /api/students/me` | `200` | `58.9` | `1,141` | Good |
| `GET /api/recommendations` | `200` | `97.9` | `6,261` | Good |
| `GET /api/projects/2/traceability` | `200` | `75.3` | `4,520` | Good |
| `GET /api/ml-model/status` | `200` | `52.5` | `264` | Good |
| `GET /api/admin/platform` | `200` | `50.8` | `17,418` | Good |
| `GET /api/projects/2/progress` | `200` | `195.2` | `10,302` | Acceptable (multi-table execution/task aggregation) |
| `GET /api/ml-model/public-risk/project/2` | `200` | `272.2` | `2,240` | Acceptable (Spring Boot -> FastAPI -> RF prediction) |

**Database / Query Notes:** `spring.jpa.open-in-view: false` is properly enabled (`application.yml:23`) preventing lazy-load anti-patterns during JSON serialization. `show-sql: true` is active for dev diagnostics and should be set to `false` in production to eliminate stdout I/O overhead.

---

## 4. Deployment & Documentation Readiness

### Deployment Checklist & Gaps
- **Build & Start Commands Verified:**
  - ML: `cd ml-service; .\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000` (health: `GET /health`)
  - Backend: `cd backend; .\mvnw.cmd spring-boot:run` (or `java -jar target/projectguard-backend-0.0.1-SNAPSHOT.jar`; health: `GET /actuator/health`)
  - Frontend: `cd frontend; npm run build` (static bundle `frontend/dist/`, served via CDN/Nginx with `/api` & `/oauth2` proxy to `:8080`)
- **Required Runtime Env Vars (Prod):** `SPRING_DATASOURCE_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (`>=32` bytes), `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `APP_BASE_URL`, `APP_FRONTEND_URL`, `ML_SERVICE_URL`, `VITE_API_BASE_URL`, `VITE_OAUTH_BASE_URL`, optional `AI_PROVIDER` / `AI_API_KEY`.
- **Missing Production Infra (Out of Repo Today):** No `Dockerfile`, `docker-compose.yml`, production Spring profile (`application-prod.yml` with `ddl-auto: validate` & `show-sql: false`), reverse-proxy TLS termination config, persistent object storage for `/uploads/**`, or env-driven `allow_origins` in `ml-service/app/main.py`.

### Documentation Updates Applied in Stage 9
Updated [README.md](file:///E:/ProjectGuard/README.md) to remove stale claims and match the verified implementation:
- Removed references to non-existent `database/01-init-schema.sql` / `database/02-ml-dataset.sql` and accurately documented Hibernate `ddl-auto: update` + `schema-phase*.sql` + `@Order` seeders.
- Documented both `ml-service` Python `3.14.4` (`requirements.txt` / `.venv`) and Python `3.12.10` (`requirements-312.txt` / `.venv312`).
- Documented Stage 1–6 enterprise UI workspaces, `Landing.jsx`, Three.js/Framer Motion dependencies, `VITE_HIDE_ML_TRAINING_STATUS`, `node --test tests/*.test.mjs`, the isolated Public-Data Risk Benchmark (`57.5%` accuracy disclaimer), live Tomcat `401`-on-`403` quirk, and deployment env requirements.

---

## 5. MCA Final-Year Project Evaluation

| Criterion | Honest Assessment |
|---|---|
| **Problem & Existing Limits** | Capstone/academic teams frequently pick misaligned scopes, underestimate effort, miss dependency gaps, fail to track requirement-to-test traceability, and lack viva prep. Existing tools (Jira/Trello/static templates) separate planning, risk, quality checks, and defense prep without domain calibration. |
| **Solution & Innovation** | Unifies all 24 phases from skill assessment through viva defense PDF readiness in one workspace—combining deterministic engineering models (`T^0.85` effort, 5D risk, staleness invalidation across scope changes) with **truthful ML governance** (blocking prediction fabrication below 50 verified outcomes and exposing out-of-distribution warnings on external public IT benchmarks). |
| **Architecture & Technology** | Strong modern 3-tier stack (React 19 + Tailwind 4 + Three.js, Spring Boot 3.5 / Java 21, MySQL 8 across 59 tables, Python FastAPI + scikit-learn). |
| **ML Contribution (Honest)** | Engineered end-to-end 10-feature dataset ingestion, evaluator verification anti-cheating controls, group-aware train/test splitting, and an isolated Mendeley 5,000-row public risk benchmark (`57.5%` test accuracy vs `69.3%` baseline, explicitly non-authoritative). Honest limitation: production student feasibility classifier remains untrained (`0/50` verified outcomes) rather than trained on synthetic student labels. |
| **Testing & Demo Readiness** | Strong automated coverage (`223` backend tests + `38` ML tests + `39` frontend tests + `222`-check Chrome viewport audit + `25/26` E2E checks). Ready for an impressive faculty/viva live demo (`VITE_HIDE_ML_TRAINING_STATUS` optional cleanly). |
| **Missing Evidence (Honest)** | 1) Interactive browser completion of Google OAuth consent screen (`302` redirect & handler verified; live consent flow unexecuted manually). 2) Supervised Phase 10/12 model accuracy on `>=50` real student project outcomes (blocked by authentic data collection). 3) External SonarQube/static code analysis integration (`NOT_AVAILABLE` placeholder state by design). |

---

## 6. Final Report Summary

### Completion % & Calculation
Calculated across the **24 implemented lifecycle phases** (`21` Complete `@ 1.0` + `3` Partial `@ 0.5`):
$$\text{Phase Implementation Completion} = \frac{21(1.0) + 3(0.5)}{24} = \frac{22.5}{24} = \mathbf{93.8\%}$$
*(Plus cross-cutting deliverables completed at `100%`: Enterprise Landing + Stage 1–6 UI Polish and isolated Public-Data Risk Benchmark.)*

### Feature Matrix
- **Completed (`21` Phases + Cross-Cutting UI/Public-Risk):**
  Phases `1–8` (Auth, JWT, RBAC, Profiles, Photo Upload, Assessments, Recommendations, Skill Gaps, Quality Gate), Phase `9` (ML Dataset Pipeline & Verification Queue), Phase `11` (Execution, Tasks, Effort Logs, Progress, 5D Risks), Phases `13–18` (Tech Validation, Effort Estimation, Roadmap, Team Collaboration, Learning Assistant, Quality & Defense Audits), Phases `20–24` (Change Impact + Propagation, Traceability Matrix, Weighted Quality Evaluation, Technical Defense Viva Coach, Unified Readiness Report + PDF Export), plus Enterprise UI Modernization & Isolated Public-Data Risk Benchmark.
- **Partial (`3` Phases):**
  - **Phase 10 & Phase 12 (Production ML Training & Feasibility Inference):** Code & quality gates 100% implemented and tested; **data-gated at `0/50` verified outcomes** (`modelAvailable: false`).
  - **Phase 19 (Platform Operations & Deployment):** Monitoring, health, backups, audit logs, and user governance complete; lacks production packaging (`Docker`/prod profile) and live Tomcat returns `401` on `403` admin `/error` dispatch.
- **Missing / Deferred by Design:**
  Automated external SAST code-quality analyzer (intentionally reports `NOT_AVAILABLE`), real student outcome accumulation (`>=50` rows), interactive Google OAuth browser sign-in proof, and container/CI deployment manifests.

### Defect Register by Severity

- **CRITICAL (Production Deployment / Data Gate — Demo Operational)**
  - `C1` [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml#L8-L54): Hardcoded dev fallbacks (`DB_PASSWORD:1234`, default `jwt.secret`, `ddl-auto: update`, `show-sql: true`) must never reach production unoverridden.
  - `C2` (`ml_dataset`): Production supervised ML classifier has `0/50` verified outcomes (`modelAvailable: false`) — cannot provide live trained ML feasibility predictions until 50 real outcomes are verified.
- **HIGH**
  - `H1` [SecurityConfig.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/config/SecurityConfig.java#L268-L277): Live Tomcat converts `403` admin RBAC rejections into HTTP `401` during `/error` dispatch (`ApiMonitoringFilter` correctly audits `403`).
  - `H2` (Verification Gap): Interactive Google OAuth browser consent callback not manually tested end-to-end (backend redirect & handler integration tests pass).
  - `H3` (Deployment Gap): No `application-prod.yml`, Docker/TLS packaging, or dynamic ML CORS `allow_origins`.
- **MEDIUM**
  - `M1` [GlobalExceptionHandler.java](file:///E:/ProjectGuard/backend/src/main/java/com/projectguard/exception/GlobalExceptionHandler.java#L220-L288): `safeMessage()` returns raw internal `exception.getMessage()` on unhandled `500` errors.
  - `M2` [application.yml](file:///E:/ProjectGuard/backend/src/main/resources/application.yml#L60-L75): Duplicate `projectguard.ai.*` and `gemini.api.*` property blocks remain across AI services.
  - `M3` [frontend/package.json](file:///E:/ProjectGuard/frontend/package.json#L10) & Three.js bundle: `npm test` runs only `landing.test.mjs` (`9` full suites run via `node --test tests/*.test.mjs`); `HeroNeuralVisual` Three.js lazy chunk is `532.69 kB` (`132.94 kB` gzip).
  - `M4` ([public_risk_metrics.json](file:///E:/ProjectGuard/ml-service/public_risk_models/public_risk_metrics.json)): Auxiliary Mendeley benchmark achieves `57.5%` accuracy (`6.67%` `high`-risk recall) vs. `69.3%` majority baseline (truthfully labeled).
- **LOW**
  - `L1`: `GET /api/projects/{id}/quality-audit` returns `404` before a project's first audit (caught cleanly in UI with zero console errors).
  - `L2`: `ml-service` has separate `requirements.txt` (Python `3.14` `.venv`) and `requirements-312.txt` (Python `3.12` `.venv312`).
  - `L3`: Minor `window.alert` task error fallback in `ProjectRiskDashboard` and raw camelCase metric keys in `PlatformAdmin` overview.

### Consolidated Test & Verification Results
| Suite / Check | Scope | Result |
|---|---|---|
| Backend Maven (`.\mvnw.cmd -q test`) | `49` test files, SpringBootTest + MockMvc + Service unit suites | **`223 / 223` PASSED** (`0` fail, `0` skip) |
| Python ML (`python -m pytest`) | Dataset validation, splitting, model training/gate, public-risk endpoints | **`38 / 38` PASSED** (`3` deprecation warnings) |
| Frontend Unit & UI Tests (`node --test tests/*.test.mjs`) | `9` suites covering landing, design system, nav, ML honesty, error states | **`39 / 39` PASSED** (`0` fail, `0` skip) |
| Frontend Prod Build (`vite build`) | Production bundle compilation (`614` modules) | **PASSED** (`10.89s`, `BUILD_EXIT=0`) |
| Stage 7 Chrome/Playwright QA (`stage7_frontend_qa.py`) | `37` routes × `6` widths (`360–1536px` = `222` checks) + RBAC routing | **PASSED** (`0` overflow, `0` `<44px` targets, `0` unlabeled inputs, `0` console/img errors; `8/8` RBAC) |
| Keyboard, Modal & Print Audit (`keyboard_verify_v2.py`) | Sidebar nav, drawer Escape, Tabs arrow keys, `360px` modal, `@media print` | **`9 / 9` PASSED** |
| Stage 8 Full-Stack E2E (`stage8_integration_suite.py`) | Live MySQL `projectguard_test` + API + ML + Chrome UI reload persistence | **`25 / 26` PASSED** (`1` fail: `H1` `401` vs `403` on `/api/admin/stats`) |

---

## 7. Live Demo Checklist & Remaining Actions

### Live Demo Checklist (Before Presenting)
1. Start MySQL 8 and verify schema (`projectguard` for demo data or `projectguard_test` for dry-run).
2. Export `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` (plus optional `AI_PROVIDER` / `GEMINI_API_KEY` if live AI generation will be shown).
3. Start ML Service (`:8000` -> verify `http://127.0.0.1:8000/health` returns `UP`), Spring Boot (`:8080` -> `http://127.0.0.1:8080/actuator/health` returns `UP`), and Vite (`:5173`).
4. Verify `frontend/.env.local` setting for `VITE_HIDE_ML_TRAINING_STATUS` matches whether you want `0/50` training-pending badges shown (`false`) or hidden (`true`, retaining `"Baseline analysis from your profile"` & the verbatim public-risk disclaimer).
5. Walk the 5-stage demo script: `/` Landing -> `/login` -> `/dashboard` -> `/profile` & `/assessments` -> `/recommendations` -> `/predict` (Feasibility + Public-Data Benchmark) -> `/plan` -> `/workspace` & `/risks` -> `/finish` (Traceability, Quality, Viva, Printable Readiness Report PDF) -> `/admin` (`ADMIN` console).

### Remaining Actions Before Production Release
1. **Fix `H1` (`SecurityConfig.java`):** Add `.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()` or a dedicated JSON `accessDeniedHandler` returning HTTP `403`.
2. **Externalize Prod Secrets & Profile (`C1`, `H3`):** Add `application-prod.yml` (`ddl-auto: validate`, `show-sql: false`, fail-fast non-default `JWT_SECRET` & `DB_PASSWORD`, HTTPS `APP_BASE_URL`/`APP_FRONTEND_URL`, and env-configured FastAPI `allow_origins`).
3. **Complete Manual Google OAuth Consent Check (`H2`):** Execute live browser consent flow and confirm `/dashboard` redirect & reload persistence.
4. **Sanitize Unhandled `500` Error Messages (`M1`) & Consolidate AI Config (`M2`):** Mask `exception.getMessage()` on unexpected `500` responses in `GlobalExceptionHandler` and unify on one AI property block in `application.yml`.
5. **Update `package.json` `"test"` script (`M3`):** Change `"test"` to `"node --test tests/*.test.mjs"` so `npm test` runs all `39` checks.
6. **Collect `50+` Real Verified Student Outcomes (`C2`):** Once `50` authentic `VALIDATED` rows exist across both `FEASIBLE` and `NOT_FEASIBLE`, execute the `/api/ml-model/train` pipeline and inspect real precision/recall/weighted-F1 before activating the model.

