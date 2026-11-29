# ProjectGuard — Phases 13, 14 & 15: Integrated Engineering Roadmap, Estimation & Technology Stack Validation

## 1. Executive Summary

Phases 13, 14, and 15 form an integrated development milestone within ProjectGuard, bridging early-stage student capabilities and project recommendations (Phases 1–8) with real-world project execution, risk monitoring, and early warning intelligence (Phase 11):

```
Student Profile + Assessments (Phases 4 & 7) 
  ↳ Project Recommendation Dossier (Phase 8)
    ↳ Phase 13: Technology Stack Validation
      ↳ Phase 14: Effort & Time Estimation
        ↳ Phase 15: Personalized Engineering Roadmap
          ↳ Phase 11: Real Milestones, Tasks & Effort Logs
            ↳ Phase 11: 5D Risk Engine (Schedule, Tech, Resource, Reqs, Quality)
              ↳ Phase 12: Outcome Submission & Verification
```

### Core Tenets Preserved
1. **Reuse Invariant (Zero Redundant Tables/Services)**: Phase 15 does not create an isolated task tracking table. It dynamically instantiates genuine `ProjectMilestone` and `ProjectTask` records within Phase 11's database tables. Every task status update, blocker report, or logged effort directly feeds Phase 11's five-dimensional risk analyzer ($S_{\text{Schedule}}, S_{\text{Technical}}, S_{\text{Resource}}, S_{\text{Requirement}}, S_{\text{Quality}}$).
2. **Estimation Engine Separation**: Phase 14 operates via an algorithmic, configurable estimation engine reflecting project requirements, architectural complexity, learning curve buffers ($H_{\text{learning}}$), and Brooks' Law team capacity. It is strictly kept distinct from the Phase 10 supervised binary feasibility machine learning classifier.
3. **Multi-User Security & Authorization**: Strict multi-tenant isolation via Spring Security JWT and ownership validation: students can only validate, estimate, generate, or alter roadmaps for projects owned by their authenticated profile (`AccessDeniedException` on cross-student access).
4. **Authentic Data Only**: No fake predictions, fabricated dataset records, or hardcoded mock responses. All scores, hours, dates, and milestones are computed from authentic inputs and persisted in MySQL.

---

## 2. Phase 13: Technology Stack Validation Architecture

### 2.1 Problem Formulation
Students frequently select technology stacks based on hype rather than project requirements, architectural prerequisites, or personal competency. Phase 13 evaluates a project's proposed technology stack against four dimensions:
1. **Project Domain & Complexity**: Appropriate technology pairing for the domain (e.g., Python/PyTorch for AI/ML; React/Vue/Angular for Web; Kotlin/Flutter for Mobile).
2. **Student Proficiency & Assessment Alignment**: Matches selected technologies against student profile skills and actual assessment scores ($0.0 - 100.0\%$).
3. **Architectural Layer Completeness**: Verifies whether the stack covers necessary system tiers: `Frontend`, `Backend`, `Database`, `AI/ML` (if AI domain), and `DevOps/Cloud`.
4. **Known Technology Conflicts & Missing Prerequisites**: Detects anti-patterns (e.g., Django paired with Next.js without clarifying API boundaries; React without Node/npm; ORM without database engine).

### 2.2 Suitability Classification Model
Technologies are classified into three strict enum states (`TechSuitability`):
- `SUITABLE`: Student possesses validated proficiency or completed assessment $\ge 70\%$, no missing prerequisites, and full architectural layer harmony.
- `SUITABLE_WITH_IMPROVEMENT`: Technology matches project requirements, but student profile shows moderate familiarity ($40\% - 69\%$) or no assessment yet taken. A calculated learning curve buffer ($H_{\text{learning}} \in [8, 30]$ hours) is assigned.
- `NOT_RECOMMENDED`: Fundamental layer mismatch, unresolved architectural conflict, or severe skill gap with missing critical prerequisites.

### 2.3 Compatibility Scoring Formula
The overall technology compatibility score $S_{\text{tech}} \in [0, 100]$ is computed as:
$$S_{\text{tech}} = \text{round}\left( \frac{1}{N} \sum_{i=1}^{N} s_i - P_{\text{layer}} - P_{\text{conflict}} \right)$$
Where:
- $s_i$ is the individual compatibility score of technology $i$ (based on proficiency and domain match).
- $P_{\text{layer}}$ is an architectural penalty ($10$ points deducted for each missing core layer such as Database or Backend).
- $P_{\text{conflict}}$ is a penalty ($15$ points) for detected library/framework incompatibilities.

Status Classification:
- `VALIDATED`: $S_{\text{tech}} \ge 80\%$ and 0 critical conflicts.
- `WARNING`: $60\% \le S_{\text{tech}} < 80\%$ or missing non-critical prerequisites.
- `NEEDS_REVISION`: $S_{\text{tech}} < 60\%$ or missing primary architectural layers.

---

## 3. Phase 14: Effort & Time Estimation Engine

### 3.1 Transparent Estimation Model
Phase 14 computes realistic engineering effort without black-box opacity. The total estimated development hours $H_{\text{total}}$ are calculated by:
$$H_{\text{total}} = \text{round}\left( H_{\text{base}} \times M_{\text{complexity}} + H_{\text{learning}} \right)$$

Where:
- $H_{\text{base}} = (N_{\text{req}} \times 16) + (N_{\text{features}} \times 18)$
- $M_{\text{complexity}}$ is determined by project complexity rating:
  - `LOW`: $0.85$
  - `MEDIUM`: $1.00$
  - `HIGH`: $1.30$
  - `VERY_HIGH`: $1.65$
- $H_{\text{learning}} = \sum \text{learningHours}_i$ passed from Phase 13 tech validation.

### 3.2 Brooks' Law Team Capacity & Calendar Duration
To account for team coordination overheads and communication friction, effective weekly team capacity $C_{\text{eff}}$ is governed by:
$$C_{\text{eff}} = W_{\text{hours}} \times T^{0.85}$$
Where $W_{\text{hours}}$ is weekly hours committed per member, and $T$ is the team size.

The calendar duration in weeks $D_{\text{weeks}}$ and target completion date are:
$$D_{\text{weeks}} = \max\left(2, \left\lceil \frac{H_{\text{total}}}{C_{\text{eff}}} \right\rceil\right)$$
$$\text{Target Date} = \text{Current Date} + (D_{\text{weeks}} \times 7 \text{ days})$$

### 3.3 Estimation Range & Confidence Bounds
- **Optimistic Hours** (best-case execution, no rework): $H_{\text{opt}} = \text{round}(H_{\text{total}} \times 0.85)$
- **Pessimistic Hours** (edge cases, debugging, blockers): $H_{\text{pess}} = \text{round}(H_{\text{total}} \times 1.30)$

### 3.4 7-Phase Engineering Lifecycle Distribution
Effort is broken down across standard software engineering phases:
1. **Requirements & Architectural Design**: $10\%$
2. **Environment & Technology Setup**: $8\%$
3. **Database Schema & Data Modeling**: $12\%$
4. **Core Backend Business Logic & APIs**: $28\%$
5. **Frontend User Interface & Integration**: $24\%$
6. **Testing, Verification & Quality Assurance**: $12\%$
7. **Deployment, Monitoring & Documentation**: $6\%$

---

## 4. Phase 15: Personalized Engineering Roadmap & Dynamic Schedule

### 4.1 Automated Milestone & Task Generation
When a student triggers `POST /api/projects/{projectId}/roadmap`, the service:
1. Fetches the latest Phase 13 Tech Validation and Phase 14 Effort Estimation.
2. Checks for existing Phase 11 milestones; removes legacy placeholder tasks if regenerating.
3. Generates **6 standard sequential milestones** in `project_milestones`:
   - `M1`: System Architecture, Requirements & Tech Setup
   - `M2`: Database Schema, Data Modeling & Seed Infrastructure
   - `M3`: Backend Core APIs & Business Logic Development
   - `M4`: Frontend UI, Component Engineering & State Management
   - `M5`: Integration, End-to-End Testing & Security Verification
   - `M6`: Production Deployment, Documentation & Project Handover
4. Populates each milestone with **granular actionable engineering tasks** in `project_tasks`, configured with:
   - Specific phase category (`BACKEND_DEV`, `FRONTEND_DEV`, `DATABASE`, `TESTING`, `ARCHITECTURE`, `DEVOPS`)
   - Required skills mapped from Phase 13 (e.g. `Spring Boot, JPA, MySQL`)
   - Proportional estimated hours derived from Phase 14
   - Sequential start dates and due dates calculated from team weekly capacity.

### 4.2 Dynamic Schedule Recalculation Engine
When students face blockers or log extra hours, `POST /api/projects/{projectId}/roadmap/recalculate`:
1. Compares actual logged hours against estimated hours across all tasks.
2. Detects blocked tasks (`is_blocked = true`) and overdue incomplete tasks.
3. Computes the net schedule slippage $\Delta_{\text{days}}$:
   $$\Delta_{\text{days}} = \left\lceil \frac{\text{Excess Hours}}{C_{\text{eff}} / 7} \right\rceil + (\text{Overdue Days})$$
4. Shifts future milestone and task due dates downstream accordingly, without corrupting completed tasks.
5. Feeds updated dates directly into Phase 11 risk analysis, updating Schedule Risk ($S_{\text{Schedule}}$) and generating early warnings if variance exceeds alert thresholds.

---

## 5. Database Schema & JPA Entity Enhancements

### 5.1 New Tables Added (`backend/src/main/resources/schema-phases13-15.sql`)

```sql
-- Phase 13: Technology Stack Validations
CREATE TABLE IF NOT EXISTS project_tech_validations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    overall_score INT NOT NULL,
    status ENUM('VALIDATED', 'WARNING', 'NEEDS_REVISION') NOT NULL DEFAULT 'WARNING',
    layer_coverage JSON NULL,
    technologies JSON NULL,
    recommendations JSON NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ptv_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_ptv_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE
);

-- Phase 14: Effort & Time Estimations
CREATE TABLE IF NOT EXISTS project_effort_estimations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    total_estimated_hours INT NOT NULL,
    optimistic_hours INT NOT NULL,
    pessimistic_hours INT NOT NULL,
    estimated_duration_weeks INT NOT NULL,
    weekly_availability_hours INT NOT NULL DEFAULT 15,
    team_size INT NOT NULL DEFAULT 1,
    target_completion_date DATE NULL,
    phase_breakdown JSON NULL,
    delay_factors JSON NULL,
    assumptions JSON NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pee_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pee_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE
);

-- Phase 15: Enhance project_tasks with categorization and required skills
ALTER TABLE project_tasks
ADD COLUMN IF NOT EXISTS phase_category VARCHAR(50) NULL,
ADD COLUMN IF NOT EXISTS required_skills VARCHAR(255) NULL;
```

---

## 6. REST API Endpoint Catalog

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/projects/{projectId}/tech-validation` | Runs tech validation against student profile/skills; optional custom stack override | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `GET` | `/api/projects/{projectId}/tech-validation` | Fetches the latest tech validation result for project | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `POST` | `/api/projects/{projectId}/effort-estimation` | Calculates 7-phase effort, Brooks' law duration & delay factors | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `GET` | `/api/projects/{projectId}/effort-estimation` | Fetches latest effort estimation report for project | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `POST` | `/api/projects/{projectId}/roadmap` | Generates 6 Phase 11 milestones and granular tasks | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `GET` | `/api/projects/{projectId}/roadmap` | Fetches complete roadmap with tasks, progress, and next actions | `ROLE_STUDENT`, `ROLE_ADMIN` |
| `POST` | `/api/projects/{projectId}/roadmap/recalculate` | Re-evaluates deadlines based on logged effort & blockers | `ROLE_STUDENT`, `ROLE_ADMIN` |

---

## 7. Frontend User Experience (`ProjectPlanningRoadmap.jsx`)

The frontend application provides a tabbed engineering hub accessible via `/roadmap` and `/roadmap/:projectId`:
1. **Interactive Project Selector**: Seamlessly switches between all available student projects.
2. **Tab 1: 🛠️ Tech Stack Validation (Phase 13)**:
   - Circular compatibility score badge with color-coded status (`VALIDATED`, `WARNING`, `NEEDS_REVISION`).
   - Architectural layer coverage chips (Frontend, Backend, Database, AI/ML, DevOps).
   - Per-technology cards with suitability tags, fit explanations, missing prerequisites, learning curve hours, and alternative suggestions.
   - Interactive "What-If" evaluator allowing students to test custom frameworks before updating project definitions.
3. **Tab 2: ⏱️ Effort & Time Estimation (Phase 14)**:
   - Summary cards displaying Total Hours, Optimistic/Pessimistic bounds, Duration in weeks, and Target Completion Date.
   - Parameter controls for weekly availability hours, team size, and complexity overrides.
   - 7-Phase effort progress bars with hours, percentages, and key deliverables.
   - Delay factors cards with severity badges and actionable mitigation strategies.
4. **Tab 3: 🗺️ Personalized Roadmap & Execution (Phase 15)**:
   - Overall status banner (`ON_TRACK`, `AT_RISK`, `DELAYED`, `COMPLETED`) with completion progress bar.
   - Next Actionable Task highlight box.
   - 6 collapsible Milestone cards containing detailed task lists.
   - Direct Phase 11 task execution: "Update Status" modal (marking IN_PROGRESS, COMPLETED, or BLOCKED with blocker reason) and "+ Log Hours" modal (recording actual effort).
5. **Tab 4: ⚡ Integrated Architecture View**:
   - Visual architectural pipeline mapping Phases 13 $\to$ 14 $\to$ 15 $\to$ 11.

