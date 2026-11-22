# ProjectGuard — Phase 11: Intelligent Project Risk Analysis & Early Warning System

## 1. Executive Summary

Phase 11 introduces a comprehensive, explainable project risk evaluation and early warning engine for student capstone and research projects. Rather than relying on static dashboard indicators or fabricated machine learning predictions, Phase 11 continuously computes project execution health across five core risk dimensions, detects imminent schedule and technical blockers before deadlines arrive, and generates concrete, personalized mitigation actions.

The system answers eight essential project execution questions:
1. **Is the student likely to complete the project on time?** (Evaluated through velocity and remaining effort vs available weekly hours)
2. **Is the project falling behind schedule?** (Detected via overdue tasks and delayed milestone deadlines)
3. **Are there technical skill gaps?** (Computed through Phase 7 skill gaps and observed technology familiarity)
4. **Are project requirements becoming too complex?** (Quantified via feature count vs team size and architecture complexity)
5. **Is the team sufficiently prepared?** (Analyzed against minimum recommended team headcount and committed weekly availability)
6. **Which project components are at risk?** (Flagged down to specific tasks and milestones)
7. **What corrective actions should the student take?** (Generated as prioritized, actionable mitigation tasks)
8. **What should the student prioritize next?** (Guided by early warning urgency and blocked dependency elimination)

---

## 2. Architectural Guardrails & Strict Invariants Preserved

In accordance with ProjectGuard core architectural standards:
1. **Phase 7 Skill-Gap Scale & Formulas Preserved**: The `0.0 - 25.0` skill gap metric remains intact and serves as the primary technical risk input.
2. **Phase 8 Quality Gate & Recommendation Scoring Preserved**: Matching, ranking, and quality scores remain unmodified.
3. **Phase 9 Dataset & Phase 10 ML Preservation**: The supervised feasibility classifier integration is preserved; because zero production ML models are deployed (registry is empty pending 50 verified authentic records), the system truthfully designates its assessment as `RULE_BASED`, avoiding false ML probability claims.
4. **No Fabricated Records**: No fake tasks, effort logs, or synthetic training records were inserted.
5. **Strict RBAC & Ownership**: Students can access and modify only their authorized projects, milestones, and tasks. Admins have institution-wide governance oversight.

---

## 3. Database Architecture (8 Dedicated Entities)

Phase 11 introduces 8 new relational entities mapped directly to MySQL 8 with foreign keys, compound indices, and audit timestamps:

| Entity / Table Name | Primary Purpose | Key Fields / Indexes |
|---|---|---|
| `project_milestones` | High-level delivery stages | `project_id`, `student_profile_id`, `title`, `due_date`, `completion_percentage`, `status` (`UPCOMING`, `IN_PROGRESS`, `DELAYED`, `COMPLETED`) |
| `project_tasks` | Granular tasks under milestones | `milestone_id`, `project_id`, `student_profile_id`, `priority`, `status` (`NOT_STARTED`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`), `estimated_hours`, `actual_hours`, `is_blocked`, `blocker_reason` |
| `task_effort_logs` | Real-world logged effort | `task_id`, `student_profile_id`, `hours_spent`, `log_date`, `description` |
| `project_risk_assessments` | Historical & snapshot risk evaluations | `overall_risk_score` (0-100), `risk_level` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), 5 component scores, `explanation`, `assessment_type` (`RULE_BASED` / `HYBRID_ML_ASSISTED`) |
| `project_risks` | Detected categorical risk records | `category` (`TECHNICAL`, `SCHEDULE`, `RESOURCE`, `REQUIREMENT`, `QUALITY`), `severity`, `likelihood`, `impact`, `detection_reason`, `supporting_evidence`, `recommended_mitigation`, `status` |
| `early_warnings` | Proactive hazard alerts before deadlines | `trigger_reason`, `supporting_data`, `recommended_action`, `dedup_key`, `is_resolved`, `is_acknowledged`, `detected_at` |
| `risk_mitigation_actions` | Actionable corrective tasks | `risk_id`, `action_title`, `description`, `reason`, `priority` (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), `estimated_hours`, `status` (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `DISMISSED`) |
| `project_progress_snapshots`| Daily progress tracking & effort history | `snapshot_date`, `completion_percentage`, `total_tasks`, `completed_tasks`, `overdue_tasks`, `blocked_tasks`, `planned_effort_hours`, `actual_effort_hours`, `current_risk_score` |

---

## 4. Five-Dimensional Risk Scoring Engine (0 – 100)

The composite risk score is a deterministic, explainable weighted index bounded in `[0.0, 100.0]`:

$$\text{OverallRiskScore} = 0.30 \cdot S_{\text{Schedule}} + 0.25 \cdot S_{\text{Technical}} + 0.15 \cdot S_{\text{Resource}} + 0.15 \cdot S_{\text{Requirement}} + 0.15 \cdot S_{\text{Quality}}$$

### Component Formulas:
1. **Schedule Risk ($S_{\text{Schedule}}$, 30% weight)**:
   - Delayed milestone ratio: $(\text{delayedMilestones} / \text{totalMilestones}) \times 60$
   - Overdue tasks ratio: $(\text{overdueTasks} / \text{totalTasks}) \times 40$
   - Effort overrun percentage: If $\text{actualEffort} > \text{plannedEffort}$, variance penalty up to 25 pts.
2. **Technical Risk ($S_{\text{Technical}}$, 25% weight)**:
   - Normalized Phase 7 skill gap: $(\text{skillGap} / 25.0) \times 45$
   - Low technology familiarity: Penalty if $\text{techFamiliarity} < 2.5$ out of 4.0.
   - Architectural mismatch: High project complexity (`ADVANCED`) with low student skill level adds 20 pts.
3. **Resource Risk ($S_{\text{Resource}}$, 15% weight)**:
   - Team deficit: Penalty if $\text{teamSize} < \text{project.minTeamSize}$.
   - Velocity deficit: If required pace $(\text{remainingEffort} / \text{remainingWeeks}) > \text{hoursPerWeek}$, severe capacity penalty.
4. **Requirement Risk ($S_{\text{Requirement}}$, 15% weight)**:
   - Scope excess: If feature count $> 7$ for a solo or small team, adds 30 pts.
   - Blocked items: Each blocked task adds 15 pts.
5. **Quality Risk ($S_{\text{Quality}}$, 15% weight)**:
   - Absence of QA/testing tasks adds 30 pts.
   - Low baseline quality score from Phase 8 quality gate.

### Severity Scale:
- **0.0 – 24.9**: **`LOW`** (Project progressing within normal tolerances)
- **25.0 – 49.9**: **`MEDIUM`** (Moderate variances requiring minor schedule or scope recalibration)
- **50.0 – 74.9**: **`HIGH`** (Substantial delivery risk requiring proactive intervention)
- **75.0 – 100.0**: **`CRITICAL`** (Imminent delivery failure; requires immediate escalation and unblocking)

---

## 5. Intelligent Early Warning System (Scenarios 1 – 6)

The engine monitors the project against six critical early failure patterns, applying idempotent deduplication using `dedup_key`:

| Scenario ID | Trigger Condition | Category & Severity | Generated Alert & Action |
|---|---|---|---|
| **Scenario 1** | Milestone due in $\le 3$ days, but completion $< 50\%$ | `SCHEDULE` / `HIGH` or `CRITICAL` | Imminent deadline alert; advises re-prioritizing critical backlog items or extending milestone date. |
| **Scenario 2** | Project requires technologies where student skill gap $\ge 12.0$ or proficiency is beginner | `TECHNICAL` / `HIGH` or `CRITICAL` | Technical competency alert; advises completing prerequisite hands-on modules before integration. |
| **Scenario 3** | Logged actual effort exceeds initial estimate by $> 20\%$ | `SCHEDULE` / `MEDIUM` or `HIGH` | Effort overrun warning; recommends reviewing complex integration bottlenecks and trimming scope. |
| **Scenario 4** | One or more tasks flagged as `BLOCKED` | `RESOURCE` / `HIGH` or `CRITICAL` | Blocker alert; prompts student and mentor to eliminate blocking environmental or hardware dependencies. |
| **Scenario 5** | Required velocity $(\text{remainingEffort} / \text{remainingWeeks}) > 1.25 \times \text{availableHoursPerWeek}$ | `RESOURCE` / `HIGH` | Development pace deficit; recommends adjusting weekly working allocation or descoping nice-to-have items. |
| **Scenario 6** | One or more uncompleted tasks past their due date | `SCHEDULE` / `MEDIUM` or `HIGH` | Overdue task accumulation alert; recommends rescheduling downstream items. |

---

## 6. Spring Boot REST API Reference

### Project Execution Endpoints
- `POST /api/projects/{projectId}/milestones` — Create new milestone (owner/admin)
- `GET /api/projects/{projectId}/milestones` — Retrieve project milestones with task counts
- `PUT /api/milestones/{milestoneId}` — Update milestone details or progress
- `DELETE /api/milestones/{milestoneId}` — Delete milestone (owner/admin)
- `POST /api/milestones/{milestoneId}/tasks` — Create task under milestone
- `GET /api/milestones/{milestoneId}/tasks` — Get all tasks for a milestone
- `GET /api/projects/{projectId}/tasks` — Get all tasks across project milestones
- `PUT /api/tasks/{taskId}` — Update task status, priority, blocker flag, or notes
- `DELETE /api/tasks/{taskId}` — Delete task (owner/admin)
- `POST /api/tasks/{taskId}/effort-logs` — Record actual hours spent on task
- `GET /api/tasks/{taskId}/effort-logs` — Retrieve effort history for task
- `GET /api/projects/{projectId}/progress` — Comprehensive progress & effort variance metrics
- `GET /api/projects/{projectId}/timeline` — Delivery timeline and Gantt items

### Risk Analysis & Early Warning Endpoints
- `POST /api/projects/{projectId}/risk-assessment` — Trigger full continuous risk reassessment
- `GET /api/projects/{projectId}/risk-score` — Retrieve latest risk assessment and score breakdown
- `GET /api/projects/{projectId}/risks` — List identified project risks with filters (`status`, `category`)
- `GET /api/projects/{projectId}/early-warnings` — List active, deduplicated early warnings
- `PUT /api/early-warnings/{warningId}/acknowledge` — Acknowledge an early warning
- `PUT /api/early-warnings/{warningId}/resolve` — Mark early warning resolved
- `GET /api/projects/{projectId}/mitigation-actions` — List personalized corrective actions
- `POST /api/risks/{riskId}/mitigation-actions` — Create custom mitigation action
- `PUT /api/mitigation-actions/{actionId}` — Update mitigation action status (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `DISMISSED`)

### Administrative Governance Endpoints
- `GET /api/admin/risks/overview` — Institution-wide risk overview, category breakdown, severity stats, and high-risk student projects summary (Requires `ROLE_ADMIN`)

---

## 7. Frontend User Interfaces

1. **Project Risk Dashboard (`/risks`, `/risks/:projectId`)**:
   - **Project Selector**: Dynamically switches between recommended and adopted student projects.
   - **Risk Score Gauge**: Visual $0-100$ gauge with colored severity badge (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) and engine attribution (`RULE_BASED`).
   - **Explainable Evidence Box**: Clear textual narrative citing concrete numbers, task counts, overdue dates, and skill gaps.
   - **Five-Component Risk Breakdown**: Horizontal progress bars for Schedule (30%), Technical (25%), Resource (15%), Scope (15%), and Quality (15%).
   - **Executive KPI Cards**: Overall completion %, Active Risks, Critical Warnings, Delayed Milestones, Overdue Tasks, and Effort Variance.
   - **Interactive Tabs**:
     - *Milestones & Tasks*: Complete hierarchy management, status dropdowns, effort logging modal, and blocker toggle.
     - *Early Warning Center*: Card-based alert feed with trigger reasons, supporting project data, and one-click "Acknowledge" and "Mark Resolved" actions.
     - *Identified Risks*: Detailed tabular breakdown of categorized risks, likelihood, impact, and detection reasons.
     - *Corrective Mitigations*: Actionable checklist with priority badges, estimated hours, and status toggle buttons.
     - *Project Timeline*: Chronological delivery timeline showing milestones, tasks, overdue indicators, and blocked flags.

2. **Admin Risk Governance Center (`/admin/risks`)**:
   - Institutional overview of all monitored projects.
   - Category distribution charts and severity distribution cards.
   - High-Risk Projects summary table displaying project title, student name, risk score, delayed milestones, and direct inspection links.

---

## 8. Verification & Automated Test Results

All layers pass automated test suites with zero failures:

### Spring Boot Backend (`.\mvnw.cmd test "-Dtest=*Test"`)
```
[INFO] Results:
[INFO] Tests run: 96, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```
- **Phase 11 Service Tests**:
  - `ProjectExecutionServiceTest`: 5 passed
  - `ProjectRiskAnalysisServiceTest`: 3 passed
- **Phase 11 Controller Tests**:
  - `ProjectExecutionControllerTest`: 5 passed
  - `ProjectRiskControllerTest`: 4 passed
- **Preserved Regression Suites**:
  - `MlDatasetControllerTest`: 8 passed
  - `MlModelControllerTest`: 9 passed
  - `AiProjectGeneratorServiceTest`: 14 passed
  - `MlDatasetServiceTest`: 13 passed
  - `MlModelServiceTest`: 3 passed
  - `PersonalizedProjectRecommendationTest`: 5 passed
  - `Phase6RecommendationEndToEndTest`: 10 passed
  - `ProjectQualityGateServiceTest`: 3 passed
  - `RecommendationEngineServiceTest`: 4 passed
  - `StudentServiceTest`: 10 passed

### Python ML Service (`pytest ml-service/tests/ -v`)
```
======================= 20 passed, 2 warnings in 12.92s =======================
```
- 13 Phase 9 dataset tests passed
- 7 Phase 10 model tests passed

### Frontend Production Build (`npx vite build`)
```
✓ 120 modules transformed.
dist/index.html                   0.97 kB │ gzip:   0.51 kB
dist/assets/index-DyhAIsEo.css   93.03 kB │ gzip:  13.56 kB
dist/assets/index-CbUopx1e.js   517.40 kB │ gzip: 141.36 kB
✓ built in 4.14s
```
Zero build errors or compilation failures.

---

## 9. Known Limitations

1. **Supervised ML Delay Model State**:
   No separate ML model has been trained for project delay prediction. Feasibility prediction remains governed by the Phase 10 binary feasibility classifier. Phase 11 uses a deterministic, rule-based scoring engine with zero synthetic data.
2. **Effort Logging Granularity**:
   Actual effort tracking depends on student-logged hours; if a student logs no actual hours, the system defaults to planned effort variance computations and flags lack of progress.
3. **Database Population**:
   Milestones and tasks are initialized on-demand or created directly by students and advisors for their specific projects.

