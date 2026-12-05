# Phase 23 — Technical Defense Preparation Enhancement

## 1. Overview
Phase 23 enhances the existing **Phase 18** defense preparation workflow (`QualityDefenseService` and `QualityDefenseController`) rather than duplicating modules, grounding every generated Viva question in real persisted project records.

## 2. Database Extensions
- Enhanced `project_viva_questions`: Added `key_points_json`, `related_component`, `source_of_information`, and `generation_source` (`RULE_BASED` fallback disclosure when no external AI provider is active).
- Created `viva_practice_attempts`: Tracks submitted student answers, matched vs. missing key points, feedback summaries, evaluation score percentage, and timestamps.

## 3. Features Implemented
- **15 Grounded Question Categories**: `INTRODUCTION`, `PROBLEM_STATEMENT`, `ARCHITECTURE`, `TECHNOLOGY_SELECTION`, `DATABASE_DESIGN`, `BACKEND_IMPLEMENTATION`, `FRONTEND_IMPLEMENTATION`, `AUTH_SECURITY`, `MACHINE_LEARNING`, `ALGORITHMS_METHODOLOGY`, `TESTING`, `PERFORMANCE`, `REQUIREMENT_CHANGES`, `LIMITATIONS`, and `FUTURE_ENHANCEMENTS`.
- **Three Difficulty Tiers**: `BEGINNER`, `INTERMEDIATE`, and `ADVANCED`.
- **Authentic Project Grounding**: Pulls live data from `Project`, `ProjectTechValidation`, `ProjectEffortEstimation`, `ProjectRisk`, `RequirementChangeRequest`, `TraceabilityLink`, and `MlModelService.getModelStatus()` (explicitly disclosing the 50-record two-class ML training gate and unavailable automated static analysis).
- **Interactive Practice Mode**: Evaluates student answers against expected key points, identifies missing concepts, persists `VivaPracticeAttempt` history, auto-updates mastery when score `>= 75%`, and recalculates overall `preparationProgressPercentage`.

## 4. API Enhancements (`/api/projects`)
- `POST /api/projects/{projectId}/defense-prep/regenerate` — Refresh grounded 15-category Viva question bank while preserving completed report sections.
- `POST /api/projects/viva-questions/{questionId}/practice` — Evaluate and persist student Viva practice attempt.

## 5. Frontend
- Integrated into **Phase 23 Technical Defense & Viva** tab in `frontend/src/pages/ProjectQualityDefense.jsx` (`/quality`) with category/difficulty filters, key-point badges, source attribution, answer evaluation UI, and attempt history.

