# Phase 22 — Project Quality Evaluation

## 1. Overview
Phase 22 integrates with **Phase 18** (`QualityDefenseService` / `ProjectQualityAudit`) and **Phase 21** (`TraceabilityService`) to produce weighted, historical quality evaluations across six categories while explicitly marking unavailable evidence rather than fabricating scores.

## 2. Database Schema
- `quality_scoring_configs`: Admin-configurable scoring weights (`req_coverage_weight`, `testing_weight`, `documentation_weight`, `architecture_weight`, `security_weight`, `code_quality_weight`), seeded with `20 / 20 / 15 / 20 / 15 / 10`.
- `project_quality_evaluations`: Immutable historical snapshots linked to `project_quality_audits`, storing per-category scores, explicit evidence modes (`AUTOMATED`, `MANUAL_VERIFIED`, `PARTIAL`, `NOT_AVAILABLE`), score deltas from previous evaluation, gaps, and recommendations.

## 3. Scoring Rules & Honesty Guarantees
- **Requirement Coverage**: Derived from Phase 21 traceability matrix (`70%` complete R->D->I->T trace ratio + `30%` designed ratio); `NOT_AVAILABLE` if zero requirements exist.
- **Testing Completeness**: Derived from Phase 21 test execution/mapping ratios and Phase 18 manual testing verification evidence (`AUTOMATED`, `MANUAL_VERIFIED`, `PARTIAL`, or `NOT_AVAILABLE`).
- **Documentation Completeness**: Evaluates populated project specification sections combined with Phase 18 SRS/diagram manual verification.
- **Architecture Quality**: Combines Phase 13 `ProjectTechValidation` score (`60%`) and Phase 21 design coverage (`40%`).
- **Security Checklist**: Derived strictly from verified Phase 18 `SECURITY_PERFORMANCE` manual checklist minus open technical risk penalties (`NOT_AVAILABLE` while checklist remains `PENDING`).
- **Code Quality Indicators**: Since no external static code analyzer (SonarQube/Checkstyle/ESLint) is configured against student project repositories, automated static analysis is **never** faked; indicator evaluates Phase 18 manual peer code review if completed (`MANUAL_VERIFIED`), otherwise remains `score = null` with `evidenceMode = "NOT_AVAILABLE"`.
- **Weighted Aggregation**: Renormalizes strictly across categories that have available evidence (`sum(score_i * weight_i) / sum(availableWeights)`), documenting excluded categories in `methodologyNotes`.

## 4. API Endpoints
- `POST /api/projects/{projectId}/quality-evaluation` — Run evaluation & persist historical snapshot.
- `GET /api/projects/{projectId}/quality-evaluation/history` — Evaluation history over time.
- `GET /api/quality-evaluation/config` — View active scoring weights.
- `PUT /api/quality-evaluation/config` — Update weights (`ROLE_ADMIN` only, enforces `sum == 100.0`).

## 5. Frontend
- Integrated seamlessly into `frontend/src/pages/ProjectQualityDefense.jsx` (`/quality`, **Phase 22 Quality Evaluation** tab) via `frontend/src/services/qualityService.js`.

