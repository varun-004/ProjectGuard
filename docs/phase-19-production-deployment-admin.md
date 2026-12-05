# Phase 19 — Production Deployment Readiness & Platform Administration

## 1. Overview
Phase 19 provides administrators with real-time platform observability, deployment readiness checks, API latency/error monitoring, security audit logs, database backup manifest snapshots, and sanitized user lifecycle administration.

> **Secret Hygiene**: Phase 19 DTOs (`AdminUserDto`, `PlatformOverviewResponse`) and monitoring filters (`ApiMonitoringFilter`) **never** expose password hashes, raw JWT tokens, OAuth provider IDs, database credentials, or environment secret values. Only boolean configuration health indicators (`jwtSecretConfigured`, `datasourceConfigured`, `dbPasswordEnvSet`) are returned. No destructive database operations or external deployments are performed automatically.

## 2. Database Schema
- `deployment_readiness_checks`: Stores infrastructure, configuration, and security checks (`BACKEND_HEALTH`, `DB_CONNECTIVITY`, `ML_SERVICE_HEALTH`, `JWT_SECRET`, `DATASOURCE_URL`, `ML_SERVICE_URL`, `CORS_CONFIG`).
- `platform_audit_logs`: Records security denials (`401`/`403`), server errors (`5xx`), and administrative mutations (readiness check runs, backup manifest creation, user activation/deactivation, role changes).
- `database_backup_records`: Tracks manual table-count snapshot manifests (`SNAPSHOT_MANIFEST`) along with `mysqldump` guidance and documented restore steps.
- `users.is_active`: Enforced inside `CustomUserDetails.isEnabled()` so deactivated users cannot authenticate.

## 3. Backend Components
- `ApiMonitoringFilter` (`OncePerRequestFilter`, registered inside `SecurityConfig` right after `JwtAuthenticationFilter` via `FilterRegistrationBean` + `addFilterAfter`): Aggregates real request counts, error rates, and average/max per-endpoint latency in memory, and persists HTTP `401`, `403`, and `5xx` events to `platform_audit_logs`.
- `PlatformAdminService` & `PlatformAdminController` (`/api/admin/**`, guarded by `@PreAuthorize("hasRole('ADMIN')")` and `SecurityConfig` `.hasRole("ADMIN")`).
- `AdminService` & `AdminStatsResponse` updated with Phase 16–19 aggregate counters.

## 4. API Endpoints (`/api/admin`)
- `GET /api/admin/platform` — Service health checks (Backend UP, live MySQL check, live ML `/health` probe), API performance snapshot, boolean environment validation, readiness checks, recent audit logs, backup manifests, and documented restore steps.
- `POST /api/admin/deployment-checks` — Execute and persist deployment readiness checks.
- `POST /api/admin/database-backup` — Record a table-count backup manifest snapshot in `database_backup_records`.
- `GET /api/admin/audit-logs?limit=50` — Retrieve recent audit events.
- `GET /api/admin/users` — List sanitized user summaries (`AdminUserDto`).
- `PUT /api/admin/users/{id}/active?active=true|false` — Activate or deactivate a user (self-deactivation blocked).
- `PUT /api/admin/users/{id}/role?role=STUDENT|ADMIN` — Update user role (self-role change blocked).

## 5. Frontend Integration
- Service: `frontend/src/services/platformAdminService.js`
- Page: `frontend/src/pages/PlatformAdmin.jsx` (`/admin/platform`, admin-only navigation entry `🖥️ Platform Admin`).

