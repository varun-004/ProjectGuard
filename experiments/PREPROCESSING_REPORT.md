# ProjectGuard Step 2 — Public Dataset Preprocessing & Feature Preparation Report

**Date:** 2026-12-11  
**Workspace Scope:** `E:\ProjectGuard\experiments\` only  
**Compliance:** No models were trained. Original dataset files, production backend/frontend/database, production ML service (`ml-service/`), production ML gate, and Git history remain untouched (`0` commits/pushes). Public datasets remain strictly separated from authentic ProjectGuard student records.

---

## 1. Pipeline Overview & Generated Files

All preprocessing code and generated outputs live under [experiments/preprocessing/](file:///E:/ProjectGuard/experiments/preprocessing):

- **Scripts:**
  - [preprocess_mendeley.py](file:///E:/ProjectGuard/experiments/preprocessing/preprocess_mendeley.py) — Loads `;`-delimited, comma-decimal CSV, strips the `6` outcome-time leakage columns, performs reproducible 80/20 stratified split, fits `ColumnTransformer` on `X_train` only, computes balanced training weights (`y_train` only).
  - [preprocess_setap.py](file:///E:/ProjectGuard/experiments/preprocessing/preprocess_setap.py) — Reads `README.txt` and `T1`–`T11` (`skiprows=1`), runs independent experiments for `T1` (primary), `T2`, and `T6` without concatenation, removes gender features, fits train-only imputer/variance-filter/scaler, computes balanced training weights (`y_train` only).
  - [check_product_dataset.py](file:///E:/ProjectGuard/experiments/preprocessing/check_product_dataset.py) — Checks for `setapProductT*` CSVs or `productLetterGrade` columns without deriving product grades from process grades.
  - [run_preprocessing.py](file:///E:/ProjectGuard/experiments/preprocessing/run_preprocessing.py) — Orchestrates Sections A, B, and C cleanly.
  - [verify_preprocessing.py](file:///E:/ProjectGuard/experiments/preprocessing/verify_preprocessing.py) — Verifies zero leakage features, disjoint indices, finite arrays, train-only scaler statistics, and `BLOCKED` product dataset status.
- **Generated Artifact Directories:**
  - [experiments/preprocessing/artifacts/mendeley/](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/mendeley): `feature_spec.json`, `preprocessing_config.json`, `split_indices.json`, `preprocessor.joblib`, `mendeley_train_test_transformed.npz` *(stored as local transformed split artifacts only; no raw Mendeley CSV copy is redistributed because local licensing metadata is unverified)*.
  - [experiments/preprocessing/artifacts/setap/](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/setap): `ATTRIBUTION_CC_BY_NC_4.0.txt`, `setap_preprocessing_summary.json`, plus per-interval `T1/`, `T2/`, `T6/` folders each containing `setapProcess{T}_cleaned.csv` *(permitted under `CC BY-NC 4.0` non-commercial research with attribution)*, `feature_spec.json`, `preprocessing_config.json`, `split_indices.json`, `preprocessor.joblib`, and `setapProcess{T}_train_test_transformed.npz`.
  - [experiments/preprocessing/artifacts/product_dataset_status.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/product_dataset_status.json) & [preprocessing_run_summary.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/preprocessing_run_summary.json).

---

## 2. Section A — Mendeley IT Project Risk Dataset

Source: [it_project_dataset_risk.csv](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure/it_project_dataset_risk.csv) (`sep=";"`, `decimal=","`, `utf-8-sig`)

### 2.1 Row Counts, Missing Values & Duplicates
- **Original shape:** `5,000` rows x `30` columns (`23` selected raw features + `6` excluded outcome-time columns + `1` target).
- **Processed feature shape:** `4,000` train rows x `38` encoded features (`X_train`) | `1,000` test rows x `38` encoded features (`X_test`).
- **Missing values:** `0` missing cells across all `150,000` input cells (`SimpleImputer` included inside `ColumnTransformer` fitted on `X_train` only for pipeline robustness).
- **Duplicates:** `0` exact duplicate rows and `0` feature-only duplicate rows.

### 2.2 Target Distribution (`target_project_risk_class`)

| Class (`id`) | Full Dataset (`n = 5,000`) | Train (`80%`, `n = 4,000`) | Test (`20%`, `n = 1,000`) | Balanced Train Weight |
|---|---:|---:|---:|---:|
| `low` (`0`) | `3,462` (`69.24%`) | `2,769` (`69.23%`) | `693` (`69.30%`) | `0.481522` |
| `medium` (`1`) | `1,387` (`27.74%`) | `1,110` (`27.75%`) | `277` (`27.70%`) | `1.201201` |
| `high` (`2`) | `151` (`3.02%`) | `121` (`3.02%`) | `30` (`3.00%`) | `11.019284` |

### 2.3 Selected vs. Excluded Features & Encoding/Scaling
- **Excluded Outcome-Time Leakage Columns (`6`):** Removed **before** splitting and fitting:
  `schedule_delay_days`, `actual_duration_days`, `budget_overrun_pct`, `actual_budget_uah`, `deliverable_completion_pct`, `quality_score_1_5` *(flagged `"Result; do not include at the beginning"` in workbook `Data_Dictionary`)*.
- **Selected Nominal Features (`3` -> `18` One-Hot features via `OneHotEncoder(handle_unknown="ignore")`, `SimpleImputer(most_frequent)`):** `project_type` (`7` values), `industry` (`8` values), `methodology` (`3` values).
- **Selected Ordinal Features (`2` -> `2` features via `OrdinalEncoder` with explicit rank orders, `SimpleImputer(most_frequent)`):**
  - `complexity`: `low < medium < high < very_high` (`0..3`)
  - `priority`: `low < medium < high < critical` (`0..3`)
- **Selected Binary Feature (`1`, `SimpleImputer(most_frequent)` passthrough):** `legacy_integration_required` (`0`/`1`).
- **Selected Numeric Features (`17`, `SimpleImputer(median)` + `StandardScaler`):**
  `team_size`, `team_avg_experience_years`, `planned_budget_uah`, `planned_duration_months`, `planned_effort_hours`, `resource_utilization_pct`, `requirements_volatility_pct`, `dependency_count`, `vendor_count`, `risk_register_count`, `risk_mitigation_maturity_1_5`, `stakeholder_engagement_1_5`, `expected_change_requests`, `expected_team_turnover_pct`, `data_quality_maturity_1_5`, `security_requirements_level_1_5`, `governance_maturity_1_5`.

### 2.4 Imbalance Strategy, Leakage Prevention & Limitations
- **Class imbalance (`high = 3.02%`):** No synthetic oversampling (e.g., SMOTE) or fabricated rows created. Computed balanced class weights (`0.4815 / 1.2012 / 11.0193`) and `sample_weights_train` strictly from `y_train` (`StratifiedKFold(n_splits=5, shuffle=True, random_state=42)` prepared for downstream training).
- **Leakage prevention:** All `6` post-execution columns dropped upfront; `ColumnTransformer` fitted exclusively on `X_train` (`|mean(X_train_numeric)| < 1e-9` verified; `X_test` transformed using `X_train` parameters only); disjoint `4,000 / 1,000` indices saved in `split_indices.json`.
- **Limitations:** Enterprise IT financial/risk dataset (`planned_effort_hours` `1,230–100,000` hrs, `team_size` `3–22` exceeding ProjectGuard cap `[1, 20]` on 3 rows), no student skill features, 3-class risk target rather than binary student feasibility, and unverified external license (`local research use only`).

---

## 3. Section B — UCI SETAP Process Dataset (`T1`–`T11`)

Source: [SETAP PROCESS DATA CORRECT AS FIE2016/](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016) (`skiprows=1`, `na_values=["NULL", "null", "?", ""]`, `CC BY-NC 4.0`).

### 3.1 Experiment Selection & Interval Isolation (`T1` Primary; `T2` & `T6` Separate)
- **Primary early-stage experiment (`T1` — Milestone 1, high-level specs):** Earliest milestone signal with minimal coding activity (`2.5–90.1` team hrs total), best approximating early risk/process intervention before heavy implementation.
- **Justified separate experiments:**
  - **`T2` (Milestone 2, detailed specs):** Pre-prototype specification checkpoint (`n=74`, adding the `10` teams missing in `T1`).
  - **`T6` (Milestones `M1–M2` combined):** Cumulative specification & design activity prior to `M3` first prototype (`n=74`).
- **Intervals excluded from early-stage experiments (`T3, T4, T5, T7, T8, T9, T10, T11`):** Include `M3` prototype, `M4` beta, or `M5` final delivery extending up to semester grading time (high outcome-proximity / late-milestone leakage for early feasibility warning).
- **`T1`–`T11` never concatenated:** All `11` files observe the same `74` SFSU teams repeatedly and cumulatively; pooling rows would leak identical teams across splits.

### 3.2 Row Counts, Missing Values, Duplicates & Target Distributions

| Experiment | Original Shape | Cleaned Shape *(post gender drop)* | Transformed Features *(post train `VarianceThreshold`)* | Missing Cells | Within-File Exact / Feature Dups | Full Target (`F` / `A`) | Train (`80%`, `F` / `A`) | Test (`20%`, `F` / `A`) | Balanced Train Weights (`F` / `A`) |
|---|---|---|---|---:|---:|---|---|---|---:|
| **`T1` (Primary)** | `64 x 85` | `64 x 83` | **`81`** *(dropped `lateIssueCount`, all-0 on train)* | `0` | `0 / 0` | `20 (31.25%)` / `44 (68.75%)` | `51`: `16 (31.37%)` / `35 (68.63%)` | `13`: `4 (30.77%)` / `9 (69.23%)` | `1.59375` / `0.728571` |
| **`T2` (Separate)** | `74 x 85` | `74 x 83` | **`82`** | `0` | `0 / 0` | `25 (33.78%)` / `49 (66.22%)` | `59`: `20 (33.90%)` / `39 (66.10%)` | `15`: `5 (33.33%)` / `10 (66.67%)` | `1.475` / `0.75641` |
| **`T6` (Separate)** | `74 x 85` | `74 x 83` | **`82`** | `0` | `0 / 0` | `25 (33.78%)` / `49 (66.22%)` | `59`: `20 (33.90%)` / `39 (66.10%)` | `15`: `5 (33.33%)` / `10 (66.67%)` | `1.475` / `0.75641` |

*(Across the remaining audited files `T3..T5, T7..T11`: `T4` has `63` rows [`18 F / 45 A`], while `T3, T5, T7..T11` have `74` rows [`25 F / 49 A`] with `0` nulls and `0` within-file duplicates.)*

### 3.3 Selected vs. Excluded Features, Encoding & Validation Strategy
- **Excluded Protected/Gender Columns (`2`):** `femaleTeamMembersPercent`, `teamLeadGender` removed upfront from every interval.
- **Target Normalization:** Normalized header variants (`'SE Process grade'`, `'SE Process grade '`, `'SE Process class'`) to `SE_Process_grade` (`F -> 0`, `A -> 1`).
- **Encoding & Scaling (`T1/T2/T6`):** All `82` retained predictors are numeric (`int64` / `float64`). Train-only `Pipeline`: `SimpleImputer(strategy="median")` -> `VarianceThreshold(threshold=0.0)` (removes constant `lateIssueCount` in `T1`) -> `StandardScaler()`.
- **Imbalance & Split Strategy:** Stratified 80/20 holdout (`random_state=42`) paired with `RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)` configuration for modeling because single holdout folds have only `13` (`T1`) or `15` (`T2/T6`) rows. Class imbalance (`~31–34% F`) addressed via train-only balanced class/sample weights without synthetic rows.

### 3.4 SETAP Limitations
1. **No team/semester IDs in CSVs:** `teamNumber`, `year`, and `semesterId` mentioned in `README.txt` are omitted from the CSV files, so independent team-grouped validation across intervals (`T1` vs `T2` vs `T6`) or semesters cannot be guaranteed or claimed.
2. **Overlapping observations (`T6` vs `T1/T2`):** `T6` cumulatively sums `M1–M2`, overlapping teams in `T1` and `T2`. Each `Ti` experiment must be trained/reported strictly in isolation.
3. **Small sample size & global team partial visibility:** `n=64–74` creates high holdout variance (`4–5` minority `F` samples in `X_test`); additionally, `15` of `74` teams are global teams with only SFSU student data recorded.

---

## 4. Section C — UCI SETAP Product Grade Dataset Status (`BLOCKED`)

- **Status:** **`BLOCKED`** ([product_dataset_status.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/product_dataset_status.json)).
- **Evidence:** Recursive scan of [SETAP PROCESS DATA CORRECT AS FIE2016/](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016) found **`0` product CSV files** (`setapProductT1..T11.csv` absent) and **`0` `productLetterGrade` columns** in any of the `11` process files.
- **Compliance:** Per `README.txt`, SE Process and SE Product are distinct evaluation outcomes; product grades were **not** derived or approximated from process grades.

---

## 5. Final Verification Results

Executed from start to finish on `2026-12-11`:
1. `.\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\run_preprocessing.py` — Exit `0` (processed Mendeley `5,000 -> 4,000/1,000`, SETAP `T1=64`, `T2=74`, `T6=74`, confirmed Product `BLOCKED`).
2. `.\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\verify_preprocessing.py` — Exit `0` (`ALL STEP 2 PREPROCESSING VERIFICATION CHECKS PASSED.`).

