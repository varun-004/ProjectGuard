# Phase 21 — Requirement–Design–Implementation Traceability

## 1. Overview
Phase 21 provides end-to-end bidirectional traceability from `Requirement -> Design -> Implementation -> Test`, strictly computing coverage from persisted links without assuming any unlinked requirement is implemented or tested.

## 2. Database Schema
- `traceability_design_items` (`DES-XXX`): Architecture, database, API spec, UI, or ML design components.
- `traceability_impl_items` (`IMP-XXX`): Controllers, services, entities, frontend components, or modules with `file_or_class_ref`.
- `traceability_test_items` (`TST-XXX`): Unit, integration, E2E, or security test references with execution status (`NOT_RUN`, `PASSED`, `FAILED`).
- `traceability_links`: Unique `(project_id, student_profile_id, source_type, source_id, target_type, target_id)` edges supporting link verification (`is_verified`, `verified_by_username`, `verified_at`).

## 3. Coverage & Gap Calculation (`TraceabilityService`)
For every effective requirement:
- Inspects persisted `REQUIREMENT -> DESIGN` links, `DESIGN -> IMPLEMENTATION` links (or direct `REQUIREMENT -> IMPLEMENTATION`), and `IMPLEMENTATION -> TEST` links.
- Classifies each requirement cleanly as `NOT_DESIGNED`, `DESIGNED_ONLY`, `IMPLEMENTED_UNTESTED`, `FULLY_TRACED_UNVERIFIED`, or `FULLY_TRACED_VERIFIED`.
- Identifies exact orphan/gap lists:
  - `requirementsWithoutImplementation`
  - `untestedImplementationComponents` (implementation items with zero outgoing test links)
  - `unmappedTestCases` (tests not reachable from any requirement)
  - `unverifiedLinksCount`
- Coverage percentage = `(fullyTracedRequirements / totalRequirements) * 100`. When `totalRequirements == 0`, returns `insufficientData = true`.

## 4. API Endpoints
- `GET /api/projects/{projectId}/traceability` — Matrix, KPIs, artifacts, links, and orphan gap lists.
- `POST /api/projects/{projectId}/traceability/requirements` — Add requirement.
- `POST /api/projects/{projectId}/traceability/designs` — Add design artifact.
- `POST /api/projects/{projectId}/traceability/implementations` — Add implementation artifact.
- `POST /api/projects/{projectId}/traceability/tests` — Add test case.
- `PUT /api/traceability/tests/{testItemId}/status` — Update test execution status (`NOT_RUN`/`PASSED`/`FAILED`).
- `POST /api/projects/{projectId}/traceability/links` — Create validated bidirectional link.
- `PUT /api/traceability/links/{linkId}/verify` — Toggle link verification.
- `DELETE /api/traceability/links/{linkId}` — Remove link.

## 5. Frontend
- Service: `frontend/src/services/traceabilityService.js`
- Page: `frontend/src/pages/TraceabilityMatrix.jsx` (`/traceability`)

