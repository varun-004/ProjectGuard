# ProjectGuard ML Duration, Availability & Effort Units Audit (`Item 5.2`)

**Date:** 2026-12-10  
**Branch:** `ml-fixes`

---

## End-to-End Field & Unit Matrix

| Domain Concept | Entity / Source Field | DB Column | Unit | Java DTO / Service Representation | Python FastAPI / Validator Key | Valid Bounds | Frontend Display / Input |
|---|---|---|---|---|---|---|---|
| **Student Total Timeline Window** | `StudentProfile.availableTimeWeeks` | `student_profiles.available_time_weeks` | **weeks** | `StudentProfileRequest` / `Response` (`availableTimeWeeks`, `Integer`) | *Not an ML feature* (never mapped to `available_hours_per_week`) | Positive integer weeks | [StudentProfile.jsx](file:///E:/ProjectGuard/frontend/src/pages/StudentProfile.jsx#L624-L633) (`weeks`), [Dashboard.jsx](file:///E:/ProjectGuard/frontend/src/pages/Dashboard.jsx#L332) (`w`) |
| **Project Duration** | `Project.estimatedWeeks` | `projects.estimated_weeks` | **weeks** | `ProjectRecommendationResponse.estimatedWeeks` (`Integer`) | *Used to derive `estimated_effort` hours when weekly hours exist* | `> 0` weeks | [ProjectRecommendations.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectRecommendations.jsx#L353,L1127) (`weeks`) |
| **Weekly Time Commitment** | `MlDataset.availableHoursPerWeek` (from project registration) | `ml_dataset.available_hours_per_week` | **hours / week** | `MlDatasetRecordDto.availableHoursPerWeek` (`Double`), `MlPythonDatasetRecordPayload.available_hours_per_week`, `MlPredictionRequestDto.availableHoursPerWeek` | `available_hours_per_week` | `[1.0, 80.0]` hrs/week | [ProjectRecommendations.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectRecommendations.jsx#L65,L386-L395) (`Avail Hrs/Wk`), [ProjectFeasibilityPredictor.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectFeasibilityPredictor.jsx#L466,L958) (`hrs/wk`) |
| **Estimated Project Effort** | `MlDataset.estimatedEffort` | `ml_dataset.estimated_effort` | **hours** | `MlDatasetService.calculateEstimatedEffortHours(projectDurationWeeks, committedHoursPerWeek)` (`Double`) | `estimated_effort` | `>= 1.0` hours | [ProjectFeasibilityPredictor.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectFeasibilityPredictor.jsx#L498,L1029) (`hrs`) |
| **Actual Recorded Effort** | `MlDataset.actualEffortHours` / `TaskEffortLog.hoursSpent` | `ml_dataset.actual_effort_hours` | **hours** | `ProjectOutcomeSubmissionRequest.actualEffortHours` (`Double`), scoped `sumHoursSpentByProjectIdAndStudentProfileId` | *Phase 12 verification field* | `> 0.0` hours | [ProjectFeasibilityPredictor.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectFeasibilityPredictor.jsx#L670) |
| **Phase 14 Estimated Effort & Duration** | `ProjectEffortEstimation` (`totalEstimatedHours`, `estimatedDurationWeeks`, `learningBufferHours`, `baselineDevelopmentHours`) | `project_effort_estimations` | **hours** / **weeks** | `EffortEstimationService.calculateEffortEstimation` (`weeklyHoursOverride` in **hrs/week**, defaults `20.0` outside ML pipeline) | *Separate Phase 14 workflow (not an ML feature)* | `weeklyHours > 0`, `durationWeeks >= 4` | [ProjectPlanningRoadmap.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectPlanningRoadmap.jsx#L800) |
| **Outcome Timeline Variance** | `MlDataset.timelineVarianceDays` | `ml_dataset.timeline_variance_days` | **days** | `ProjectOutcomeSubmissionRequest.timelineVarianceDays` (`Integer`) | *Phase 12 verification field* | Signed integer days (`<= 14` pass check) | [ProjectFeasibilityPredictor.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectFeasibilityPredictor.jsx) |
| **Prior Technical Experience** | `StudentSkill.yearsOfExperience` -> `MlDataset.previousExperience` | `student_skills.years_of_experience` / `ml_dataset.previous_experience` | **years** | `MlDatasetService.extractPreviousExperience(profile)` (`max(yearsOfExperience)`) | `previous_experience` | `[0.0, 50.0]` years | [ProjectFeasibilityPredictor.jsx](file:///E:/ProjectGuard/frontend/src/pages/ProjectFeasibilityPredictor.jsx#L506) (`yrs`) |

---

## Conversion Formula & Numeric Examples

- **Formula (`MlDatasetService.calculateEstimatedEffortHours`):**
  $$\text{estimated\_effort (hours)} = \text{round}_1\big(\text{project.estimatedWeeks (weeks)} \times \text{committedHoursPerWeek (hours/week)}\big)$$
- **Verified Examples (`MlDatasetServiceTest.testCalculateEstimatedEffortHours_ConvertsWeeksAndHoursPerWeekExplicitly`):**
  - `12 weeks * 15.0 hrs/week = 180.0 hours`
  - `10 weeks * 12.5 hrs/week = 125.0 hours`
  - `7 weeks * 14.3 hrs/week = 100.1 hours`
  - `16 weeks * 12.5 hrs/week = 200.0 hours` (strictly independent of `StudentProfile.availableTimeWeeks`, e.g., `24 weeks`)
  - Missing or non-positive (`null` or `<= 0`) `projectDurationWeeks` or `committedHoursPerWeek` returns `null` (never substitutes `12 weeks`, `15.0 hrs/week`, or `availableTimeWeeks`).

---

## Decision Needed: Unregistered Profile Prediction Missing `available_hours_per_week`

**Current Behavior:** `StudentProfile` stores only `availableTimeWeeks` (total weeks duration) and does **not** have an `availableHoursPerWeek` database column (no schema SQL modifications are allowed in this scope). Because `MlDatasetService.findCommittedHoursPerWeek` only reads `ml_dataset.available_hours_per_week` (set when a student explicitly selects/registers a project with `Avail Hrs/Wk`), calling profile feasibility (`GET /api/ml-model/predict/project/{projectId}`) on an **unregistered** project yields `available_hours_per_week = null` and `estimated_effort = null` — honestly flagging them as missing inputs rather than inventing a weekly hour value.

**Options for Your Decision:**
1. **Option C (Current Behavior — Keep Strictly Honest Without Schema Change):** Continue marking unregistered project predictions as insufficient input (`available_hours_per_week` and `estimated_effort` missing) until the student registers/selects the project with explicit `Avail Hrs/Wk`. *(Recommended under zero-schema-change rule.)*
2. **Option B (Add Optional Weekly Hours Input in Existing UI/Flow):** Later (with schema permission), collect `availableHoursPerWeek` directly on `StudentProfile` and/or prompt for `Avail Hrs/Wk` inside the Profile Feasibility tab before requesting prediction.
3. **Option A (Derive From Another Real Field):** Not mathematically valid without inventing a weekly workload assumption because `availableTimeWeeks` measures total calendar duration (`weeks`), not weekly effort (`hours/week`). *(Rejected as scientifically unsound.)*

