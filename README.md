# ProjectGuard

**Intelligent Project Planning, Execution Risk Analysis & ML Feasibility Automation**  
*Comprehensive Final Year Engineering Project System*

---

## Overview

ProjectGuard is an enterprise-grade academic platform designed to evaluate, guide, track, and predict the feasibility of student capstone and engineering projects. It integrates continuous project planning, automated skill-gap analysis, five-dimensional execution risk monitoring, and supervised machine learning trained on authentic verified project outcomes.

---

## Architectural Implementation Roadmap

ProjectGuard has been developed across 12 structured, interconnected phases:

| Phase | Milestone | Focus Areas |
|:---:|---|---|
| **Phase 1** | Foundation & Architecture | Multi-tier skeleton (Spring Boot, React/Vite, FastAPI, MySQL), container & build orchestration |
| **Phase 2** | Authentication & RBAC | JWT security, User & Role entities (`ROLE_STUDENT`, `ROLE_ADMIN`), registration & password hashing |
| **Phase 3** | Student Profile & Skill Matrix | Student profile, technical skills inventory, proficiency grading (1–5), career target definition |
| **Phase 4** | Project Repository & Domain Catalog | Project schema, domains, tech stacks, complexity levels (`EASY`, `MEDIUM`, `COMPLEX`, `ADVANCED`) |
| **Phase 5** | Assessment Engine | Diagnostic skill evaluation, quiz generation, automated scoring, proficiency recalibration |
| **Phase 6** | Requirement & Feature Decomposition | Milestone planning, functional requirement breakdown, architecture modeling, scope estimation |
| **Phase 7** | Skill-Gap Analysis Engine | Multidimensional skill-gap calculation ($0.0 - 25.0$), requirement-to-skill mapping |
| **Phase 8** | Quality Gates & Recommendations | Project proposal quality scoring ($0 - 100$), personalized project recommendation algorithms |
| **Phase 9** | ML Dataset Collection & Validation | 10-feature dataset schema, range bounds, numerical validation rules, export pipelines |
| **Phase 10** | ML Model Training & Registry | Random Forest & Gradient Boosting, hyperparameter tuning, model version registry, inference API |
| **Phase 11** | Execution Tracking & Risk Analysis | Milestones, task effort logging, 5D risk scoring ($S_{\text{Schedule}}, S_{\text{Tech}}, S_{\text{Resource}}, S_{\text{Req}}, S_{\text{Quality}}$), early warnings |
| **Phase 12** | Outcome Intelligence & ML Automation | Authentic post-execution outcome collection, objective verification workflow, dataset governance, $\ge 50$ verified training gate, real-time student feasibility prediction |
| **Phase 13** | Technology Stack Validation | Compatibility scoring, framework-skill alignment, architectural layer coverage, prerequisite checking, learning curve buffers |
| **Phase 14** | Effort & Time Estimation Engine | Transparent 7-phase breakdown, Brooks' Law team capacity factor ($T^{0.85}$), optimistic/pessimistic bounds, delay factor mitigation |
| **Phase 15** | Personalized Engineering Roadmap | 6 standard milestones & granular engineering tasks integrated directly into Phase 11 execution entities, dynamic schedule recalculation |

---

## Project Structure

```
ProjectGuard/
├── backend/       # Spring Boot 3.3.4 (Java 21 LTS, Port 8080)
│   ├── src/main/java/com/projectguard/  # Controllers, Services, Entities, Repositories, DTOs
│   └── src/main/resources/             # application.properties, schema-phase12.sql
├── frontend/      # React 18 + Vite (Tailwind CSS, Lucide icons, Port 5173)
│   ├── src/pages/     # ProjectFeasibilityPredictor, MlDatasetManagement, RiskDashboard, etc.
│   └── src/services/  # API service clients with Axios & JWT interceptors
├── ml-service/    # Python 3.12 FastAPI Service (Port 8000)
│   ├── app/           # main.py, model_trainer.py, dataset_validator.py, model_registry.py
│   ├── tests/         # Pytest test suite (test_dataset.py, test_model.py)
│   ├── .venv312/      # Dedicated Python 3.12 virtual environment
│   └── requirements-312.txt # Pinned, verified dependencies
├── database/      # MySQL 8.x schema initialization & migration scripts
└── docs/          # Technical specifications, phase manuals & architecture reports
```

---

## Prerequisites

- **Java Development Kit (JDK)**: Java 21 LTS (`JAVA_HOME` configured)
- **Node.js**: Node 18+ and `npm`
- **Python**: Python 3.12 x64 (recommended for compatibility with signed scikit-learn wheels)
- **Database**: MySQL Server 8.0+
- **Git**: Git version control

---

## Quick Start & Service Execution

### 1. Database Setup (MySQL 8)

Create the database and apply the initial schema:
```sql
CREATE DATABASE projectguard CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Ensure credentials match `backend/src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/projectguard?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=1234
```
For Phase 12 schema updates, apply `backend/src/main/resources/schema-phase12.sql`.
For Phases 13–15 schema updates, apply `backend/src/main/resources/schema-phases13-15.sql`.

---

### 2. Python ML Microservice (Port 8000)

Use the dedicated Python 3.12 virtual environment to avoid Windows Application Control / Smart App Control conflicts:

```powershell
cd ml-service

# Setup virtual environment if not already present
py -3.12 -m venv .venv312
.\.venv312\Scripts\Activate.ps1

# Install stable pinned dependencies
pip install -r requirements-312.txt

# Run pytest validation (20/20 tests)
pytest tests -v

# Launch the FastAPI microservice
uvicorn app.main:app --reload --port 8000
```

---

### 3. Backend REST API (Port 8080)

```powershell
cd backend

# Execute test suite (132 tests passing)
.\mvnw.cmd test

# Run Spring Boot application
.\mvnw.cmd spring-boot:run
```

---

### 4. Frontend Web Application (Port 5173)

```powershell
cd frontend

# Install dependencies
npm install

# Run Vite dev server
npm run dev

# Or build for production
npm run build
```

---

## Service Endpoints & Health Checks

| Service | Port | Health / Swagger URL | Purpose |
|---|:---:|---|---|
| **Frontend** | `5173` | [http://localhost:5173](http://localhost:5173) | Single-page student & admin dashboard |
| **Backend API** | `8080` | [http://localhost:8080/api/health](http://localhost:8080/api/health) | Core business logic & persistence |
| **Backend Actuator** | `8080` | [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) | System telemetry & uptime |
| **ML Microservice** | `8000` | [http://localhost:8000/health](http://localhost:8000/health) | Machine learning validation & inference |
| **ML Docs (OpenAPI)** | `8000` | [http://localhost:8000/docs](http://localhost:8000/docs) | Interactive Swagger UI for ML endpoints |

---

## Phase 12 Highlights: Outcome Intelligence & Feasibility Automation

1. **Authentic Outcome Collection**: Captures post-execution actual effort, calendar timeline variance, requirements achieved, features completed, and technical blockers while permanently preserving original initial project feature snapshots.
2. **Objective Verification Workflow**: Faculty evaluators audit student submissions using an automated objective evaluation checklist (assessing completion percentage, effort ratios, timeline variance, and non-abandonment).
3. **Strict RBAC & Audit Trail**: Students cannot self-verify; verification is restricted to `ROLE_ADMIN` with mandatory rejection reasons and timestamped auditor identities.
4. **Data Governance & Training Gate**: Model training requires a minimum of **50 verified authentic records** across both `FEASIBLE` and `NOT_FEASIBLE` classes. When unfulfilled, the governance dashboard and prediction engine transparently report `MODEL_TRAINING_PENDING` with heuristic guidance.
5. **Real-Time Student Feasibility Prediction**: Evaluates proposed projects against the student's live profile and Phase 7 skill gaps, generating explainable positive factors, risk signals, and actionable mitigation advice.

---

## Phases 13–15 Highlights: Tech Stack Validation, Effort Estimation & Personalized Roadmap

1. **Phase 13 (Technology Stack Validation)**: Evaluates selected frameworks against student assessment scores and profile competencies. Classifies each technology (`SUITABLE`, `SUITABLE_WITH_IMPROVEMENT`, `NOT_RECOMMENDED`), detects missing prerequisites, audits architectural layer completeness (Frontend, Backend, Database, AI/ML, DevOps), and computes realistic learning curve buffers ($H_{\text{learning}}$).
2. **Phase 14 (Effort & Time Estimation Engine)**: Transparent, algorithmic estimation based on requirements count, feature count, complexity multipliers ($M_{\text{complexity}}$), Phase 13 learning hours, and Brooks' Law team capacity factor ($T^{0.85}$). Generates an explainable 7-phase software engineering lifecycle distribution, optimistic/pessimistic bounds, and identified delay factor mitigations.
3. **Phase 15 (Personalized Engineering Roadmap & Execution)**: Automatically generates **6 standard engineering milestones** and granular tasks directly inside Phase 11's `project_milestones` and `project_tasks` tables. Includes direct task status updating (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`, `BLOCKED`), blocker reporting, effort logging, and a dynamic schedule recalculation engine that shifts downstream deadlines when delays occur.
4. **Direct Phase 11 Integration**: Tasks generated by Phase 15 immediately feed Phase 11's 5D risk analyzer ($S_{\text{Schedule}}, S_{\text{Technical}}, S_{\text{Resource}}, S_{\text{Requirement}}, S_{\text{Quality}}$) and Early Warning alert triggers.

---

## Documentation

Detailed architectural specifications and guides are located in `docs/`:
- [docs/phases-13-to-15-tech-validation-effort-estimation-roadmap.md](docs/phases-13-to-15-tech-validation-effort-estimation-roadmap.md): Comprehensive specification for Phases 13, 14, and 15.
- [docs/phase-12-outcome-intelligence-and-ml-automation.md](docs/phase-12-outcome-intelligence-and-ml-automation.md): Comprehensive Phase 12 specification.
- [docs/phase-11-intelligent-risk-analysis.md](docs/phase-11-intelligent-risk-analysis.md): Phase 11 execution risk scoring & early warning system.
- [docs/phase-10-ml-model-development.md](docs/phase-10-ml-model-development.md): Phase 10 dual-classifier training, evaluation, and registry.
- [docs/phase-9-ml-dataset-pipeline.md](docs/phase-9-ml-dataset-pipeline.md): Phase 9 10-feature schema, validation rules, and bounds.
- [docs/development.md](docs/development.md): Development environment configuration.
