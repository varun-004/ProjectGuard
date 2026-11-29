<<<<<<< HEAD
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
=======
# 🛡️ ProjectGuard
### Intelligent Project Planning, Feasibility Prediction & Risk Analysis Platform

ProjectGuard is an intelligent, full-stack web application designed to help engineering students select, plan, execute, and monitor their final-year projects.
>>>>>>> origin/main

The platform evaluates students' technical skills, engineering branch, technology familiarity, and assessment performance to recommend suitable real-world projects. It also provides project feasibility analysis, skill-gap identification, execution tracking, risk assessment, and early warnings to help students complete projects successfully.

ProjectGuard combines **Java Full Stack Development, Machine Learning, and Data-Driven Project Management** into a unified platform.

---

## 🎯 Problem Statement

Engineering students often face difficulties when selecting and executing final-year projects.

Common challenges include:

- Selecting projects beyond their current technical capabilities.
- Identifying missing technical skills before starting development.
- Estimating whether a project can be completed within the available timeline.
- Managing project milestones, tasks, and deadlines.
- Identifying project risks before they become critical.
- Tracking actual effort against estimated effort.
- Finding appropriate corrective actions when project execution falls behind.

ProjectGuard addresses these challenges through personalized project recommendations, feasibility analysis, project execution tracking, and explainable risk assessment.

---

## 💡 Key Features

### 1. Authentication & User Management
- User registration and login.
- JWT-based authentication.
- Google OAuth integration.
- BCrypt password encryption.
- Role-Based Access Control (RBAC).
- Student and Admin access management.

### 2. Student Profile & Skill Management
- Engineering branch selection.
- Technical skills and proficiency management.
- Technology familiarity tracking.
- Student project preferences.
- Personalized student profiles.

### 3. Assessment & Skill Evaluation
- Technical skill assessments.
- Assessment score tracking.
- Proficiency-level evaluation.
- Skill-gap identification.
- Updated student skill information based on assessment results.

### 4. Intelligent Project Recommendations
Personalized project recommendations based on four primary inputs:

1. Engineering branch.
2. Technologies.
3. Skills and proficiency levels.
4. Assessment and quiz scores.

Features include:
- Curated project catalog.
- Personalized project matching.
- Project suitability scoring.
- Required technology and skill identification.
- Student skill-gap analysis.
- Project feasibility and suitability information.
- AI-assisted project idea generation when the configured AI provider is available.
- Validation of generated project ideas.

Recommendations focus on innovative, real-world problem-solving projects rather than generic CRUD applications.

### 5. Project Feasibility Prediction — Phase 10

ProjectGuard includes a supervised Machine Learning feasibility prediction pipeline.

The prediction architecture uses 10 input features:

1. Student Skill Level.
2. Skill Gap.
3. Project Complexity.
4. Team Size.
5. Available Hours Per Week.
6. Technology Familiarity.
7. Number of Requirements.
8. Number of Features.
9. Previous Experience.
10. Estimated Effort.

**Implemented ML components:**
- Random Forest Classifier.
- Gradient Boosting Classifier.
- Dataset preparation and validation.
- Model evaluation and comparison.
- Model version management.
- Model registration and activation.
- FastAPI prediction endpoints.
- Spring Boot integration.
- Frontend feasibility predictor.

**Current ML status:**

The supervised feasibility prediction pipeline is implemented, but the production model has not yet been trained and activated. Training requires at least 50 authentic, verified project outcome records, including both FEASIBLE and NOT_FEASIBLE classes.

ProjectGuard does not fabricate ML predictions when an active trained model is unavailable.

### 6. ML Dataset Collection & Validation — Phase 9

The dataset pipeline collects project and student information for future supervised model training.

Features include:
- Ten-feature dataset collection.
- Project outcome tracking.
- Outcome verification workflow.
- Dataset validation.
- Training-ready record filtering.
- Dataset statistics.
- Provenance tracking.
- Prevention of unverified records from entering the training dataset.

Only validated records with authentic project outcome labels are eligible for training.

### 7. Intelligent Project Risk Analysis — Phase 11

ProjectGuard includes an explainable, rule-based project risk analysis and early warning system.

**Five risk dimensions:**

| Risk Category | Weight |
|---|---:|
| Schedule Risk | 30% |
| Technical Risk | 25% |
| Resource Risk | 15% |
| Requirement Risk | 15% |
| Quality Risk | 15% |

**Risk severity levels:**
- LOW: 0–24.9
- MEDIUM: 25–49.9
- HIGH: 50–74.9
- CRITICAL: 75–100

**Project execution tracking:**
- Milestone creation and tracking.
- Task management.
- Task priorities and status updates.
- Blocker identification.
- Actual effort logging.
- Planned versus actual effort comparison.
- Project completion percentage.
- Project timeline generation.

**Early Warning System:**

The system detects potential problems such as:
- Imminent milestone delays.
- Technical skill gaps.
- Effort overruns.
- Blocked tasks.
- Project capacity deficits.
- Overdue tasks.

**Corrective Mitigation:**
- Risk-specific mitigation recommendations.
- Priority-based corrective actions.
- Estimated effort and expected benefits.
- Mitigation status tracking.
- Warning acknowledgement and resolution.

The Phase 11 risk engine is rule-based and explainable. It does not misrepresent the Phase 10 feasibility classifier as a project-delay prediction model.

### 8. Admin Dashboard
- Institution-wide project risk overview.
- High-risk project monitoring.
- Risk severity distribution.
- Project assessment overview.
- Administrative monitoring and management.

---

## 🏗️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React.js, Vite |
| Styling | Tailwind CSS |
| Backend | Java 21, Spring Boot 3.5.x |
| Database | MySQL 8 |
| Machine Learning | Python, Scikit-learn |
| ML API | FastAPI |
| Authentication | Spring Security, JWT, Google OAuth |
| Password Security | BCrypt |
| API Testing | Postman |
| API Documentation | Swagger / OpenAPI |
| Version Control | Git, GitHub |
| Development Tools | VS Code, IntelliJ IDEA, MySQL Workbench |

---

## 🏛️ System Architecture

```text
                 STUDENT / ADMIN
                        |
                        v
              React + Vite Frontend
                   Port 5173
                        |
                        v
              Spring Boot Backend
                   Port 8080
                        |
             +----------+----------+
             |                     |
             v                     v
         MySQL 8             Python FastAPI
         Port 3306              Port 8000
                                   |
                                   v
                          Scikit-learn Models
                         Random Forest / GB
```

**Architecture responsibilities:**

- React: User interface and interaction.
- Spring Boot: Business logic, authentication, authorization, and REST APIs.
- MySQL: Persistent application and project data.
- FastAPI: Machine Learning dataset and prediction services.
- Scikit-learn: Model training, evaluation, and prediction.

---

## 📂 Project Structure

```text
ProjectGuard/
<<<<<<< HEAD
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
=======
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   └── ...
│   └── package.json
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   └── pom.xml
│
├── ml-service/
│   ├── app/
│   ├── models/
│   ├── tests/
│   └── ...
│
├── database/
│
├── docs/
│   ├── phase-9-ml-dataset-pipeline.md
│   ├── phase-10-ml-model-development.md
│   └── phase-11-intelligent-risk-analysis.md
│
└── README.md
```

---

## ⚙️ Installation & Setup

### Prerequisites

Install the following:

- Node.js and npm
- Java 21
- Maven
- MySQL 8
- Python 3
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/varun-004/ProjectGuard.git

cd ProjectGuard
```

### 2. Configure MySQL

Create the application database:

```sql
CREATE DATABASE projectguard;
```

Configure the database connection in the backend application configuration.

Set the required credentials and external service configuration using your local environment settings.

### 3. Start the Backend

```powershell
cd backend

.\mvnw.cmd spring-boot:run
>>>>>>> origin/main
```
For Phase 12 schema updates, apply `backend/src/main/resources/schema-phase12.sql`.
For Phases 13–15 schema updates, apply `backend/src/main/resources/schema-phases13-15.sql`.

<<<<<<< HEAD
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
=======
Backend:

```text
http://localhost:8080
```

### 4. Start the Frontend

Open another terminal:

```bash
cd frontend

npm install

npm run dev
```

Frontend:

```text
http://localhost:5173
```

### 5. Start the Machine Learning Service

Configure the Python environment and install the dependencies specified by the ML service.

Start the FastAPI application using the project's configured entry point.

ML service:

```text
http://localhost:8000
```

Refer to the ML service configuration and Phase 9/10 documentation for dataset and model setup.

---

## 🔌 Major Backend API Modules

| Module | Responsibility |
|---|---|
| Authentication | Registration, login, JWT and OAuth |
| Student | Student profile and skills |
| Assessments | Technical assessments and scores |
| Recommendations | Personalized project recommendations |
| ML Dataset | Dataset registration and validation |
| ML Model | Model status, training, metrics and prediction |
| Project Execution | Milestones, tasks and effort logs |
| Project Risk | Risk assessment, warnings and mitigation |
| Admin Risk | Institution-wide risk overview |

The backend exposes REST APIs for frontend integration.

Swagger/OpenAPI documentation is available through the configured Spring Boot API documentation endpoint.

---

## 🧪 Testing

The project includes:

- Spring Boot backend unit and integration tests.
- Python ML dataset and model tests.
- Frontend production build verification.
- Authentication and authorization testing.
- Project ownership and access-control testing.
- Risk scoring and early warning tests.

**Reported verification results from the Phase 11 development audit:**

| Component | Reported Result |
|---|---:|
| Backend tests | 102 passed |
| Python ML tests | 20 passed in the earlier Phase 10 run |
| Frontend production build | 120 modules transformed |

Note: The Python test suite had an execution failure during the subsequent Phase 11 final audit. Its final successful rerun is still to be confirmed.

---

## 🔒 Security

- JWT-based authentication.
- BCrypt password hashing.
- Role-Based Access Control.
- Google OAuth authentication.
- Backend authorization and project ownership checks.
- User-specific project data isolation.
- Validated dataset access and outcome verification.

---

## 🚧 Current Development Status

| Phase | Description | Status |
|---|---|---|
| Phase 1 | Project Setup | Completed |
| Phase 2 | Database & JPA Layer | Completed |
| Phase 3 | Authentication & OAuth | Completed |
| Phase 4 | Student Profile & Skills | Implemented |
| Phase 5 | Assessments & Skill Evaluation | Implemented |
| Phase 6 | Personalized Project Recommendations | Implemented |
| Phase 7 | Skill Gap Analysis | Implemented |
| Phase 8 | Project Quality Gate | Implemented |
| Phase 9 | ML Dataset Collection & Validation | Implemented |
| Phase 10 | ML Model Development & Integration | Implemented; production training pending authentic data |
| Phase 11 | Intelligent Project Risk Analysis | Implemented; integration validation ongoing |

### Current Priorities

- Collect authentic and verified student project outcome data.
- Train and evaluate the supervised feasibility model.
- Activate and validate the production ML model.
- Complete multi-user feasibility prediction testing.
- Complete end-to-end Phase 11 verification.
- Improve project-specific risk dashboard behavior.
- Continue integration and regression testing.

---

## 🔮 Future Enhancements

- Reliable ML-based feasibility prediction using verified project outcomes.
- Improved project outcome analytics.
- More advanced project risk forecasting after sufficient validated data is available.
- Enhanced project progress visualization.
- Improved AI-assisted project guidance.
- Expanded project datasets across engineering branches.

---

## 👨‍💻 Developer

**Varun G A**

MCA Student | Full Stack Developer | Machine Learning Enthusiast

GitHub: https://github.com/varun-004

Project Repository: https://github.com/varun-004/ProjectGuard

---

## 📜 License

Add the appropriate license information here if a license has been selected for this repository.

---

**ProjectGuard — Plan Smarter. Build Better. Deliver Successfully.**
>>>>>>> origin/main
