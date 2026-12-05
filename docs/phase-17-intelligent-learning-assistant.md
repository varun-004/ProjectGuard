# Phase 17 — Intelligent Learning Assistant

## 1. Overview
Phase 17 delivers a personalized learning assistant driven by actual student profile skills, quiz assessment scores, Phase 13 technology stack validation results, and project requirements/tasks.

> **Transparency Guarantee**: When no external AI provider (`projectguard.ai.provider` / `gemini.api.key`) is active or invoked, learning paths are generated strictly using a transparent deterministic rule-based engine and clearly mark `aiProviderUsed = false` and `generationSource = "RULE_BASED"`.

## 2. Database Schema
- `learning_paths`: Stores student profile link, optional `project_id`, title, summary, `generation_source`, `ai_provider_used`, total estimated hours, completed hours, `completion_percentage`, and status.
- `learning_path_items`: Individual scheduled learning modules linked to a `learning_path`, optional `skill_id`, priority (`CRITICAL`, `HIGH`, `MEDIUM`, `LOW`), rationale (`reason`), recommended resource links/guides, milestone objective, estimated hours, start/due schedule dates, `LearningItemStatus` (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`), completion timestamp, and optional post-learning assessment score.

## 3. Recommendation & Adaptation Logic
`LearningAssistantService`:
1. Inspects `AssessmentResultRepository` for weak or `BEGINNER` scores (`< 75%`).
2. Inspects `StudentSkillRepository` for unverified or beginner declared skills.
3. Inspects Phase 13 `ProjectTechValidationRepository` (or runs live tech validation) for technologies marked `SUITABLE_WITH_IMPROVEMENT` or `NOT_RECOMMENDED` requiring upskilling hours.
4. Schedules tasks sequentially across calendar dates based on `dailyStudyHours` (`0.5`–`8.0` h/day, default `1.5`).
5. **Adaptive Refresh (`adaptLearningPath`)**: Preserves already completed learning items while recalculating pending topics and schedules from updated assessments, skills, and project changes.
6. **Progress Updates (`updateLearningItemProgress`)**: Records status transitions and optional post-learning quiz scores, dynamically recalculating completed hours and overall path completion percentage.

## 4. API Endpoints (`/api/learning-assistant`)
- `POST /api/learning-assistant/paths` — Generate a personalized learning path (`projectId` optional, `dailyStudyHours`, `startDate`).
- `GET /api/learning-assistant/paths` — List all learning paths owned by the authenticated student.
- `GET /api/learning-assistant/paths/{pathId}` — Fetch details of a single owned learning path.
- `POST /api/learning-assistant/paths/{pathId}/adapt` — Adapt/refresh an existing learning path using latest student progress.
- `PUT /api/learning-assistant/items/{itemId}` — Update item status (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`) and optional `postLearningAssessmentScore`.

## 5. Frontend Integration
- Service: `frontend/src/services/learningService.js`
- Page: `frontend/src/pages/LearningAssistant.jsx` (`/learning`)
- Navigation link added to `Navbar.jsx` (`📚 Learning`).

## 6. Security & Isolation
- Students can only view, adapt, and update learning paths belonging to their own `StudentProfile` (`AccessDeniedException` on cross-student access).

