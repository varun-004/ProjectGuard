# ProjectGuard — Final Verification Report (`fix-known-errors`)

**Datasource:** `jdbc:mysql://localhost:3306/projectguard_test` | **Profile:** `default` | **ddl-auto:** `update` | `SELECT DATABASE()` = `projectguard_test` (`projectguard` untouched except Check 6 read-only `SELECT`).

| # | Check | Status | Evidence (Observed) |
| :--- | :--- | :--- | :--- |
| 1 | Stack Connectivity (5173/8080/8000) | **PASSED** | `5173->8080` login `200`; `8080 /actuator/health` `200 UP`; `8000 /health` `200 UP`; `5173->8080->8000` `/ml-model/status` `200` |
| 2 | Email/Password Auth & JWT | **PASSED*** | Wrong pass `401`, tampered JWT `401`, inactive login/JWT `401`, expired JWT `401` (`Item3AuthSecurityIntegrationTest`); *UI refresh unrun without Chrome |
| 3 | Google OAuth E2E | **UNVERIFIED** | `Login.jsx:15` targets `8080`; `/oauth2/authorization/google` `302` -> `accounts.google.com`; `Item3` verifies handler; consent needs manual test |
| 4 | RBAC & Team Sharing | **FAILED** | Cross-user/non-member `403`, shared tasks `200 (13)` pass; **Defect:** live `8080` returns `401` (not `403`) to `STUDENT` on `/api/admin/**` & `/ml-model/train` |
| 5 | Manual Task 200/201 Validation | **PARTIAL** | `POST/PUT` 200 chars -> `201/200`; 201 chars -> `400` (`"title: Task title must not exceed 200 characters"`); `ProjectRiskDashboard:215` uses `alert()` |
| 6 | Existing Task Rows (Read-Only) | **PASSED** | `projectguard.project_tasks`: ID `850` (`59` chars, proj `479`) & `856` (`56` chars, proj `479`) intact with full descriptions; `title` is `varchar(200)` |
| 7 | 24-Phase Student Journey | **PASSED** | Profile `201`, skills `200`, latest quiz `#18`, effort=roadmap=workspace (`120.0h`), log `201`, risk `31.9`, changes `APPLIED`/`REJECTED`, traceability `200`, quality `24.5%`, `15` viva Qs, PDF `%PDF-1.4` matches `NOT_READY 21.3%` |
| 8 | Public-Risk Isolation & Demo Flag | **PASSED** | Label `"Estimated from public IT-project data. Not a ProjectGuard-verified model."`; `ml_rows=10->10`, `verified=0->0`, `registry.json` unchanged; ML down returns readable msg; `HIDE_ML_TRAINING_STATUS` true/false verified |
| 9 | 9 Known Errors Status | **8 FIXED, 1 PARTIAL** | `1:FIXED 2:FIXED 3:FIXED 4:FIXED 5:FIXED 6:FIXED(skillFit=6.1) 7:FIXED 8:FIXED(120.0h)` · `9:PARTIAL` (no key leaks, `ProjectIdeaGeneratorService` still reads `projectguard.ai.*`) |
| 10 | Browser Console & Network | **UNVERIFIED** | Chrome DevTools disconnected (`DevToolsActivePort` missing); Vite proxy API calls showed zero `500`s; all 24 pages SSR-render cleanly |
| 11 | Responsive (360 / 768 / 1280px) | **UNVERIFIED** | Responsive CSS/drawer/table rules & `ui-design-system.test.mjs` pass; live Chrome pixel check pending |
| 12 | All 24 Phases Reachable | **PASSED*** | All 24 phase APIs + routes verified on `projectguard_test` + React SSR (`37/37`); *live Chrome click-through pending |
| 13 | Build & Regression Suites | **PASSED** | Backend (`projectguard_test`): **`216/216`**; Frontend: `vite build` + **`37/37`**; ML `pytest`: **`38/38`** (3 warnings) |
| 14 | Truthfulness Scan | **PARTIAL** | Zero `\|\| 85`; `AdminDashboard.jsx:473` keeps `gemini-3.5-flash`; 2 catches (`ProjectQualityDefense:59`, `ProjectReadinessReport:72`); `"Phase N"` in `ProjectPlanningRoadmap:1367-1429` & `ProjectReadinessReport:173` |

## Runtime Defect Found
- **Live Tomcat `401` instead of `403` on Admin RBAC denial:** `SecurityConfig.java:268-277` sets `defaultAuthenticationEntryPointFor(401)` without an explicit `accessDeniedHandler` or `/error` `permitAll()`. When `STUDENT` calls `/api/admin/stats`, `sendError(403)` forwards to `/error`, which `SecurityFilterChain` re-intercepts and converts to HTTP `401` empty body (`MockMvc` misses container `/error` dispatch).

## Manual Steps Required
1. **Google OAuth consent:** Open `http://127.0.0.1:5173/login` -> click **Continue with Google** -> complete consent -> confirm `/dashboard` session persists on page refresh.
2. **Live Chrome DevTools audit:** Open Chrome -> `chrome://inspect/#remote-debugging` -> enable remote debugging -> verify zero console errors and `360/768/1280px` overflow.

## Files Changed, Test Counts & Verdict
- **Files Changed:** None in `src/` during verification (added `docs/final-verification-report.md` only; untracked).
- **Test Counts:** Backend `216/216` (`projectguard_test`), Frontend `37/37` + `vite build`, ML `38/38`.
- **Remaining Issues (Priority):** (P1) Add explicit `403` `accessDeniedHandler` in `SecurityConfig.java`; (P2) Manual Google consent & Chrome viewport check; (P3) Consolidate `ProjectIdeaGeneratorService` AI key binding & replace `window.alert` task validation with inline form error.
- **Verdict:** **CONDITIONAL PASS / DEMO-READY WITH P1 SECURITY POLISH** (student 24-phase journey, ML isolation, DB integrity, and all `291` automated tests pass).

