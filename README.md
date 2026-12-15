# ProjectGuard

**Enterprise Project Intelligence, Feasibility Governance, Execution Tracking & Readiness Evaluation Platform**

ProjectGuard is a full-stack software engineering lifecycle platform guiding student teams, evaluators, and administrators across **24 integrated phases**—from skill profiling, diagnostic assessments, and rule-calibrated recommendations through tech-stack validation, effort estimation, roadmap scheduling, execution & 5D risk telemetry, team collaboration, change impact control, bidirectional traceability, weighted quality evaluation, technical viva defense preparation, and PDF readiness reporting.

---

## Key Features by Workflow Stage

### 0. Public Landing & Workspace Shell
- **Public Enterprise Landing (`/`):** Navy/indigo hero with lazy-loaded Three.js neural-network visual (plus responsive SVG fallback and `prefers-reduced-motion` support), 7-stage pipeline walkthrough, honest ML disclosure, and auth entry (`/register`, `/login`).
- **Grouped Enterprise Navigation & Design System:** Tailwind CSS 4 `@theme` design tokens, vector SVG `<Icon>` library (no emoji glyphs), responsive desktop sidebar (`lg+`) + mobile slide-over drawer (`<1024px`), shared UI primitives (`PageHeader`, `Card`, `KpiCard`, `Badge`, `Tabs`, `Table`, `Modal`, `ChartWrapper`, `Skeleton`, `EmptyState`, `ErrorState`), and role-protected routing.

### 1. GET STARTED — Foundation, Authentication, Profiles & Assessments (Phases 1–5)
- **Authentication & RBAC:** Student self-registration, BCrypt password hashing, stateless HS256 JWT authentication, Google OAuth2 client login (`/oauth2/authorization/google`), inactive-user rejection, and `STUDENT` / `ADMIN` isolation (`ProtectedRoute` + Spring Security).
- **Student Profile & Skills (`/profile`):** Engineering branch (`10`), academic level, domain (`25`), primary technology (`80`), technical skills (`163`), team size, weekly hours, and validated profile photo upload (`JPG`/`JPEG`/`PNG`/`WEBP`, max 5 MB, UUID filenames, path-traversal guards).
- **Skill Assessments (`/assessments`):** Domain/technology diagnostic quizzes drawn from `8,150` seeded questions with weighted scoring, detailed explanations, and persistent attempt history.

### 2. PROJECTS — Discovery, Feasibility, Public-Risk Benchmark & Outcomes (Phases 6–10, 12)
- **Personalized Recommendations (`/recommendations`):** Rule-based matching across domain fit, tech fit, skill coverage, assessed proficiency, experience, and capacity, backed by a recommendation quality gate; optional AI-assisted fresh generation activates only when external AI credentials are configured.
- **ML Dataset Governance (`/admin/ml-dataset`):** Collects 10-feature snapshots in `ml_dataset`, enforces objective evaluator checks (`ADMIN` verification required; student self-verification blocked), and exports 80/20 stratified train/test splits via FastAPI.
- **Honest Production ML Gate (`/predict`, `/admin/ml-model`):** Random Forest / Gradient Boosting training (`ml-service/models/`) remains **blocked (`modelAvailable: false`) until at least `50` verified outcomes exist across both `FEASIBLE` and `NOT_FEASIBLE` classes**. Until met, no ML probability or outcome is fabricated (`VITE_HIDE_ML_TRAINING_STATUS=true` optionally hides training-pending banners for UI demos without altering logic).
- **Auxiliary Public-Data Risk Benchmark (`/predict`):** Separate experimental benchmark trained on `5,000` Mendeley enterprise IT project rows across **6 strictly overlapping pre-start features** (`complexity`, `project_type`, `team_size`, `team_avg_experience_years`, `planned_duration_months`, `planned_effort_hours`), strictly isolated from the 50-record production registry and labeled: `"Estimated from public IT-project data. Not a ProjectGuard-verified model."`

### 3. PLAN — Tech Validation, Skill Gaps, Effort, Roadmap & Learning (`/plan`, Phases 7, 13–15, 17)
- **Tech Stack Validation (`?tab=tech`):** Layer readiness (`FRONTEND`, `BACKEND`, `DATABASE`, `AI_ML`, `DEVOPS_CLOUD`), skill discrepancies, prerequisite gaps, and interactive What-If evaluator.
- **Skill Gap Analysis (`?tab=skill-gap`):** Assessed vs. unassessed skill match telemetry with realistic honest gaps.
- **Effort Estimation (`?tab=effort`):** Deterministic 7-phase effort breakdown (`T^0.85` team scaling, complexity multipliers, weekly capacity, and optimistic/pessimistic duration bands).
- **Engineering Roadmap (`?tab=roadmap`, `/roadmap`, `/projects/:id/roadmap`):** Generates 6 milestones and engineering tasks (`VARCHAR(200)` validated titles) synced to execution tracking, with task search, status/priority filters, and schedule recalculation.
- **Learning Assistant (`?tab=learning`, `/learning`):** Prioritized remediation study paths and scheduled topics synced with gap updates.

### 4. BUILD — Active Workspace, Risks, Collaboration & Change Impact (Phases 11, 16, 20)
- **Active Project Workspace (`/workspace`):** Live milestone completion, effort telemetry, latest risk posture, and quick lifecycle links (`Not available` shown when unpopulated).
- **Execution & 5D Risk Control (`/risks`):** Task CRUD, effort logging, early warnings, mitigation backlog, and 5-dimension risk scoring (`Schedule`, `Technical`, `Resource`, `Requirement`, `Quality`).
- **Team Collaboration (`/teams`):** Team creation, invite codes, member roles (`LEAD`, `DEVELOPER`, `REVIEWER`, `TESTER`), shared milestones/tasks across team members, discussions, and activity feeds.
- **Change & Impact Analysis (`/changes`):** `Before` vs. `After` requirement edits, effort/timeline/risk delta estimation, version history, student self-approval block, and approved schedule propagation.

### 5. FINISH — Traceability, Quality, Viva Defense & Readiness Report (`/finish`, Phases 18, 21–24)
- **Traceability Matrix (`?tab=traceability`, `/traceability`):** Artifact CRUD and bidirectional `Requirement -> Design -> Implementation -> Test` links, verified flags, coverage percentages, and missing/orphan detection.
- **Quality Checks & Weighted Evaluation (`?tab=quality`, `?tab=evaluation`, `/quality`):** Separates automated DB checks from substantive manual checklists; scores weighted Phase 18 + Phase 21 quality metrics while reporting unconfigured static code checks as `NOT_AVAILABLE`.
- **Technical Defense Coach (`?tab=defense`):** 15-category project-grounded Viva bank (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`), rubrics, interactive practice scoring, and attempt history.
- **Unified Readiness Report & PDF Export (`?tab=readiness`, `/readiness`):** Aggregates 9 lifecycle dimensions with staleness detection and missing-evidence guards (`INSUFFICIENT_DATA`), historical comparison, `@media print` styling, and binary PDF export.

### 6. ADMIN CONSOLE — Platform Governance (`/admin`, Phase 19)
- **Overview & Risk Center (`/admin`, `/admin/risks`):** Institution-wide telemetry, active student project risks, null-due-date-safe delay tracking, severity distribution, and filterable high-risk intervention queue.
- **ML Governance (`/admin/ml-dataset`, `/admin/ml-model`):** Record inspection, verification queue, training gate diagnostics, and model registry activation controls.
- **Platform Operations (`/admin/platform`):** Live health for backend, MySQL (`59` tables), and ML service; `ApiMonitoringFilter` latency & error stats; deployment readiness checks; backup manifests; user role/active toggles (with self-lockout protection); and `platform_audit_logs`.

---

## Architecture & Tech Stack

Verified directly against `backend/pom.xml`, `frontend/package.json`, `ml-service/requirements.txt`, `ml-service/requirements-312.txt`, and MySQL `projectguard_test`:

| Tier | Technologies & Observed Versions |
|---|---|
| **Backend** | Java **21** (`OpenJDK 21.0.12.1`), Spring Boot **3.5.16** (Web, Data JPA, Security, Validation, Actuator, OAuth2 Client), JJWT **0.12.6**, Springdoc OpenAPI UI **2.6.0**, MySQL Connector/J |
| **Frontend** | Node.js **v22.17.0**, React **19.1.0**, React Router DOM **7.18.4**, Vite **7.0.0**, Tailwind CSS **4.3.3** (`@tailwindcss/postcss`), Axios **1.20.0**, Three.js **0.187.0** (lazy-loaded on landing), Framer Motion **15.0.2** |
| **ML Service** | Python **3.14.4** (`ml-service/.venv`, `requirements.txt`: FastAPI **0.162.4**, Uvicorn **0.54.0**, scikit-learn **1.9.1**, pandas **3.1.1**, NumPy **2.5.4**, Pydantic **2.14.3**, pytest **9.2.0**) *or* Python **3.12.10** (`ml-service/.venv312`, `requirements-312.txt`: FastAPI **0.111.1**, scikit-learn **1.5.2**, pandas **2.2.3**, NumPy **1.26.4**) |
| **Database** | MySQL **8.0** (`59` Hibernate-managed/incremental tables across schema `projectguard` / test schema `projectguard_test`) |

---

## Repository Structure

```text
ProjectGuard/
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   ├── .env.example
│   ├── src/main/java/com/projectguard/
│   │   ├── config/          # SecurityConfig, WebConfig (/uploads/**), DataSeeder, ProjectCatalogSeeder
│   │   ├── controller/      # 21 REST controllers covering Phases 1–24 & Admin
│   │   ├── dto/             # Validated request/response DTOs
│   │   ├── entity/          # JPA entities & enums
│   │   ├── exception/       # GlobalExceptionHandler & ApiErrorResponse
│   │   ├── repository/      # 51 Spring Data JPA repositories
│   │   ├── security/        # JwtAuthenticationFilter, GoogleAuthenticationSuccessHandler, ApiMonitoringFilter
│   │   └── service/         # Domain services, PdfReportBuilder, MlServiceClient, AI providers
│   ├── src/main/resources/
│   │   ├── application.yml  # Main Spring Boot config
│   │   └── schema-phase*.sql# Incremental DDL scripts (phase11, phase12, 13-15, 16-19, 20-24)
│   └── src/test/java/com/projectguard/  # 49 JUnit/MockMvc/SpringBootTest files (223 tests)
├── frontend/
│   ├── package.json
│   ├── vite.config.js       # /api proxy -> VITE_BACKEND_URL (default http://localhost:8080)
│   ├── .env.development / .env.example
│   ├── src/
│   │   ├── App.jsx          # React.lazy code splitting, role guards, 37 routes/aliases
│   │   ├── components/      # Navbar, Breadcrumbs, ErrorBoundary, ProtectedRoute, landing/, ui/
│   │   ├── config/          # demoMode.js (VITE_HIDE_ML_TRAINING_STATUS)
│   │   ├── context/         # AuthContext, ActiveProjectContext
│   │   ├── pages/           # Student, Admin, Auth & Public pages
│   │   └── services/        # Axios API client & domain service modules
│   └── tests/               # 9 Node test suites (39 tests across tests/*.test.mjs)
├── ml-service/
│   ├── requirements.txt     # Python 3.14 runtime pins (.venv)
│   ├── requirements-312.txt # Python 3.12 runtime pins (.venv312)
│   ├── app/                 # FastAPI service, dataset pipeline, trainer, registry, predictor, public_risk
│   ├── models/              # Production ML model registry (empty/inactive until 50 verified rows)
│   ├── public_risk/         # Reproducible public-data training CLI (train_public_risk.py)
│   ├── public_risk_models/  # Isolated public-data RandomForest model & metrics JSON
│   └── tests/               # 38 pytest tests (test_dataset.py, test_model.py, test_public_risk.py)
├── experiments/             # Closed public dataset research notebooks, scripts, models & reports
└── docs/                    # Phase specifications, audits, verification & Stage 9 readiness reports
```

---

## Setup & Running Locally

### Prerequisites
- **Java JDK 21**, **MySQL 8.x** (`localhost:3306`), **Node.js 22+ & npm**, and **Python 3.14** (`.venv` + `requirements.txt`) or **Python 3.12** (`.venv312` + `requirements-312.txt`).

### 1. Database & Seeding
`application.yml` configures `createDatabaseIfNotExist=true` and `spring.jpa.hibernate.ddl-auto: update`, with incremental SQL references in `backend/src/main/resources/schema-phase*.sql`. On startup, `@Order`-sequenced `DataSeeder` and `ProjectCatalogSeeder` populate branches, domains, technologies, skills, assessment questions, and catalog templates idempotently.

> **Testing Safety Tip:** Point `SPRING_DATASOURCE_URL` to a dedicated test schema (e.g., `jdbc:mysql://localhost:3306/projectguard_test?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`) before running local automated suites so production/demo records remain untouched.

### 2. Environment Variables
Never commit `.env`, `.env.local`, or real secrets (`backend/.env.example` and `frontend/.env.example` provide templates).

**Backend (`backend/src/main/resources/application.yml`):**
| Variable | Purpose | Default / Notes |
|---|---|---|
| `SERVER_PORT` | Backend HTTP port | `8080` |
| `SPRING_DATASOURCE_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/projectguard?...` (override for `projectguard_test`) |
| `DB_USERNAME` / `DB_PASSWORD` | MySQL credentials | `root` / dev fallback `1234` **(must override in non-local envs)** |
| `JWT_SECRET` | HS256 signing key (`>=32` bytes enforced on startup) | Dev fallback string **(must override in non-local envs)** |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Google OAuth2 client credentials | **Required at startup** (no default in `application.yml`) |
| `APP_BASE_URL` / `APP_FRONTEND_URL` | Public backend & frontend URLs (CORS + OAuth) | `http://localhost:8080` / `http://localhost:5173` |
| `ML_SERVICE_URL` / `ML_SERVICE_TIMEOUT_SECONDS` | FastAPI ML service URL & timeout | `http://localhost:8000` / `10` |
| `AI_PROVIDER` / `AI_API_KEY` / `AI_MODEL` / `GEMINI_*` | Optional external Gemini project/learning generator | `none` / blank (`503`/unconfigured handled gracefully) |
| `APP_UPLOAD_DIR` (`app.upload.dir`) | Profile photo storage directory | `uploads` (`profile-photos/<uuid>.<ext>`) |

**Frontend (`frontend/.env.example`, `.env.development`):**
| Variable | Purpose | Default |
|---|---|---|
| `VITE_API_BASE_URL` | API base URL | `/api` (Vite dev proxy targets `VITE_BACKEND_URL` or `http://localhost:8080`) |
| `VITE_OAUTH_BASE_URL` | Optional OAuth backend origin override | Derived from `VITE_API_BASE_URL` or `http://localhost:8080` |
| `VITE_HIDE_ML_TRAINING_STATUS` | Demo-only toggle to hide `0/50` training-pending badges | `false` (`true` only in local ignored `.env.local`) |

### 3. Start the Three Services

```powershell
# 1. ML Service (port 8000)
cd ml-service
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000

# 2. Backend API (port 8080; requires GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET set)
cd backend
.\mvnw.cmd spring-boot:run

# 3. Frontend UI (port 5173)
cd frontend
npm install
npm run dev
```

Health checks: `http://localhost:8080/actuator/health`, `http://localhost:8000/health`, and `http://localhost:5173/`. Swagger UI is exposed at `http://localhost:8080/swagger-ui.html`.

---

## Running Automated Verification Suites

```powershell
# 1. Backend unit & integration tests (set SPRING_DATASOURCE_URL to test schema first!)
cd backend
.\mvnw.cmd -q test                        # 49 test files, 223 tests

# 2. Python ML tests
cd ml-service
.\.venv\Scripts\python.exe -m pytest      # 38 tests

# 3. Frontend unit & UI verification tests + production build
cd frontend
node --test tests/*.test.mjs              # 9 suites, 39 tests (npm test runs landing.test.mjs only)
npm run build
```

---

## Known Limitations & Current Readiness Notes

- **Production ML Training Gate:** Supervised feasibility models remain **inactive (`modelAvailable: false`)** until at least `50` evaluator-verified outcomes spanning both classes exist in `ml_dataset`.
- **Public-Data Risk Benchmark Accuracy:** Auxiliary Mendeley risk predictions carry `"Estimated from public IT-project data. Not a ProjectGuard-verified model."` and achieve `57.5%` test accuracy (`6.67%` high-risk recall) vs. `69.3%` majority baseline due to enterprise-to-student domain shift (`1,230–100,000h` enterprise effort vs. student capstones).
- **Live Tomcat RBAC `401` on `403`:** While unauthorized requests are properly blocked and logged as `403` in `platform_audit_logs`, Tomcat's `/error` dispatch returns HTTP `401` instead of `403` on live `/api/admin/**` denials due to missing `ERROR`-dispatch auth preservation in `SecurityConfig.java` (not observable in `MockMvc`).
- **Deployment Hardening Needed Before Production:** Override `JWT_SECRET`, `DB_PASSWORD`, `ddl-auto: validate`, `show-sql: false`, configure production CORS/URLs (`APP_FRONTEND_URL`, ML `allow_origins`), and consolidate `projectguard.ai.*` / `gemini.api.*` properties in `application.yml`.
- **Full Audit:** See [docs/stage9-final-readiness-audit.md](docs/stage9-final-readiness-audit.md) for the complete security, performance, deployment, documentation, and MCA evaluation report.
