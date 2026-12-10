# ProjectGuard ML Implementation Audit Report (Phases 9, 10, and 12)

**Audit Scope:** Phases 9 (Dataset Pipeline), 10 (Model Training, Evaluation, Registry & Prediction), and 12 (Outcome Collection, Evaluation Assistance, Verification & Governance)  
**Initial Audit Date:** 2026-12-07  
**Step C1 Remediation Completed:** 2026-12-08  
**Workspace:** `E:\ProjectGuard`  
**Constraint Compliance:** Preserved existing Phase 9/10/12 architecture and `MIN_TRAINING_RECORDS = 50` gate. Zero existing MySQL records were modified (`9` untouched rows), zero training labels were fabricated, and zero real models were trained or activated (`ml-service/models/` remains empty).

---

## Executive Summary & Final Verdict

### **Updated Final Verdict (Post-Step C1): `NOT READY — CODE & PIPELINE REMEDIATED; BLOCKED ON REAL DATA COLLECTION (0 / 50 VERIFIED RECORDS)`**

*(Initial pre-correction audit verdict on 2026-12-07 was `NOT READY` due to critical code/integration bugs and zero validated training data.)*

All **9 prioritized code, integration, scientific, and evaluation defects** identified in the audit have been **fixed, regression-tested, and committed** in isolated commits (`0324340`..`1b8df3c` on branch `step-b-journey`).

| Verification Suite (Post-Step C1) | Command | Result |
|---|---|---|
| **Python ML Service Suite** | `ml-service/.venv312/Scripts/python.exe -m pytest -v` | **`30 passed`** (`0 failed`) |
| **Spring Boot Backend Full Suite** | `backend/mvnw.cmd test` | **`159 run, 0 failures, 0 errors, 0 skipped`** |
| **React Frontend Build** | `frontend/npm run build` | **`vite build` succeeded cleanly** |
| **Production Model Registry (`ml-service/models/`)** | Directory inspection | **Empty (`0` models, no model trained/activated)** |

### Step C1 Summary of Implemented Corrections (1–9)

| # | Commit | Summary of Remediation | Status |
|---|---|---|---|
| **1** | `0324340` | Fixed Java `MlDatasetRecordDto` → Python `RecordInput` serialization compatibility (`MlServiceClient.toPythonRecordPayloads` snake_case mapping + `AliasChoices` in `main.py` across `RecordInput`, `DatasetBatchRequest`, `ModelTrainRequest`) with end-to-end Java `HttpServer` + FastAPI tests. | **FIXED** |
| **2** | `bdf47af` | Fixed `POST /model/train` empty-list handling (`if request.records is not None:`) so explicit `records=[]` from empty DB returns `TRAINING_BLOCKED` (`available_records=0`) instead of silently falling back to disk CSV (`ml-service/data/projectguard_ml_dataset.csv`). | **FIXED** |
| **3** | `7d92b20` | Separated `student_profiles.available_time_weeks` (timeline weeks) from `available_hours_per_week` (`MlDatasetService.submitProjectOutcome`, `MlDatasetService.findCommittedHoursPerWeek`, `MlModelService`, `ProjectRiskAnalysisService`, `EffortEstimationService`, `ProjectFeasibilityPredictor.jsx`). | **FIXED** |
| **4** | `253a8d9` | Enforced leak-free `StratifiedGroupKFold` (`stratified_group_train_test_indices` in `dataset_splitter.py` & `model_trainer.py`) respecting `student_profile_id`, guaranteeing both classes appear in both splits and blocking single-student/unstratifiable splits. | **FIXED** |
| **5** | `517264a` | Added `@Transactional(readOnly = true)` to `MlModelService.predictProjectFeasibilityForStudent` plus non-transactional `@SpringBootTest` verification (`Phase12PredictionLazyInitializationIntegrationTest`), resolving `LazyInitializationException` under `open-in-view: false`. | **FIXED** |
| **6** | `2680c0a` | Removed silent hardcoded prediction defaults (`2.0`, `5.0`, `2.5`, `4`, `3`, `0.0`, `120.0`) in `MlModelService.predictProjectFeasibilityForStudent`, mapped `BEGINNER/INTERMEDIATE/ADVANCED` via `ProjectComplexity.fromStringOrNull`, added `missingFeatures` + `INSUFFICIENT_PROFILE_DATA` handling without calling `/model/predict` on missing features, and rendered `Not recorded` cleanly in UI. | **FIXED** |
| **7** | `0fce724` | Fixed `confusion_matrix(..., labels=[0, 1])` and `classification_report(..., labels=[0, 1])`, switched probability lookup to `classes_.index(1)` in `model_trainer.py` & `model_predictor.py`, added `compute_sample_weight("balanced", y_train)` to `GradientBoosting`, added `f1_macro` & per-class metrics, and fixed `select_best_model` (`f1_macro -> f1_weighted -> roc_auc -> accuracy`). | **FIXED** |
| **8** | `76f5ed5` | Deduplicated descending `AssessmentResult` history via `extractLatestAssessmentsBySkill` (fixing `calculateStudentSkillLevel`, `calculateSkillGap`, `calculateTechnologyFamiliarity` + penalizing unknown project technologies `1.0`), scoped fallback effort logs via `sumHoursSpentByProjectIdAndStudentProfileId`, validated `finalCompletionStatus`, blocked incomplete snapshot approval in `verifyProjectOutcome` & `recordActualOutcome` (with anti-self-verification parity), fixed `getOutcomeEvaluationAssistance` null-timeline/effort/features checks, and aligned `[1..20]` team size / `[0..50]` experience / `>= 1.0` effort bounds across Java & Python. | **FIXED** |
| **9** | `1b8df3c` | Regularized small-sample RF/GBM defaults (`max_depth=5/min_samples_leaf=3`, `n_estimators=60/lr=0.05/max_depth=2/min_samples_leaf=3`), added CV summary on `X_train`, enforced minimum model quality gate (`TRAINING_QUALITY_REJECTED` blocks activating degenerate/majority-collapsed models), and implemented order-invariant SHA-256 `dataset_fingerprint` generation persisted in `metadata.json` and surfaced via `/model/status`. | **FIXED** |

### Original Pre-Correction Findings Summary (Historical Baseline, 2026-12-07)

Prior to Step C1 remediation, inspection revealed the following critical blockers (items 2–5 below are now fixed; **item 1 remains blocked on real verified data collection**):
1. **Zero Authentic Training Data:** MySQL `ml_dataset` currently contains **9 total rows**, of which **0 are `VALIDATED`**, **0 are `FEASIBLE`**, and **0 are `NOT_FEASIBLE`** (`5 PENDING`, `3 SUBMITTED_FOR_VERIFICATION`, `1 INCOMPLETE`). Of the 9 rows, 6 (`id=28, 31, 36–39`) are QA/E2E test artifacts, 2 (`id=8, 9`) have `NULL` features, and 1 (`id=28`) has corrupted requirement/achievement counts (`2` initial requirements vs `14` achieved).
2. **Critical Integration Bug (`RecordInput` Drops All Java Records to `None`):** Spring Boot sends `MlDatasetRecordDto` in camelCase (`studentSkillLevel`, `actualOutcome`, etc.) to Python `POST /dataset/pipeline/run` and `POST /model/train`, while FastAPI's `RecordInput` (`ml-service/app/main.py:35-48`) only accepts snake_case without `AliasChoices`. Verified at runtime: every field of a Java DTO deserializes to `None`, causing Python to discard **100% of records sent from Spring Boot**—and when `trainingRecords` is empty (`[]`), `/model/train` falls back to reading a stale 2-row sample CSV (`ml-service/data/projectguard_ml_dataset.csv`).
3. **Student Data Leakage in Training (`model_trainer.py:307`):** Although Phase 9 implemented group-aware splitting (`app/dataset_splitter.py`) and passed `studentProfileId` from Java, Phase 10 (`run_training_pipeline`) bypasses `split_dataset` entirely and uses ungrouped `sklearn.model_selection.train_test_split(..., stratify=y)`. Multiple projects by the same student leak across train and test sets.
4. **Feature Unit Mixing & Serving Crashes:** `student_profiles.available_time_weeks` (project timeline in **weeks**) is mistakenly fed into `available_hours_per_week` (**hours/week**) in `MlDatasetService.submitProjectOutcome` (`:298`), `MlModelService.predictProjectFeasibilityForStudent` (`:182`), and `ProjectFeasibilityPredictor.jsx` (`:78`). Furthermore, `MlModelService.predictProjectFeasibilityForStudent` lacks `@Transactional(readOnly = true)`, causing `LazyInitializationException` on lazy `StudentProfile.studentSkills` under `spring.jpa.open-in-view: false`, and silently fabricates non-null default features (`2.0`, `5.0`, `2.5`, `4`, `3`, `120.0`) at inference time.
5. **Evaluation & Statistical Reliability Gaps:** `confusion_matrix(y_test, y_pred)` omits `labels=[0, 1]` (breaking UI indexing on single-class test sets); `GradientBoostingClassifier` lacks class-imbalance weighting; both trees lack cross-validation and regularization for small-sample regimes; models auto-activate even with poor minority-class recall; and `N = 50` with `MIN_CLASS_COUNT = 5` yields only **1 minority-class sample** in a 20% test split (`10` rows total).

---

## 1. Actual Dataset Counts & Training Readiness

Observed directly from MySQL database `projectguard` (`ml_dataset`, 2026-12-07) and disk files:

### 1.1 MySQL `ml_dataset` Inventory

| Metric | Observed Count | Details |
|---|---:|---|
| **Total rows in `ml_dataset`** | **9** | `id`s `1, 8, 9, 28, 31, 36, 37, 38, 39` |
| `PENDING` / `PENDING_OUTCOME` | **5** | `id=1` (`user6`), `id=36, 37, 38, 39` (`stepb_s1_*` QA runs) |
| `SUBMITTED_FOR_VERIFICATION` / `PENDING_OUTCOME` | **3** | `id=8` (`user4`), `id=28` (`test_student_a`), `id=31` (`pg_e2e_*`) |
| `INCOMPLETE` / `PENDING_OUTCOME` | **1** | `id=9` (`user4`, missing `available_hours_per_week` & `estimated_effort`) |
| **`VALIDATED` (training-eligible)** | **0** | **0% complete vs minimum gate** |
| `FEASIBLE` outcomes | **0** | None verified |
| `NOT_FEASIBLE` outcomes | **0** | None verified |
| `REJECTED` records | **0** | None |

### 1.2 Row-Level Data Quality Inspection (`ml_dataset`)

| `id` | Student (`username`) | Source | Features Complete? | Anomaly / Authenticity Finding |
|---:|---|---|---|---|
| `1` | `user6` (`sp=590`) | `PROJECT_REGISTRATION` | Yes (`hrs=15, effort=90`) | Pre-test registration row; no outcome submitted yet (`PENDING_OUTCOME`) |
| `8` | `user4` (`sp=7`) | `AI_GENERATION` | **No** (`available_hours_per_week=NULL`, `estimated_effort=NULL`) | Currently in `SUBMITTED_FOR_VERIFICATION` (`PARTIALLY_COMPLETED`, `120h`, `5/11` reqs, `4/5` features, `+15d` variance, `label_evidence="it is good"`). Because 2 snapshot features are `NULL`, approving it flips `validation_status` to `INCOMPLETE` despite `outcome_status=FEASIBLE/NOT_FEASIBLE`. |
| `9` | `user4` (`sp=7`) | `AI_GENERATION` | **No** (`available_hours_per_week=NULL`, `estimated_effort=NULL`) | Correctly marked `INCOMPLETE`. Same student `student_profile_id=7` as `id=8` (demonstrates multi-project student grouping requirement). |
| `28` | `test_student_a` (`sp=1383`) | `PROJECT_REGISTRATION` | Yes (snapshot complete) | **Synthetic E2E test data** (`"TEST DATA: Synthetic E2E outcome submission..."`). Impossible counts: `number_of_requirements=2` vs `requirements_achieved=14`, `number_of_features=1` vs `features_completed=4`. |
| `31` | `pg_e2e_261205071540` (`sp=1452`) | `PROJECT_REGISTRATION` | Yes (snapshot complete) | **Synthetic E2E test data** (`"TEST DATA (Synthetic): Industrial Predictive Maintenance..."`), `COMPLETED`, `5/11` reqs (`45.5%`), `120h` vs `210h` est. |
| `36–39` | `stepb_s1_*` (`sp=1589..1592`) | `PROJECT_REGISTRATION` | Yes (`hrs=15, effort=180`) | **Automated UI QA test records** on identical cloned catalog template projects (`Track`, `Track 2`, `Track 3`, `Track 4`, IDs `429, 431, 433, 435`). All 4 share nearly identical feature vectors (`skill_gap=25, complexity=MEDIUM, team=2, hrs=15, reqs=9, feats=4, exp=2, effort=180`). |

### 1.3 Local Disk CSV & Registry State (`ml-service/`)

- `E:\ProjectGuard\ml-service\data\projectguard_ml_dataset.csv`: Contains **2 hardcoded placeholder sample rows** (`3.5,2.3,Hard,...,FEASIBLE` and `2.5,3.2,Hard,...,NOT_FEASIBLE`), **not** exported from MySQL, and uses mixed case `'Hard'`.
- `E:\ProjectGuard\ml-service\models\`: **Empty** (`0` versions, no `active_version.txt`).
- Read-only `pytest -v` in `ml-service/.venv312`: `20 passed` (testing in-memory synthetic fixtures with snake_case dicts; does **not** exercise Java camelCase JSON integration).

---

## 2. Correct Implementations Observed

1. **Zero Silent Synthetic Training Labels:** `MlDatasetService.recordDatasetSnapshot` (`MlDatasetService.java:144-148`) sets `outcomeStatus = PENDING_OUTCOME`, `actualOutcome = null`, and `validationStatus = PENDING` / `INCOMPLETE`. No synthetic rows are ever auto-labeled in MySQL.
2. **Pre-Execution Snapshot Preservation:** `MlDatasetService.submitProjectOutcome` (`:294-305`) preserves the existing 10 baseline features when a student already registered the project prior to execution, preventing post-execution telemetry from overwriting baseline inputs in that happy path.
3. **Training Gate Enforcement:** Both backend governance (`MlDatasetService.getDatasetQualityGovernance`, `:635-666`) and Python trainer (`model_trainer.py:40-86`, `MIN_TRAINING_RECORDS = 50`) hard-block training when `< 50` verified rows exist or either class is missing.
4. **Honest No-Model Fallback Behavior:** `ModelPredictor.predict` (`model_predictor.py:174-184`), `ModelRegistry.get_model_status` (`model_registry.py:182-192`), and `MlModelService.predictProjectFeasibilityForStudent` (`MlModelService.java:298-306`) explicitly return `NO_MODEL` / `MODEL_TRAINING_PENDING` (`prediction=null, probability=null`) when no trained model exists.
5. **No Unnecessary Numerical Scaling for Tree Models:** `dataset_preprocessor.py:24-41` applies ordinal encoding (`EASY=0, MEDIUM=1, HARD=2`, `FEASIBLE=1, NOT_FEASIBLE=0`) and passes raw numerical magnitudes directly to Random Forest and Gradient Boosting.
6. **Student Self-Verification Blocked in `verifyProjectOutcome`:** `MlDatasetService.java:355-359` enforces `ADMIN` role and rejects verifier ID == submitter user ID. `MlModelController.java:72-106` protects `/train`, `/metrics`, `/versions`, and `/activate` with `@PreAuthorize("hasRole('ADMIN')")`.
7. **Deterministic Baseline Seed & Explainability Disclaimer:** `RANDOM_STATE = 42` is consistently fixed across splitter and estimators, and `model_predictor.py` + `MlModelService` include clear non-guarantee disclaimers.

---

## 3. Confirmed Problems (Code, Integration & Scientific Bugs)

### 3.1 [CRITICAL] Java `MlDatasetRecordDto` vs FastAPI `RecordInput` Schema Mismatch
- **Locations:** `backend/.../dto/mldataset/MlDatasetRecordDto.java`, `ml-service/app/main.py:35-48`, `ml-service/app/main.py:321-333`.
- **Defect:** `MlDatasetRecordDto` lacks `@JsonProperty` snake_case annotations, so `MlServiceClient.triggerPipeline()` and `triggerModelTraining()` serialize records using camelCase keys (`studentSkillLevel`, `actualOutcome`, `studentProfileId`, etc.). Meanwhile, FastAPI `RecordInput` omits `validation_alias=AliasChoices(...)` (even though `PredictionRequest` at line 213 uses it!).
- **Observed Result:** Tested directly via Python: `RecordInput(**camel_case_dto).model_dump()` produces **`None` for all 13 fields**. When Spring Boot triggers `/dataset/pipeline/run` or `/model/train` with verified DB records, Python drops 100% of them as invalid (`available_records = 0`).
- **Compounding Bug (`main.py:323-333`):** When Java sends an empty list (`records = []`), `if request.records and len(request.records) > 0:` evaluates to `False`, so FastAPI silently falls back to reading `ml-service/data/projectguard_ml_dataset.csv` from disk instead of rejecting training on an empty MySQL dataset!

### 3.2 [CRITICAL] Data Leakage: `model_trainer.py` Bypasses Group-Aware Splitting
- **Locations:** `ml-service/app/model_trainer.py:275,307-309` vs `ml-service/app/dataset_splitter.py:69-80`.
- **Defect:** Phase 9 implemented `split_dataset(..., group_col="student_profile_id")` specifically to avoid student leakage, and `MlDatasetRecordDto` includes `studentProfileId` and `projectId`. However, Phase 10 `run_training_pipeline()` does **not** import or call `split_dataset`; it directly runs `train_test_split(X, y, test_size=test_size, random_state=RANDOM_STATE, stratify=y)`.
- **Impact:** Any student with 2+ verified projects (already occurring in MySQL: `user4` has `id=8, 9`) has their correlated profile features (`student_skill_level`, `previous_experience`, `team_size`) split across both training and test sets, artificially inflating evaluation metrics.
- **Secondary Defect in `dataset_splitter.py:69-80`:** When `group_col` *is* used, `split_dataset` performs an unstratified random shuffle of groups, allowing `test_df` to contain **0 examples of one class**, or **100% of records in `test_df` and 0 in `train_df`** if `len(groups) == 1`, while still returning `is_ready_for_training = True`.

### 3.3 [CRITICAL] Unit Semantic Corruption (`availableTimeWeeks` Used as `available_hours_per_week`)
- **Locations:**
  - `backend/.../service/MlDatasetService.java:298` (inside `submitProjectOutcome` fallback snapshot)
  - `backend/.../service/MlModelService.java:181-183` (inside `predictProjectFeasibilityForStudent`)
  - `frontend/src/pages/ProjectFeasibilityPredictor.jsx:78` (What-If form initialization)
- **Defect:** `student_profiles.available_time_weeks` measures total project duration in **weeks** (values `6–24` in DB), NOT weekly hours (`available_hours_per_week`). Passing `availableTimeWeeks` as `available_hours_per_week` corrupts both `available_hours_per_week` and `estimated_effort = project.estimatedWeeks * availableHoursPerWeek` (`weeks * weeks`), producing severe train-serve skew vs registration rows (which prompt `"Avail Hrs/Wk"`).

### 3.4 [HIGH] `LazyInitializationException` & Fabricated Feature Defaults in Live Inference
- **Locations:** `backend/.../service/MlModelService.java:154-200`, `backend/.../resources/application.yml:23`.
- **Defect 1 (Runtime HTTP 500):** `application.yml` sets `spring.jpa.open-in-view: false`, yet `predictProjectFeasibilityForStudent` has no `@Transactional(readOnly = true)` annotation. Accessing `profile.getStudentSkills()`, `project.getRequiredSkills()`, and `project.getProjectTechnologies()` fails outside a Hibernate session with `LazyInitializationException` (previously observed as HTTP 500 in live testing).
- **Defect 2 (Silent Feature Fabrication):** Unlike `MlDatasetService.recordDatasetSnapshot` (which preserves `null` and flags `INCOMPLETE`), `MlModelService` lines 167–198 silently substitute hardcoded defaults (`skillLevel=2.0`, `skillGap=5.0`, `techFam=2.5`, `reqs=4`, `feats=3`, `prevExp=0.0`, `effort=120.0`) without notifying the user or blocking unreliable predictions.

### 3.5 [HIGH] Confusion Matrix Bug & Unsafe Metric Assumptions
- **Location:** `ml-service/app/model_trainer.py:186` and `frontend/src/pages/MlModelManagement.jsx:330-358`.
- **Defect:** `confusion_matrix(y_test, y_pred)` does **not** pass `labels=[0, 1]`. If `y_test ∪ y_pred` ever contains only one class (e.g., all `FEASIBLE` under group split or extreme imbalance), sklearn returns a **`1x1` matrix `[[n]]`**, which the UI displays under **`True Negative (NOT_FEASIBLE)`** while defaulting `[0][1]`, `[1][0]`, `[1][1]` to `0`.
- **Other Metric Issues:**
  - `select_best_model` (`model_trainer.py:237-255`) documents tie-breaking by `ROC-AUC, then accuracy`, but **never breaks ties by accuracy** (`if f1 > best_f1 or (f1 == best_f1 and auc > best_auc)`).
  - `eval` optimizes exclusively for `f1_weighted`, which under 90/10 class imbalance rewards predicting only the majority class (`accuracy=0.90, f1_weighted=0.85, recall(NOT_FEASIBLE)=0.00`).
  - `predict_proba(X)[:, 1]` in `model_trainer.py:181` and `model_predictor.py:198` hardcodes column index `1` instead of looking up `list(clf.classes_).index(1)`.

### 3.6 [HIGH] Label & Evaluation Assistance Logic Bugs (Phase 12)
- **Location:** `backend/.../service/MlDatasetService.java:313-318, 378-380, 432-484`.
- **Defects:**
  1. **Cross-project effort leak:** When `request.getActualEffortHours()` is omitted in `submitProjectOutcome` (`:314`), `effortLogRepository.sumHoursSpentByStudentProfileId(profile.getId())` sums effort logs across **all projects** owned by the student, not just `projectId`.
  2. **Missing submission fields auto-pass evaluation checklist:** In `getOutcomeEvaluationAssistance`:
     - `timelineVarianceDays == null` -> `timePass = true` (`:456`).
     - `actualEffortHours == null` or `estimatedEffort == null` -> `effortRatio = 1.0` -> `effortPass = true` (`:445-459`).
     - `featuresCompletionRate` (`featRate`) is computed (`:440`) but **ignored** in both `checklist` and `suggestedOutcome` (`:471`).
     - `finalCompletionStatus` is an unvalidated free-text string; `"PARTIALLY_COMPLETED"` (and any typo other than `"ABANDONED"`/`"FAILED"`) passes `statusPass = true` (`:465`).
     - `requirementsAchieved > numberOfRequirements` (observed in DB row `id=28`: `14` vs `2`) is clamped to `100.0%` without flagging snapshot/project mismatch.
  3. **Inconsistent verification vs validation state:** `verifyProjectOutcome` (`:380`) writes `actualOutcome = "FEASIBLE"`, `outcomeStatus = FEASIBLE`, and `validationStatus = INCOMPLETE` when snapshot features are incomplete (like `id=8`), rather than rejecting/requiring snapshot completion prior to verification.
  4. **Inconsistent feature-extraction behavior across Features 1, 2, 6, 7, 8, and 10:**
     - `calculateStudentSkillLevel` (`:1010-1025`) loops `assessments` in `CreatedAtDesc` order without deduplication, causing **older** attempts for the same skill to overwrite and compound `0.75 * older + 0.25 * (0.75 * newer + 0.25 * declared)`.
     - `calculateTechnologyFamiliarity` (`:1132`) loops `CreatedAtDesc` without break, letting the **oldest** assessment overwrite newer scores; furthermore, technologies in `project_technologies` for which the student has zero skills are silently omitted (`if (!compScores.isEmpty())`) instead of penalized (`1.0`), inflating familiarity for multi-tech projects.
     - `calculateNumberOfRequirements` (`:1185-1194`) and `calculateNumberOfFeatures` (`:1204-1210`) count comma-separated prose clauses (`split("[,;\\n•\\r]+")`), causing noisy values (`2` vs `14`), and `getRequirements().size()` changes over time if Phase 20/21 requirements are added before outcome submission.
     - `calculateEstimatedEffort` (`:1250`) uses `estimatedWeeks * availableHoursPerWeek` (single-person weekly capacity, collinear with `availableHoursPerWeek`, ignoring `team_size` and Phase 14 `ProjectEffortEstimation`).

---

## 4. Missing Validations & Pipeline Discrepancies

1. **Three Contradictory Training Readiness Thresholds:**
   - Java Governance (`MlDatasetService.getDatasetQualityGovernance:637`): allows **`feasible >= 1` and `notFeasible >= 1`** (`49:1` imbalance allowed!).
   - Java Split Report (`MlDatasetService.getSplitReport:967`): `total >= 10 && feasible >= 2 && notFeasible >= 2` (and ignores `validationStatus == VALIDATED`!).
   - Python Splitter (`dataset_splitter.py:15-16`): `MIN_RECORDS = 10`, `MIN_PER_CLASS = 2`.
   - Python Trainer (`model_trainer.py:20-21`): `MIN_TRAINING_RECORDS = 50`, `MIN_CLASS_COUNT = 5`.
2. **Zero Duplicate/Clone Feature Detection in Python:** `validate_dataframe()` and `run_training_pipeline()` accept identical rows or cloned project templates (like `id=36–39` `Track 1–4`) across train and test splits without flagging or deduplicating.
3. **Missing Validation Bounds in Backend/Python:**
   - `team_size` has no upper bound (`1–20`? `10000` passes).
   - `previous_experience` has no upper bound (`1000.0` passes backend & Python validation).
   - `estimated_effort` has upper inconsistency: Python `dataset_validator.py:147` checks `> 0.0` (`0.5` passes!), whereas `model_predictor.py:35` checks `>= 1.0`.
   - `finalCompletionStatus` lacks enum validation (`COMPLETED`, `PARTIALLY_COMPLETED`, `ABANDONED`, `FAILED`).
   - `requirementsAchieved` / `featuresCompleted` can exceed `numberOfRequirements` / `numberOfFeatures` or exist alongside `PARTIALLY_COMPLETED` without warnings.
   - `POST /api/ml-dataset/{id}/outcome` (`recordActualOutcome`) lacks the self-verification block and verifier audit fields (`verifiedBy`, `verifiedAt`) present in `verifyProjectOutcome`.
4. **Post-Hoc Leakage in Unregistered Submissions:** If a student submits an outcome without an initial registration snapshot (`existingOpt.isEmpty()`), `recordDatasetSnapshot` snapshots *current* post-execution skills/assessments/requirements at submission time rather than requiring a pre-execution baseline.
5. **Test Data Contamination Risk:** `ml_dataset` mixes QA/E2E rows (`id=28, 31, 36–39`) in the same production table without an `is_test_data` flag or workspace isolation.

---

## 5. ML Risks (Algorithmic, Evaluation & Operational)

| Risk Area | Severity | Description |
|---|---|---|
| **Student & Template Leakage** | Critical | `model_trainer.py` uses row-level `train_test_split` rather than student-group (`StratifiedGroupKFold` / `GroupShuffleSplit`) and doesn't control for shared catalog project clones (`Track 2/3/4`). |
| **Overfitting on Small `N`** | High | `RandomForestClassifier(max_depth=None, min_samples_leaf=1)` and `GradientBoostingClassifier(n_estimators=100, lr=0.1)` with zero CV or early stopping can memorize ~40 training samples (`N=50`) with 10 features. |
| **Minority-Class Collapse in GBM** | High | `train_gradient_boosting` applies no `sample_weight` for class imbalance. Under `45:5` imbalance + `f1_weighted` selection, GBM may score zero recall on `NOT_FEASIBLE` while beating or tying RF on weighted metrics. |
| **Auto-Activating Uncalibrated / Poor Models** | High | `main.py:382` sets `activate=True` unconditionally with zero minimum performance floor (`macro_f1`, minority recall, Brier/log-loss, or baseline dummy comparison) and zero probability calibration (`CalibratedClassifierCV`). |
| **High-Variance Single Holdout** | High | A single 20% test split at `N=50` evaluates only **10 test examples** (with `1` minority example at minimum class count), giving a ~±25–31% binomial error margin at 95% confidence. |
| **Missing `dataset_fingerprint` & Model Provenance** | Medium | `metadata.json` never hashes the training dataset (`dataset_fingerprint` is always `None`), nor records `student_profile_id` split assignments or exact feature extraction versions. |
| **Collinear / Ambiguous Effort Feature** | Medium | `estimated_effort = estimated_weeks * available_hours_per_week` is deterministically dependent on `available_hours_per_week` and conflated with team vs solo effort. |
| **FastAPI Unauthenticated Direct Surface** | Medium | FastAPI `/model/train`, `/model/activate/{v}`, and `/model/predict` lack shared-secret / service auth headers if ever exposed beyond localhost (`model_predictor.py:8`). |

---

## 6. Assessment of the 50-Record Training Threshold (Audit Item 10)

**Question:** *Is the current 50-record threshold (`MIN_TRAINING_RECORDS = 50`, `MIN_CLASS_COUNT = 5`) sufficient?*

**Answer: Insufficient for reliable production generalization; acceptable ONLY as a minimal development/pipeline verification threshold if paired with cross-validation and balanced classes.**

Quantitative justification for `10` input features (`d = 10`):
1. **Test Set Statistical Power:** At `N = 50` and an `80/20` split, the test set has **`10` samples**. Under `MIN_CLASS_COUNT = 5`, the test set contains **`1` minority sample and `9` majority samples**. A single prediction flip alters minority recall between `0%` and `100%` and ROC-AUC substantially; binomial 95% confidence intervals around an 80% accuracy estimate span **~50% to ~97%**.
2. **Events Per Variable (EPV):** Classical tabular classification rules-of-thumb require `10–20` minority-class outcomes per predictor (`10 * 10 = 100` minority events minimum for unregularized models, or ~`100–200` balanced records for regularized depth-limited trees / logistic baselines). At `N = 50` with `5` minority examples, there are **`0.5` minority events per feature** (`4` in train).
3. **Recommended Thresholds:**
   - **Development / Integration Gate:** `N >= 50` **only** with stronger balance (`>= 15` of *both* `FEASIBLE` and `NOT_FEASIBLE`, i.e., `min_class_count >= 15` instead of `5`), evaluated via **5-fold `StratifiedGroupKFold`** rather than a single 10-row split.
   - **Production / Reliable Generalization Gate:** **`>= 150–200` validated unique `(student, project)` records** with **`>= 40–50` examples per class**, grouped cross-validation (`StratifiedGroupKFold`), and a **strict performance floor** (e.g., `macro_f1 >= 0.65`, minority recall `>= 0.50`, and `ROC-AUC > 0.65` above majority-class baseline) before `activate=True`.

---

## 7. Required Corrections Checklist (Prioritized)

### P0 — Blocking Before Any Training Can Execute Correctly
1. **Fix DTO Schema Compatibility (`main.py` & `MlDatasetRecordDto.java`):** **[RESOLVED in `0324340` & `bdf47af`]**
   - Added `MlServiceClient.toPythonRecordPayloads` snake_case serialization + `validation_alias=AliasChoices(...)` in `ml-service/app/main.py`.
   - Removed the empty-list fallback to `data/projectguard_ml_dataset.csv` inside `POST /model/train` when `request.records` is explicitly supplied as `[]`.
2. **Enforce Student-Group Stratified Splitting in Training (`model_trainer.py` & `dataset_splitter.py`):** **[RESOLVED in `253a8d9`]**
   - Replaced `train_test_split(..., stratify=y)` in `model_trainer.py` with leak-free `StratifiedGroupKFold` (`stratified_group_train_test_indices`) grouped by `student_profile_id` ensuring both outcome classes appear in both train and test splits and blocking 1-student/unstratifiable splits.
3. **Fix `availableTimeWeeks` vs `available_hours_per_week` Unit Bug:** **[RESOLVED in `7d92b20`]**
   - Removed `profile.getAvailableTimeWeeks().doubleValue()` from `MlDatasetService.submitProjectOutcome`, `MlModelService.predictProjectFeasibilityForStudent`, `ProjectRiskAnalysisService`, `EffortEstimationService`, and `ProjectFeasibilityPredictor.jsx`.
4. **Fix `LazyInitializationException` & Feature Fabrication in `MlModelService.predictProjectFeasibilityForStudent`:** **[RESOLVED in `517264a` & `2680c0a`]**
   - Annotated `predictProjectFeasibilityForStudent` with `@Transactional(readOnly = true)` (verified via non-transactional `Phase12PredictionLazyInitializationIntegrationTest`).
   - Removed silent hardcoded defaults (`2.0`, `5.0`, `2.5`, `4`, `3`, `0.0`, `120.0`); missing inputs remain `null` and return `"INSUFFICIENT_PROFILE_DATA"` / `"MODEL_TRAINING_PENDING"` honestly with `missingFeatures`.

### P1 — Scientific, Metric & Verification Correctness
5. **Fix Confusion Matrix & Class Metrics (`model_trainer.py` & `model_predictor.py`):** **[RESOLVED in `0fce724`]**
   - Enforced `labels=[0, 1]` on `confusion_matrix` & `classification_report`, resolved positive-class index via `classes_.index(1)`, added `f1_macro` & per-class metrics, and fixed `select_best_model` tie-breaking (`f1_macro -> f1_weighted -> roc_auc -> accuracy`).
6. **Regularize Small-Sample Models, Balance GBM & Enforce Quality Gate (`model_trainer.py`, `main.py`, `MlModelManagement.jsx`):** **[RESOLVED in `0fce724` & `1b8df3c`]**
   - Added `compute_sample_weight("balanced", y_train)` to `GradientBoostingClassifier.fit(...)`.
   - Bounded tree complexity (`RandomForestClassifier(max_depth=5, min_samples_leaf=3)` and `GradientBoostingClassifier(n_estimators=60, learning_rate=0.05, max_depth=2, min_samples_leaf=3, subsample=0.8)`), computed training CV summary metrics, and enforced minimum evaluation quality floor (`TRAINING_QUALITY_REJECTED`) before activation.
7. **Fix Feature Calculations, Effort Scoping & Bounds (`MlDatasetService.java`, `TaskEffortLogRepository.java`, `dataset_validator.py`, `model_predictor.py`):** **[RESOLVED in `76f5ed5`]**
   - Deduplicated `OrderByCreatedAtDesc` assessments via `extractLatestAssessmentsBySkill` so latest attempt per skill wins; unfamiliar required technologies in `project_technologies` score `1.0`.
   - Scoped `submitProjectOutcome` fallback effort aggregation strictly to `(projectId, studentProfileId)`.
   - Aligned validation bounds (`team_size` `[1, 20]`, `previous_experience` `[0.0, 50.0]`, `estimated_effort >= 1.0`).
8. **Harden Outcome Verification, SHA-256 Fingerprinting & Integration Tests:** **[PARTIALLY RESOLVED in `76f5ed5` & `1b8df3c`; DATA HYGIENE REMAINS OPEN]**
   - **[DONE]** Validated `finalCompletionStatus`, included `featuresCompletionRate`, disallowed auto-passing `null` timeline/effort, blocked `verifyProjectOutcome` & `recordActualOutcome` on incomplete snapshots (with anti-self-verification parity).
   - **[DONE]** Computed order-invariant SHA-256 `dataset_fingerprint` inside `model_trainer.py`, saved into `metadata.json`, and surfaced via `/model/status` and `MlModelManagement.jsx`.
   - **[DONE]** Added Java ↔ FastAPI serialization integration tests and unit/integration coverage across Java & Python suites.
   - **[OPEN — REQUIRES ADMIN/OPS ACTION]** Collect `>= 50` authentic verified outcomes (`>= 150–200` recommended for production generalization with balanced classes), and quarantine/archive pre-existing QA rows (`id=28, 31, 36–39`), incomplete rows (`id=8, 9`), and placeholder disk CSV (`ml-service/data/projectguard_ml_dataset.csv`). Note also remaining low/medium architectural risks: collinearity between `estimated_effort` and `available_hours_per_week`, `MIN_TRAINING_RECORDS=50` vs Java split-report `10` threshold left unchanged per policy, and localhost-only FastAPI trust boundary.

---

*Audit initially completed strictly read-only on 2026-12-07; updated on 2026-12-08 after Step C1 remediation (`0324340`..`1b8df3c`).*

