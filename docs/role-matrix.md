# ProjectGuard Role & Route Authorization Matrix

> **Audit Date:** 2026-12-11 (`p0-fixes`)  
> **Global Security Roles (`User.Role`):** `STUDENT`, `ADMIN` (JWT/AuthResponse `role` is `"STUDENT"` or `"ADMIN"`; `CustomUserDetails.getAuthorities()` prefixes `"ROLE_"` -> `ROLE_STUDENT` / `ROLE_ADMIN`).  
> **Team Member Role Confirmation:** `"Team Member"` is **NOT** a Spring Security `Role` or global user authority. Team collaboration uses the `TeamRole` enum (`LEAD`, `DEVELOPER`, `REVIEWER`, `TESTER`) scoped per project team in the `team_members` table (`TeamMember.teamRole` + `TeamInviteStatus`).

---

## 1. Frontend Route Matrix (`frontend/src/App.jsx`)

| Route | Component | Intended Role(s) | Current Guard on `p0-fixes` (`L46-72`) | Mismatch / Gap Identified |
|---|---|---|---|---|
| `/` | `Landing` | Public (logged-in -> `/dashboard`) | Public | None. |
| `/login` | `Login` | Public | Public | Hardcoded OAuth port `58321` (Item 3). |
| `/register` | `Register` | Public | Public | None. |
| `/oauth2/redirect` | `OAuth2RedirectHandler` | Public | Public | None. |
| `/dashboard` | `Dashboard` | `STUDENT`, `ADMIN` | `<ProtectedRoute />` (any auth) | Calls `/api/students/me` (`403` for `ADMIN`, `404` before profile) and `/api/assessments/my-results` even for `ADMIN`. |
| `/profile` | `StudentProfile` | `STUDENT` only | `<ProtectedRoute />` (no `allowedRoles`) | `ADMIN` can open page -> `GET /api/students/me` returns `403`. Must redirect `ADMIN` -> `/admin`. |
| `/assessments` | `Assessments` | `STUDENT` only | `<ProtectedRoute />` (no `allowedRoles`) | `ADMIN` can open page -> `/api/students/me` (`403`) & `/api/assessments/**` fails. Must redirect `ADMIN` -> `/admin`. |
| `/recommendations` | `ProjectRecommendations` | `STUDENT` only | `<ProtectedRoute />` (no `allowedRoles`) | `ADMIN` can open page -> `RecommendationService` fails (`Student profile required`). Must redirect `ADMIN` -> `/admin`. |
| `/predict` | `ProjectFeasibilityPredictor` | `STUDENT`, `ADMIN` (what-if simulator; profile tab is student-scoped) | `<ProtectedRoute />` | `ProjectPicker` disables student dropdown for `ADMIN`; what-if `/api/ml-model/predict` is valid for both roles (`AdminDashboard` links here). |
| `/roadmap`, `/roadmap/:projectId`, `/projects/:projectId/roadmap` | `ProjectPlanningRoadmap` | `STUDENT`, `ADMIN` (read-only URL inspection) | `<ProtectedRoute />` | `ProjectPlanningRoadmap.jsx:507` handles `ADMIN` cleanly; URL inspection allowed for `ADMIN`. |
| `/risks`, `/risks/:projectId` | `ProjectRiskDashboard` | `STUDENT`, `ADMIN` (`AdminRiskOverview` links to `/risks/:projectId`) | `<ProtectedRoute />` | Supported for `ADMIN` inspection (`Inspect -> /risks/:projectId`). |
| `/teams` | `TeamCollaboration` | `STUDENT`, `ADMIN` | `<ProtectedRoute />` | Backend `getMyTeams` supports `ADMIN`. |
| `/learning` | `LearningAssistant` | `STUDENT` only | `<ProtectedRoute />` (no `allowedRoles`) | Calls `/learning-assistant/paths` (`resolveStudentProfile` fails for `ADMIN`). Must redirect `ADMIN` -> `/admin`. |
| `/changes` | `ChangeImpactAnalysis` | `STUDENT` (hidden from Admin nav in Step A); `ADMIN` review if opened by URL | `<ProtectedRoute />` | `ChangeImpactAnalysis.jsx:47` checks `user?.role === 'ROLE_ADMIN'` (never `'ADMIN'`). |
| `/traceability` | `TraceabilityMatrix` | `STUDENT` (hidden from Admin nav in Step A) | `<ProtectedRoute />` | Calls `resolveStudentProfile` -> fails for `ADMIN`. Redirect `ADMIN` -> `/admin`. |
| `/quality` | `ProjectQualityDefense` | `STUDENT` (hidden from Admin nav in Step A) | `<ProtectedRoute />` | `ProjectQualityDefense.jsx:24` checks `user?.role === 'ROLE_ADMIN'` only; calls `resolveStudentProfile`. Redirect `ADMIN` -> `/admin`. |
| `/readiness` | `ProjectReadinessReport` | `STUDENT` (hidden from Admin nav in Step A) | `<ProtectedRoute />` | `ProjectReadinessReport.jsx:53` checks `user?.role === 'ROLE_ADMIN'` only; calls `resolveStudentProfile`. Redirect `ADMIN` -> `/admin`. |
| `/admin` | `AdminDashboard` | **`ADMIN` only** | `<ProtectedRoute />` (no `allowedRoles`) | **Critical:** `AdminDashboard.jsx:90` checks `user.role !== 'ROLE_ADMIN'` -> **bounces `ADMIN` to `/dashboard`!** Quick Actions (L432–435) link to `/profile`, `/assessments`, `/recommendations`. Must require `allowedRoles={['ADMIN', 'ROLE_ADMIN']}` and fix L90. |
| `/admin/risks` | `AdminRiskOverview` | **`ADMIN` only** | `<ProtectedRoute />` (no `allowedRoles`) | `STUDENT` can open shell -> `403`. Must enforce `allowedRoles={['ADMIN', 'ROLE_ADMIN']}`. |
| `/admin/ml-dataset`, `/ml-dataset` | `MlDatasetManagement` | **`ADMIN` only** | `<ProtectedRoute />` (no `allowedRoles`) | Calls `/api/ml-dataset/governance/quality` (`ADMIN` only). Must enforce `allowedRoles={['ADMIN', 'ROLE_ADMIN']}`. |
| `/admin/ml-model`, `/ml-model` | `MlModelManagement` | **`ADMIN` only** | `<ProtectedRoute />` (no `allowedRoles`) | Calls `/api/ml-model/versions` (`ADMIN` only). Must enforce `allowedRoles={['ADMIN', 'ROLE_ADMIN']}`. |
| `/admin/platform` | `PlatformAdmin` | **`ADMIN` only** | `<ProtectedRoute />` (no `allowedRoles`) | `STUDENT` can open shell -> `403`. Must enforce `allowedRoles={['ADMIN', 'ROLE_ADMIN']}`. |
| `*` | `<Navigate to="/dashboard" replace />` | Fallback | Fallback | Redirects unknown paths to `/dashboard` (via `ProtectedRoute` if logged out -> `/login`). |

---

## 2. Backend Endpoint Pattern Matrix (`SecurityConfig.java` + `@PreAuthorize` + Controller Checks)

| Endpoint Pattern | HTTP Method(s) | `SecurityConfig` Rule | `@PreAuthorize` / Controller Guard | Actual Effective Access & Mismatches |
|---|---|---|---|---|
| `OPTIONS /**` | `OPTIONS` | `permitAll()` | — | Public CORS preflight. |
| `/api/auth/**`, `/api/health`, `/actuator/health`, `/oauth2/**`, `/login/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/uploads/**` | Various | `permitAll()` | — | Public endpoints. |
| `/api/admin/**` (`AdminController`, `AdminRiskController`, `PlatformAdminController`) | All | `hasRole("ADMIN")` | `PlatformAdminController`: `@PreAuthorize("hasRole('ADMIN')")` | `ADMIN` (`200`), `STUDENT` (`403`), Anon (`401`). |
| `/api/students/**` (`StudentController`) | All | `hasRole("STUDENT")` | Service `assertOwner` | `STUDENT` (`200`), `ADMIN` (`403`), Anon (`401`). |
| `/api/assessments/**` (`AssessmentController`) | `GET/POST` | **Missing rule** (falls into `.anyRequest().authenticated()`) | `AssessmentService.getProfileByUsername` (no `ADMIN` fallback) | **Mismatch:** `ADMIN` receives `404`/`500` instead of `403`! Should be `hasRole("STUDENT")`. |
| `/api/recommendations/**` (`RecommendationController`) | `GET/POST` | `hasAnyRole("STUDENT", "ADMIN")` | `RecommendationService` & `AiProjectGeneratorService` require `StudentProfile` | **Mismatch:** `SecurityConfig` allows `ADMIN`, yet service throws `400 Bad Request` (`Student profile required`). Restrict to `hasRole("STUDENT")`. |
| `/api/ml-dataset` (`GET`), `/api/ml-dataset/statistics` (`GET`) | `GET` | `hasAnyRole("STUDENT", "ADMIN")` | Controller filters by `studentProfileId` for `STUDENT`; all records for `ADMIN` | Valid dual-role endpoints. |
| `/api/ml-dataset/register`, `/outcome/submit`, `/outcome/my-submissions` | `POST`, `GET` | `hasAnyRole("STUDENT", "ADMIN")` | `MlDatasetService` looks up `StudentProfile` by user | **Mismatch:** Student submission endpoints require `StudentProfile` (`404`/`400` for `ADMIN`). Keep `hasRole("STUDENT")` for `register`/`outcome/submit`/`my-submissions`. |
| `/api/ml-dataset/**` (`pending-outcomes`, `{id}/outcome`, `pipeline/trigger`, `prepare`, `export`, `split`, `outcome/pending-verifications`, `outcome/{id}/evaluation-assistance`, `outcome/{id}/verify`, `governance/quality`) | `GET/POST/PUT` | `hasRole("ADMIN")` | Controller checks `user.getRole() != Role.ADMIN` (`MlDatasetService` blocks self-verification) | `ADMIN` (`200`), `STUDENT` (`403`), Anon (`401`). |
| `/api/ml-model/status`, `/api/ml-model/predict`, `/api/ml-model/predict/project/**` | `GET/POST` | `hasAnyRole("STUDENT", "ADMIN")` | `predict/project/{id}` calls `studentProfileRepository.findByUserId` | `/status` & what-if `/predict` valid for both `STUDENT` & `ADMIN`; `/predict/project/**` requires student profile (`STUDENT`). |
| `/api/ml-model/train`, `/metrics`, `/versions`, `/activate/{version}` | `GET/POST` | `hasRole("ADMIN")` | `@PreAuthorize("hasRole('ADMIN')")` | `ADMIN` (`200`), `STUDENT` (`403`), Anon (`401`). |
| `/api/projects/**`, `/api/milestones/**`, `/api/tasks/**`, `/api/risks/**`, `/api/early-warnings/**`, `/api/mitigation-actions/**` | All | `hasAnyRole("STUDENT", "ADMIN")` | Ownership checks in `ProjectExecutionService` / `ProjectRiskAnalysisService` (`ADMIN` allowed on read/admin oversight) | Matches `AdminRiskOverview -> /risks/:projectId` inspect flow. |
| `/api/teams/**`, `/api/quality-checks/**`, `/api/viva-questions/**` | All | `hasAnyRole("STUDENT", "ADMIN")` | Team/project ownership checks in services | Matches. |
| `/api/learning-assistant/**` | All | `hasAnyRole("STUDENT", "ADMIN")` | `LearningAssistantService` requires `StudentProfile` | Student-scoped; `ADMIN` lacks profile (`hasRole("STUDENT")`). |
| `PUT /api/quality-evaluation/config`, `PUT /api/readiness-reports/config` | `PUT` | `hasRole("ADMIN")` | `@PreAuthorize("hasRole('ADMIN')")` | `ADMIN` (`200`), `STUDENT` (`403`). |
| `/api/changes/**`, `/api/traceability/**`, `/api/quality-evaluation/**`, `/api/readiness-reports/**` | `GET/POST/PUT/DELETE` | `hasAnyRole("STUDENT", "ADMIN")` | Ownership + non-self-approval checks (`ChangeImpactService`); `QualityEvaluation`/`Traceability`/`Readiness` need `StudentProfile` | Student-workspace endpoints; config `GET` valid for both. |

