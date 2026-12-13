# ProjectGuard — Public-Data Risk Model: Phase 1 Analysis & Architecture Design

> **Strict Separation Notice:** Public datasets are exploratory external references only (`CC BY-NC 4.0` for UCI SETAP; unverified local license for Mendeley IT Risk). Predictions from any model built on them MUST carry the exact disclaimer: **"Estimated from public IT-project data. Not a ProjectGuard-verified model."** and MUST NEVER modify, count toward, or bypass ProjectGuard's 50-verified-outcome two-class production ML gate (`ml-service/models/`).

---

## 1. Honest Feature Mapping (Public Datasets vs. ProjectGuard Entities)

No feature requiring an invented or hardcoded value is mapped.

### 1.1 Mendeley IT Project Risk Dataset (`experiments/Risk of IT project failure/it_project_dataset_risk.csv`, 5,000 rows × 30 columns)
- **Target:** `target_project_risk_class` (`low` = 3,462 [69.24%], `medium` = 1,387 [27.74%], `high` = 151 [3.02%]).
- **Excluded Outcome-Time Leakage Columns (`6`):** `schedule_delay_days`, `actual_duration_days`, `budget_overrun_pct`, `actual_budget_uah`, `deliverable_completion_pct`, `quality_score_1_5`.
- **Features Existing in BOTH Mendeley and ProjectGuard (6 features max without invention):**

| Mendeley Feature | Range / Values in Mendeley | Exact ProjectGuard Field / Source | Mapping & Honest Scale/Unit Caveat |
|---|---|---|---|
| `complexity` | `low`, `medium`, `high`, `very_high` | `Project.complexityLevel` (`ProjectComplexity`: `BEGINNER`/`EASY`, `INTERMEDIATE`/`MEDIUM`, `ADVANCED`/`HARD`) | Direct ordinal mapping (`BEGINNER/EASY -> low`, `INTERMEDIATE/MEDIUM -> medium`, `ADVANCED/HARD -> high`). `very_high` has no ProjectGuard counterpart. |
| `team_size` | `3–22` (mean `10.01`) | `StudentProfile.teamSize` (`1–20`) | Exact unit (person count). Student teams (`1–4`) sit below/at the bottom edge of Mendeley enterprise teams (`3–22`). |
| `team_avg_experience_years` | `0.5–13.6` yrs (mean `5.57`) | `MlDatasetService.extractPreviousExperience(StudentProfile)` (derived from `StudentSkill.yearsOfExperience` / `StudentProfile.previousExperience`) | Approximate granularity: Mendeley measures enterprise team mean years; ProjectGuard extracts individual student skill/profile experience (`null` if unrecorded -> imputed/flagged). |
| `planned_duration_months` | `2.3–36.0` mo (mean `13.96`) | `ProjectEffortEstimation.estimatedDurationWeeks / 4.33` or `Project.estimatedWeeks / 4.33` | Exact time unit conversion (`weeks / 4.33 -> months`). Student capstones (`~2–6` mo) sit at the lowest tail of Mendeley enterprise timelines (`2.3–36` mo). |
| `planned_effort_hours` | `1,230–100,000` hrs (mean `20,268.21`) | `ProjectEffortEstimation.totalEstimatedHours` (or `MlDatasetService.calculateEstimatedEffort(project, committedHoursPerWeek)`) | Exact unit (person-hours), but severe distribution shift: **minimum** Mendeley project is `1,230` hours vs typical student project `60–600` hours. |
| `project_type` | `software`, `cybersecurity`, `data`, `ERP`, `cloud`, `mobile`, `infrastructure` | `Project.domain.name` (keyword-normalized to matching Mendeley category, else `other` handled by `OneHotEncoder(handle_unknown="ignore")`) | Approximate domain taxonomy match only where a ProjectGuard domain keyword aligns directly. |

- **17 Mendeley Pre-Start Columns EXCLUDED (Not in ProjectGuard — cannot map without inventing values):**
  `industry`, `methodology`, `priority` (project-level), `planned_budget_uah`, `resource_utilization_pct`, `requirements_volatility_pct`, `dependency_count`, `vendor_count`, `risk_register_count` (post-registration execution state), `risk_mitigation_maturity_1_5`, `stakeholder_engagement_1_5`, `expected_change_requests` (post-start changes), `expected_team_turnover_pct`, `legacy_integration_required`, `data_quality_maturity_1_5`, `security_requirements_level_1_5`, `governance_maturity_1_5`.

### 1.2 UCI SETAP Dataset (`T1`–`T11`, `74` teams / `793` rows across intervals, `85` columns)
- Only **`1` pre-start overlap** exists: `teamMemberCount` (`3–7`) ↔ `StudentProfile.teamSize`.
- All other `81` predictors (`meetingHours*`, `codingDeliverablesHours*`, `commitCount*`, `issueCount*`) measure **in-semester weekly SFSU team execution logs**, which do not exist pre-start for a ProjectGuard student project without inventing synthetic values.
- In addition, `teamNumber`, `year`, and `semesterId` are absent from the CSVs, preventing group-aware cross-interval team splitting (`T1–T11`).
- **Decision:** UCI SETAP (`T1/T2/T6`) is NOT mapped into pre-start inference; only Mendeley's 6 strictly overlapping pre-start features are eligible for the auxiliary Public-Data Risk Model. *(SETAP metrics and license notes remain preserved and documented as an isolated teamwork-process research study under `CC BY-NC 4.0`.)*

---

## 2. Real Measured Metrics (6 Overlapping Features + Majority-Class Baseline Check)

Evaluated on reproducible stratified 80/20 holdout (`4,000` train / `1,000` test, `random_state=42`, `low=693, medium=277, high=30` in test):

### Class Imbalance
- `low`: `3,462` (`69.24%`)
- `medium`: `1,387` (`27.74%`)
- `high`: `151` (`3.02%`) — **`22.93 : 1` `low` vs `high` severe minority imbalance**.

### Measured Holdout Comparison (Strictly Overlapping 6 Features)
| Model | Test Accuracy | Beats Majority Accuracy (`69.30%`)? | Test Macro F1 | Recall: `low` / `medium` / `high` | Confusion Matrix (`[low, medium, high]`) |
|---|---|---|---|---|---|
| **MajorityBaseline** (`always low`) | `69.30%` | Baseline | `0.2729` | `1.0000` / `0.0000` / `0.0000` | `[[693, 0, 0], [277, 0, 0], [30, 0, 0]]` |
| **RandomForest (`class_weight='balanced'`)** | **`57.40%`** | **NO** (`-11.90%` below majority) | `0.3926` | `0.6407` / `0.4549` / `0.1333` (`4/30`) | `[[444, 201, 48], [116, 126, 35], [8, 18, 4]]` |
| **GradientBoosting (`balanced sample_weight`)** | **`53.30%`** | **NO** (`-16.00%` below majority) | `0.3832` | `0.6075` / `0.3646` / `0.3667` (`11/30`) | `[[421, 172, 100], [114, 101, 62], [7, 12, 11]]` |
| **GradientBoosting (unweighted)** | **`69.70%`** | Marginal (`+0.40%` vs `69.30%`, `high` recall `0%`) | `0.3079` | `0.9827` / `0.0578` / **`0.0000` (`0/30`)** | `[[681, 12, 0], [260, 16, 1], [28, 2, 0]]` |

*(For comparison, full 23-feature Mendeley experiments in `experiments/EVALUATION_REPORT.md` achieved `69.60%` test accuracy with `0/30` `high` recall for RandomForest, and `59.20%` test accuracy with `3/30` `high` recall for GradientBoosting.)*

**Honest Finding:** Neither unweighted nor class-balanced overlapping-feature models simultaneously beat the `69.30%` Majority-Class Baseline in accuracy AND reliably detect minority `high`-risk projects (`RF_balanced` drops accuracy to `57.4%` to recall `13.3%` of `high` rows; `GB_unweighted` inches `+0.4%` past majority accuracy only by recalling **`0%`** of `high`-risk rows).

---

## 3. Proposed Technical Design (Completely Separate from Production ML Gate)

1. **Storage Location (Isolated from `ml-service/models/`):**
   - Script: `ml-service/public_risk/train_public_risk.py` (reproducible CLI, `random_state=42`, reads only `experiments/Risk of IT project failure/it_project_dataset_risk.csv`, drops all 6 leakage columns and all 17 non-overlapping columns).
   - Artifacts: `ml-service/public_risk_models/public_risk_model.joblib` + `ml-service/public_risk_models/public_risk_metrics.json`.
   - Production `ml-service/models/` (`ModelRegistry`) remains untouched (`0` models, `>=50` verified outcome gate unchanged).
2. **FastAPI `ml-service` Endpoints (`app/main.py` via `app/public_risk.py`):**
   - `GET /public-risk/status`: returns availability (`true/false`), model metrics (`test_accuracy`, `majority_baseline_accuracy`, `beats_majority_baseline`, `macro_f1`, `per_class_recall`, `confusion_matrix`, `class_distribution`), overlapping `features_used`, `license_note`, and `limitations`. When the `.joblib` file is missing, returns `model_available: false`, status `"MODEL_UNAVAILABLE"`, never faking metrics or predictions.
   - `POST /public-risk/predict`: accepts strictly the overlapping ProjectGuard fields (`complexity`, `team_size`, `planned_duration_months`, `planned_effort_hours`, optional `team_avg_experience_years`, optional `project_type`). Returns `404` / `"MODEL_UNAVAILABLE"` if `.joblib` missing, or `200` with:
     - `risk_level` (`low` | `medium` | `high`)
     - `probabilities` (`{ low, medium, high }`)
     - `features_used` (values actually passed + `out_of_distribution_warnings` when student project lies outside enterprise Mendeley ranges e.g. `planned_effort_hours < 1230`)
     - `label`: `"Estimated from public IT-project data. Not a ProjectGuard-verified model."`
     - `model_metrics` (`test_accuracy`, `majority_baseline_accuracy`, `beats_majority_baseline`, `per_class_recall`, `confusion_matrix`)
     - `limitations` & `license_note`.
3. **Spring Boot Backend (`MlServiceClient`, `MlModelService`, `MlModelController`):**
   - `GET /api/ml-model/public-risk/status`
   - `GET /api/ml-model/public-risk/project/{projectId}` — extracts ONLY the existing overlapping student/project fields (`Project.complexityLevel`, `StudentProfile.teamSize`, `ProjectEffortEstimation.totalEstimatedHours` / fallback `calculatedEffort`, `estimatedDurationWeeks / 4.33`, `extractPreviousExperience`, `Project.domain.name`) in a `@Transactional(readOnly = true)` method without writing ANY DB row or modifying `ml_dataset`! Reports missing fields honestly rather than inventing values.
4. **Frontend UI (`ProjectFeasibilityPredictor.jsx`):**
   - Separate **"Public-Data IT Risk Benchmark (Non-Verified Experimental)"** card below/separate from the production feasibility result and the `X/50 verified outcomes` status pill, showing: loading state, empty/missing-inputs state, explicit `"model unavailable"` state when model artifact is absent, error state on backend failure, predicted risk level + per-class probabilities, the exact mandatory banner `"Estimated from public IT-project data. Not a ProjectGuard-verified model."`, real model accuracy vs majority baseline, per-class recall, out-of-distribution warnings, and license/limitation notes.

---

## 4. Risks & Phase 1 Verdict (`YES / NO`)

- **What Could Go Wrong:**
  1. **Out-of-domain extrapolation:** All student capstones (`~60–600h`) fall below Mendeley's minimum `1,230h` enterprise effort.
  2. **False confidence from low high-risk recall:** A `high`-risk student project may be predicted `low`/`medium` (`63%–93%` miss rate on Mendeley's `high` class depending on weighting).
  3. **Mendeley dataset provenance / unverified license & probable synthetic generation:** Requires explicit attribution/local-only disclaimer and cannot substitute for real student data.
- **Recommendation:**
  - **As an authoritative academic feasibility classifier:** **NO** — does not beat the `69.30%` majority baseline accuracy reliably and trains on out-of-domain enterprise records.
  - **As a strictly labeled, non-authoritative auxiliary benchmark (`Public-Data Risk Model`):** **YES (strictly gated with full limitations visible)** — provided it uses ONLY overlapping real features, never alters the 50-record production gate, and surfaces exact measured accuracy alongside every prediction.

