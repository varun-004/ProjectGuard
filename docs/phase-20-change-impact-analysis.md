# Phase 20 — Project Change & Impact Analysis

## 1. Overview
Phase 20 adds structured requirement change management and multi-dimensional impact evaluation across Requirement -> Design -> Implementation -> Effort -> Timeline -> Risk, integrated directly with Phases 11, 14, 15, and 21.

## 2. Database Schema
Implemented in `backend/src/main/resources/schema-phases20-24.sql`:
- Extended `project_requirements` (backward-compatible) with `req_code`, `title`, `category`, `priority`, `complexity_level`, `version_number`, `status`, `student_profile_id`, `created_at`, and `updated_at`.
- Created `requirement_change_requests` storing before/after diffs, change reason, workflow status (`PENDING_REVIEW`, `APPROVED`, `REJECTED`, `APPLIED`), impact metrics (`impact_level`, `additional_effort_hours`, `timeline_impact_days`, `timeline_impact_weeks`, `complexity_delta_score`), JSON impact lists (skills, components, milestones, tasks, risks, mitigations), explicit formula assumptions, review metadata, and `applied_to_planning` tracking.
- Created `requirement_version_history` recording every `SUBMITTED`, `APPROVED`, `REJECTED`, and `APPLIED` audit event.

## 3. Impact Calculation Rules (`ChangeImpactService`)
Rather than returning hardcoded numbers, `ChangeImpactService` calculates impact dynamically from:
1. **Quantitative Scale Ratio**: Regex extraction comparing numeric thresholds before vs. after (e.g., `100` -> `10,000` concurrent users detects a `100x` scaling shift and adds scaling effort + architectural caching/pooling risks).
2. **Capability Keyword Deltas**: Detects newly added distributed/caching/security/ML/IoT/real-time capabilities.
3. **Complexity & Priority Shifts**: Evaluates `LOW -> MEDIUM -> HIGH -> CRITICAL` transitions.
4. **Student Skill & Tech Compatibility Alignment**: Queries `StudentSkillRepository` and Phase 13 `ProjectTechValidationRepository` to compute `additionalSkills` and `techCompatibilityImpact`.
5. **Team Capacity & Phase 11/14/15 Telemetry**: Reads existing `ProjectEffortEstimation` / `StudentProfile` capacity to convert hours into realistic `timelineImpactDays` and `timelineImpactWeeks`, and identifies real affected `ProjectMilestone`, `ProjectTask`, and Phase 21 `TraceabilityLink` records.

## 4. API Endpoints
- `GET /api/projects/{projectId}/changes/requirements` — Fetch effective project requirements.
- `POST /api/changes` — Submit change request and compute impact analysis.
- `GET /api/projects/{projectId}/changes` — List project change requests.
- `GET /api/changes/{changeId}` — View detailed diff, impact analysis, and version history.
- `PUT /api/changes/{changeId}/review` — Approve or reject a change request.
- `POST /api/changes/{changeId}/apply` — Propagate an approved change to planning.
- `GET /api/projects/{projectId}/changes/history` — View complete requirement version audit history.

## 5. Security & Planning Propagation
- **No Student Self-Approval**: Review/approval is restricted to `ROLE_ADMIN` or an active non-requester Phase 16 team `LEAD`/`REVIEWER`. A student cannot approve or reject their own submitted change request (`AccessDeniedException`).
- **Catalog Safety**: Approving a change on a shared catalog project forks a student-scoped `ProjectRequirement` revision without mutating shared catalog rows for other students.
- **Automated Propagation**: Approved changes create a tracked `ProjectTask`, shift incomplete milestone/task deadlines by `timelineImpactDays`, persist an updated Phase 14 `ProjectEffortEstimation`, and create a Phase 11 `ProjectRisk` + `RiskMitigationAction`.

## 6. Frontend
- Service: `frontend/src/services/changeImpactService.js`
- Page: `frontend/src/pages/ChangeImpactAnalysis.jsx` (`/changes`)

