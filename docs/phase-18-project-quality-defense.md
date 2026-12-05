# Phase 18 — Project Quality & Defense Preparation

## 1. Overview
Phase 18 provides structured engineering quality auditing, requirements/test/documentation verification tracking, final-year project report structuring, presentation slide outlines, and tailored Viva Q&A practice.

> **Automated vs. Manual Verification Separation**: Every checklist item carries an explicit `VerificationMode` (`AUTOMATED` or `MANUAL`). Automated checks inspect genuine database state (project requirements, Phase 13 tech validation, Phase 14 effort estimation, Phase 11 milestone/task progress, and active risk/warning mitigation). Static source-code analysis is **not** claimed; code maintainability, peer review, external test logs, and documentation inspection remain explicitly `MANUAL` items requiring student/reviewer evidence notes. Attempting to override an `AUTOMATED` item via the manual update endpoint is rejected (`BadRequestException`).

## 2. Database Schema
- `project_quality_audits`: Tracks `overall_readiness_score`, `automated_score`, `manual_score`, `readiness_grade`, verified/total requirement counts, summary, and evaluation timestamp.
- `project_quality_check_items`: Stores individual checklist entries with `category`, `title`, `description`, `verification_mode` (`AUTOMATED` / `MANUAL`), `status` (`PASSED`, `FAILED`, `PENDING`, `NEEDS_ATTENTION`), `evidence_notes`, `artifact_reference`, `verified_by_user_id`, and `verified_at`.
- `project_defense_preps`: Stores JSON report section guidance, slide deck outline, completed section keys, and computed overall preparation progress percentage.
- `project_viva_questions`: Stores project-grounded questions, category, difficulty, suggested key talking points, `student_practice_notes`, and `is_mastered`.

## 3. API Endpoints (`/api/projects`)
- `POST /api/projects/{projectId}/quality-audit` — Evaluate automated DB checks and initialize/recalculate audit scores.
- `GET /api/projects/{projectId}/quality-audit` — Retrieve the latest quality audit for an authorized project.
- `PUT /api/projects/quality-checks/{itemId}` — Update a `MANUAL` check item's status, evidence notes, or artifact reference.
- `POST /api/projects/{projectId}/defense-prep` & `GET /api/projects/{projectId}/defense-prep` — Generate or retrieve the defense prep kit and project-aware viva questions.
- `PUT /api/projects/{projectId}/defense-prep/sections` — Toggle completion state of a report section (`{ "sectionKey": "..." }`).
- `PUT /api/projects/viva-questions/{questionId}` — Save practice notes and mastery state (`isMastered`) for a viva question.

## 4. Frontend Integration
- Service: `frontend/src/services/qualityService.js`
- Page: `frontend/src/pages/ProjectQualityDefense.jsx` (`/quality`)
- Navigation link added to `Navbar.jsx` (`🎯 Quality & Defense`).

## 5. Security & Data Isolation
- Students can audit and prepare defense kits only for catalog projects assigned/accessible or their own private projects (`AccessDeniedException` otherwise).
- Updating quality check items or viva questions verifies project and profile ownership (or `ROLE_ADMIN`).

