# 🛡️ ProjectGuard
### Intelligent Project Planning, Feasibility Prediction & Risk Analysis Platform

ProjectGuard is an intelligent, full-stack web application designed to help engineering students select, plan, execute, and monitor their final-year projects.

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
```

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
