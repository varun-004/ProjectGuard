# ProjectGuard

**Intelligent Academic Project Planning, Feasibility Governance, Execution Tracking & Readiness Evaluation Platform**

ProjectGuard is a full-stack engineering project lifecycle platform built for students, mentors, and administrators. Developed across **24 integrated phases**, it guides capstone and final-year engineering teams from initial skill diagnostics and personalized project selection through architecture validation, effort estimation, roadmap scheduling, execution & risk monitoring, team collaboration, traceability, quality evaluation, technical viva preparation, and final readiness PDF reporting.

---

## Key Features by Lifecycle Stage

### 1. Foundation, Authentication & Profiles (Phases 1–5)
- **Authentication & RBAC:** Student self-registration, BCrypt password hashing, stateless JWT authentication, Google OAuth2 integration, and `STUDENT` / `ADMIN` role-based access control.
- **Student Profile & Competencies:** Engineering branch, academic level, domain, and primary technology selection, preferred team size, weekly time availability, profile photo upload, and technical skill inventory.
- **Skill Assessments:** Domain/technology diagnostic quizzes with weighted scoring, detailed explanations, and persistent attempt history.

### 2. Project Discovery, Skill Gaps & Recommendations (Phases 6–8)
- **Rule-Based Matching Engine:** Scores catalog projects across domain fit, technology fit, skill coverage, assessed proficiency mastery, experience/interests, and time/team constraints.
- **Skill Gap Analysis:** Highlights missing skills, unassessed skills, and actionable gap remediation items for each recommended project.
- **Recommendation Quality Gate:** Evaluates real-world problem framing and candidate suitability before presenting recommendations; optional AI-assisted fresh generation runs only when configured and passes the same quality gate.

### 3. Dataset Governance & Honest ML Feasibility (Phases 9, 10 & 12)
- **10-Feature ML Dataset Pipeline (`ml_dataset`):** Collects structured student-project telemetry (`student_skill_level`, `skill_gap`, `project_complexity`, `team_size`, `available_hours_per_week`, `technology_familiarity`, `number_of_requirements`, `number_of_features`, `previous_experience`, `estimated_effort`) and exports validated 80/20 stratified train/test splits via Python FastAPI.
- **Outcome Intelligence & Evaluator Verification:** Students submit post-execution completion evidence; authorized `ADMIN` evaluators inspect objective policy checks and approve (`VALIDATED`) or reject (`REJECTED`) submissions (self-verification by students is blocked).
- **Strict ML Training Gate:** Model training (Random Forest & Gradient Boosting selection by F1-weighted score) remains **blocked** until at least **50 verified records** covering both `FEASIBLE` and `NOT_FEASIBLE` outcome classes exist. Until trained, predictions are never fabricated—endpoints honestly report pending status while displaying real baseline features.

### 4. Engineering Planning, Execution & Risk Control (Phases 11, 13–15)
- **Technology Stack Validation:** Checks framework-to-skill readiness, architectural layer coverage (`FRONTEND`, `BACKEND`, `DATABASE`, `AI_ML`, `DEVOPS_CLOUD`), missing prerequisites, and learning buffers.
- **Effort & Duration Estimation:** Deterministic 7-phase lifecycle effort breakdown factoring complexity multipliers, team capacity ($T^{0.85}$), weekly availability, optimistic/pessimistic ranges, and delay mitigations.
- **Personalized Engineering Roadmap:** Generates 6 milestones and granular engineering tasks mapped directly into execution tables, supporting task progress tracking, effort logging, and schedule recalculation.
- **5-Dimensional Execution Risk Analysis:** Continuously scores `Schedule`, `Technical`, `Resource`, `Requirement`, and `Quality` risk alongside early warnings and corrective mitigations.

### 5. Collaboration, Learning, Quality & Platform Administration (Phases 16–19)
- **Team Collaboration:** Project team creation, invite codes, member roles (`LEAD`, `DEVELOPER`, `REVIEWER`, `TESTER`), milestone/task assignment, shared discussions, and team activity logs.
- **Intelligent Learning Assistant:** Generates prioritized study paths, learning resources, and scheduled milestones from student skill gaps and tech validation gaps, adapting cleanly as progress and scores update (uses rule-based analysis unless an external AI provider is configured).
- **Quality & Defense Preparation Audit:** Separates live database `AUTOMATED` checks from `MANUAL` inspection checklists, final-year report guidance, presentation outlines, and Viva questions.
- **Platform Administration:** Service health dashboard (`backend`, `MySQL`, Python ML service), API request latency/error metrics (`ApiMonitoringFilter`), environment validation, deployment readiness checks, non-destructive table-count backup manifests, audit logs, and user role/active administration with self-lockout protection.

### 6. Change Impact, Traceability, Quality Scoring, Defense Coach & Final Report (Phases 20–24)
- **Change & Impact Analysis:** Compares `Before` vs. `After` requirement edits, quantifies complexity/effort/timeline/risk impact, preserves requirement version history, blocks student self-approval, and propagates approved changes to execution tasks, effort estimates, and schedules.
- **Requirement–Design–Implementation Traceability:** Bidirectional artifact registry and links (`Requirement -> Design -> Implementation -> Test`), link verification toggles, real coverage calculations, and orphan/gap detection (unimplemented requirements, untested components, unmapped tests).
- **Weighted Project Quality Evaluation:** Combines Phase 18 checks and Phase 21 traceability using admin-configurable weights and historical score deltas; unconfigured static source-code analysis reports `NOT_AVAILABLE` honestly.
- **Technical Defense Coach:** 15-category project-grounded Viva question bank (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`) with key-point rubrics, suggested answers, interactive practice scoring, and attempt history.
- **Unified Project Readiness Report & PDF Export:** Aggregates 9 lifecycle dimensions with staleness detection (e.g., invalidating prior tech validations after approved scope changes) and missing-evidence guards (`INSUFFICIENT_DATA`), producing `PROJECT_READY`, `PROJECT_READY_WITH_IMPROVEMENTS`, `NOT_READY`, or `INSUFFICIENT_DATA` verdicts alongside historical comparison and binary PDF export.

---

## Architecture & Tech Stack

Derived directly from `backend/pom.xml`, `frontend/package.json`, and `ml-service/requirements.txt`:

| Tier | Technologies & Versions |
|---|---|
| **Backend** | Java **21**, Spring Boot **3.5.16** (Web, Data JPA, Security, Validation, Actuator, OAuth2 Client), JJWT **0.12.6**, Springdoc OpenAPI UI **2.6.0**, MySQL Connector/J |
| **Frontend** | React **19.1.0**, React Router DOM **7.18.4**, Vite **7.0.0**, Tailwind CSS **4.3.3** (`@tailwindcss/postcss`), Axios **1.20.0** |
| **ML Service** | Python **3.12**, FastAPI **0.162.4**, Uvicorn **0.54.0**, scikit-learn **1.9.1**, pandas **3.1.1**, NumPy **2.5.4**, Pydantic **2.14.3**, pytest **9.2.0** |
| **Database** | MySQL **8** (schema `projectguard`) |

---

## Repository Structure

```text
ProjectGuard/
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   ├── .env.example
│   ├── src/main/java/com/projectguard/
│   │   ├── config/          # Security, CORS, data seeding, WebConfig
│   │   ├── controller/      # REST controllers across Phases 1–24
│   │   ├── dto/             # Request/response DTOs
│   │   ├── entity/          # JPA entities & enums
│   │   ├── exception/       # GlobalExceptionHandler & custom exceptions
│   │   ├── repository/      # Spring Data JPA repositories
│   │   ├── security/        # JWT filter, OAuth2 handler, ApiMonitoringFilter
│   │   └── service/         # Domain services, PdfReportBuilder, ML client
│   ├── src/main/resources/
│   │   ├── application.yml  # Main Spring Boot configuration
│   │   └── schema-phase*.sql# Phase 11–24 incremental DDL scripts
│   └── src/test/java/com/projectguard/  # Unit, integration & phase test suites
├── frontend/
│   ├── package.json
│   ├── .env.development
│   ├── index.html
│   └── src/
│       ├── components/      # Navbar, ProtectedRoute, UI helpers
│       ├── context/         # AuthContext (JWT & role state)
│       ├── pages/           # Student & Admin views across Phases 1–24
│       └── services/        # Axios API service modules
├── ml-service/
│   ├── requirements.txt / requirements-312.txt
│   ├── app/                 # FastAPI app, dataset pipeline, trainer, predictor, registry
│   ├── data/                # Exported ML dataset & split CSV artifacts
│   └── tests/               # pytest suite (test_dataset.py, test_model.py)
├── database/
│   ├── 01-init-schema.sql   # Database creation & initial reference data
│   └── 02-ml-dataset.sql    # Phase 9 ml_dataset schema
└── docs/                    # Phase implementation guides & integration reports
```

---

## 24-Phase Architecture Overview

All 24 phases are documented in `docs/` and verified by backend tests (`backend/src/test/java/com/projectguard/`):

1. **Phase 1:** Project Setup & Multi-Tier Foundation
2. **Phase 2:** Database & JPA Entity Layer
3. **Phase 3:** JWT Authentication & Registration
4. **Phase 4:** RBAC Authorization & Multi-User Ownership Isolation
5. **Phase 5:** Student Dashboard, Profile, Skills & Diagnostic Assessments
6. **Phase 6:** Personalized Project Recommendations Engine (`Phase6RecommendationEndToEndTest`)
7. **Phase 7:** Multidimensional Skill Gap Analysis
8. **Phase 8:** Recommendation Quality Gate (`ProjectQualityGateServiceTest`)
9. **Phase 9:** ML Dataset Pipeline & Governance (`MlDatasetServiceTest`, `MlDatasetControllerTest`)
10. **Phase 10:** ML Model Training, Registry & Inference (`MlModelServiceTest`, `MlModelControllerTest`)
11. **Phase 11:** Project Execution & 5-Dimensional Risk Analysis (`Phase11SecurityAndRiskAuditTest`, `ProjectRiskControllerTest`, `ProjectExecutionControllerTest`)
12. **Phase 12:** Outcome Intelligence & Profile-Based Feasibility (`Phase12OutcomeAndPredictionTest`)
13. **Phase 13:** Technology Stack Validation (`Phase13To15IntegratedMilestoneTest`)
14. **Phase 14:** Transparent Effort & Time Estimation (`Phase13To15IntegratedMilestoneTest`)
15. **Phase 15:** Personalized Engineering Roadmap (`Phase13To15IntegratedMilestoneTest`)
16. **Phase 16:** Team Collaboration & Discussions (`Phase16To19IntegrationTest`)
17. **Phase 17:** Intelligent Learning Assistant (`Phase16To19IntegrationTest`)
18. **Phase 18:** Project Quality & Defense Preparation Audit (`Phase16To19IntegrationTest`)
19. **Phase 19:** Production Readiness & Platform Administration (`Phase16To19IntegrationTest`)
20. **Phase 20:** Project Change & Impact Analysis (`Phase20ChangeImpactTest`)
21. **Phase 21:** Requirement–Design–Implementation Traceability (`Phase21TraceabilityTest`)
22. **Phase 22:** Weighted Project Quality Evaluation (`Phase22QualityEvaluationTest`)
23. **Phase 23:** Technical Defense Coach & Viva Practice (`Phase23TechnicalDefenseTest`)
24. **Phase 24:** Unified Project Readiness Report & PDF Export (`Phase24ReadinessReportTest`)

---

## Setup & Running Locally

### Prerequisites
- **Java JDK 21**
- **MySQL 8.x** running on `localhost:3306`
- **Node.js & npm** (for Vite 7 + React 19 frontend)
- **Python 3.12** (recommended inside `ml-service/.venv312`)

### 1. Database Initialization & Schema Order
Execute SQL scripts in lifecycle order against MySQL 8:
1. `database/01-init-schema.sql` — creates the `projectguard` database and inserts initial branches/domains.
2. `database/02-ml-dataset.sql` — creates `ml_dataset`.
3. Backend phase DDL scripts (`backend/src/main/resources/`):
   - `schema-phase11.sql`
   - `schema-phase12.sql`
   - `schema-phases13-15.sql`
   - `schema-phases16-19.sql`
   - `schema-phases20-24.sql`
4. Backend configuration (`backend/src/main/resources/application.yml`) runs with `spring.jpa.hibernate.ddl-auto: update` and seeds reference branch, domain, skill, technology, quiz, and catalog data via `DataSeeder` and `ProjectCatalogSeeder`.

### 2. Environment Variables (`backend/src/main/resources/application.yml`)
Never hardcode or commit real secrets. Set environment variables for your shell session:

| Variable | Purpose | Default / Example |
|---|---|---|
| `DB_USERNAME` | MySQL username | `root` |
| `DB_PASSWORD` | MySQL password | `<your_mysql_password>` |
| `JWT_SECRET` | HMAC secret for signing JWTs | Override in production |
| `ML_SERVICE_URL` | FastAPI ML base URL | `http://localhost:8000` |
| `APP_BASE_URL` | Backend base URL | `http://localhost:8080` |
| `APP_FRONTEND_URL` | Frontend base URL | `http://localhost:5173` |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Optional Google OAuth2 credentials | Test placeholders locally |
| `GEMINI_API_KEY` / `AI_PROVIDER` / `AI_API_KEY` | Optional external LLM configuration | Unconfigured (`none` / blank) |

Frontend configuration lives in `frontend/.env.development` (`VITE_API_BASE_URL=/api`, proxied to `http://localhost:8080` by `frontend/vite.config.js`). You can optionally set `VITE_OAUTH_BASE_URL` (defaults to `http://localhost:8080`, or derives from a full `VITE_API_BASE_URL`) so Google OAuth sign-in redirects to the configured backend URL rather than a hard-coded port.

### 3. Start the Three Services

**ML Service (FastAPI on port `8000`):**
```powershell
cd ml-service
.\.venv312\Scripts\python.exe -m pip install -r requirements.txt
.\.venv312\Scripts\python.exe -m uvicorn app.main:app --port 8000
```

**Backend API (Spring Boot on port `8080`):**
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**Frontend UI (Vite on port `5173`):**
```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173/login`. Interactive Swagger UI is also exposed by `springdoc-openapi` at `http://localhost:8080/swagger-ui.html`.

---

## REST API Overview

| Module | Base Path(s) |
|---|---|
| Authentication | `/api/auth/**`, `/oauth2/**` |
| Student Profile, Metadata & Assessments | `/api/students/**`, `/api/assessments/**` |
| Recommendations & AI Generation | `/api/recommendations/**` |
| ML Dataset Governance & Model Inference | `/api/ml-dataset/**`, `/api/ml-model/**` |
| Execution, Tech Validation, Effort, Roadmap & Risks | `/api/projects/{projectId}/**`, `/api/milestones/**`, `/api/tasks/**`, `/api/risks/**`, `/api/early-warnings/**`, `/api/mitigation-actions/**` |
| Team Collaboration & Learning Assistant | `/api/teams/**`, `/api/learning-assistant/**` |
| Quality Audit, Evaluation & Defense Viva | `/api/projects/{projectId}/quality-audit`, `/api/quality-checks/**`, `/api/projects/{projectId}/quality-evaluation/**`, `/api/quality-evaluation/config`, `/api/projects/{projectId}/defense-prep/**`, `/api/viva-questions/**` |
| Change Impact, Traceability & Readiness Report | `/api/changes/**`, `/api/projects/{projectId}/changes/**`, `/api/traceability/**`, `/api/projects/{projectId}/traceability/**`, `/api/readiness-reports/**`, `/api/projects/{projectId}/readiness-reports/**` |
| Platform & Admin Governance (`ADMIN` role) | `/api/admin/**` (`/stats`, `/risks/**`, `/platform`, `/deployment-checks`, `/database-backup`, `/audit-logs`, `/users/**`) |

---

## Running Automated Verification Suites

```powershell
# 1. Backend unit & integration suite
cd backend; .\mvnw.cmd test

# 2. ML service dataset & model suite
cd ml-service; .\.venv312\Scripts\python.exe -m pytest -v

# 3. Frontend production bundle
cd frontend; npm run build
```

---

## Limitations & Truthfulness Guarantees

- **ML Model Training Gate:** Supervised feasibility models remain **untrained and inactive** (`modelAvailable: false`) until the platform accumulates at least **50 verified real-world outcomes** spanning both `FEASIBLE` and `NOT_FEASIBLE` classes. Until then, no probability or outcome class is fabricated.
- **Static Code Quality Checks:** No external static analysis tool is bundled; automated code-quality metrics honestly report `NOT_AVAILABLE` unless peer review evidence is recorded.
- **External AI Generation:** External LLM idea generation and learning/defense enhancements require configuring valid provider credentials via environment variables; otherwise rule-based domain engines handle synthesis and recommendations transparently.
