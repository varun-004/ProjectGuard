# ProjectGuard Public Dataset ML Experiment Report

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> Every dataset record, preprocessing rule, model parameter, CV fold metric, held-out test score, confusion matrix, and SVG chart in this report comes strictly from executing Steps 1–4 inside `E:\ProjectGuard\experiments\`. No synthetic records were generated, no production ML code or database tables were changed, and no public model was registered or activated in production.

---

## 1. Title and Experiment Overview

This document presents the end-to-end empirical investigation, leakage-free preprocessing, experimental training, and held-out evaluation of two external public project datasets alongside ProjectGuard's Phase 9/10 feasibility pipeline architecture:
1. **Mendeley IT Project Risk Dataset** (`n = 5,000` simulated/enterprise IT projects, `target_project_risk_class`: `low`, `medium`, `high`).
2. **UCI SETAP Software Engineering Teamwork Assessment and Prediction (SETAP) Process Dataset** (`n = 74` unique student capstone teams across `11` milestone time intervals `T1`–`T11`, target `SE_Process_grade`: `A`, `F`).

All public-data experiments are strictly exploratory benchmarks conducted in isolation inside `experiments/`. ProjectGuard's production ML feasibility model remains intentionally un-trained (`0` models in `ml-service/models/`) until at least `50` authentic, admin-verified student project outcomes covering both `FEASIBLE` and `NOT_FEASIBLE` are recorded in MySQL.

---

## 2. Research Objectives

1. Inspect and document exact schemas, missing values, duplicates, class imbalances, target leakage hazards, and licensing of the downloaded Mendeley and UCI SETAP datasets against ProjectGuard's 10-feature supervised schema ([public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md)).
2. Build leakage-free, reproducible preprocessing pipelines fitted strictly on training partitions, eliminating post-outcome columns, protected gender attributes, and cross-interval team overlap ([PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md)).
3. Train and compare Majority-Class Baselines, Random Forests, and Gradient Boosting Classifiers using only training cross-validation for model selection ([TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md)).
4. Evaluate all trained models once on untouched held-out test partitions with full per-class metrics, confusion matrices, and vector visualizations ([EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md)).
5. Assess objectively why neither public dataset can replace ProjectGuard's domain-specific student skill-to-project feasibility outcomes.

---

## 3. Dataset Descriptions and Original Sources

- **Mendeley Dataset (`experiments/Risk of IT project failure/`):**
  - Provided locally as [it_project_dataset_risk.csv](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure/it_project_dataset_risk.csv) (`;` delimiter, `,` decimal format, `672,145` bytes) and [it_project_dataset_risk.xlsx](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure/it_project_dataset_risk.xlsx) (`Projects` sheet + `Data_Dictionary` sheet).
  - Workbook OpenXML metadata (`docProps/core.xml`) records `dc:creator = openpyxl`, `cp:lastModifiedBy = Елена Шаповалова`, Ukrainian `App.xml`/`Data_Dictionary` annotations (`"Аркуші"`, `"Ознака або цільова змінна"`), `planned_budget_uah` (`15,000–865,827` UAH), and `planned_effort_hours` (`1,230–100,000` hours), reflecting enterprise IT scale.
- **UCI SETAP Dataset (`experiments/SETAP PROCESS DATA CORRECT AS FIE2016/`):**
  - Collected at **San Francisco State University (SFSU)** across `7` semesters (Fall 2012 – Fall 2015), `18` sections (`CSC 640`, `CSC 648`, `CSC 848`), `383` students, and `74` capstone teams (`59` local, `15` global teams of `3–7` students).
  - Provided locally as `setapProcessT1.csv`–`setapProcessT11.csv` and [README.txt](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/README.txt) (`v0.7`, NSF Grant `NSF-TUES1140172`, Petkovic & Sosnick-Perez et al., FIE 2016).
  - Weekly Student Activity Measures (`SAM`) from timecards (`WTS`), version-control logs (`TL`), and instructor issue tracking (`IO`) are aggregated into Team Activity Measures (`TAM`) across `11` milestone time intervals (`T1`–`T11`).

---

## 4. Dataset Licenses and Usage Restrictions

- **UCI SETAP:** Licensed under **Creative Commons Attribution-NonCommercial 4.0 International (`CC BY-NC 4.0`)**. Permits non-commercial academic/research reuse and derivative datasets with attribution (`SFSU SETAP Project`, `ATTRIBUTION_CC_BY_NC_4.0.txt`); **commercial use is prohibited**. Cleaned CSVs under `experiments/preprocessing/artifacts/setap/` carry explicit attribution notices.
- **Mendeley (`Risk of IT project failure`):** **No local `LICENSE` or `README` file** exists in the download directory, and public web searches did not return an indexed DOI/license page for `it_project_dataset_risk`. Consequently, no redistributed CSV copy was exported; preprocessed arrays stay strictly inside local non-redistributed experiment artifacts (`experiments/preprocessing/artifacts/mendeley/`).
- **ProjectGuard Isolation Policy:** Neither public dataset may be uploaded to `projectguard.ml_dataset` or used to bypass ProjectGuard's `50` authentic verified outcome gate.

---

## 5. Dataset Inspection Findings

- **Record & Column Counts:**
  - Mendeley: `5,000` rows x `30` columns (`0` missing cells, `0` exact/feature duplicates).
  - UCI SETAP: `793` total team-interval rows across `11` CSVs (`64` in `T1`, `63` in `T4`, `74` each in `T2, T3, T5–T11`), `85` columns (`84` numeric + `1` target; target header varies slightly as `'SE Process grade'`, `'SE Process grade '` in `T3`, and `'SE Process class'` in `T8`/`T11`). Only `74` unique teams exist; `T1–T11` must **never** be concatenated.
  - Compared to `README.txt` (`115` features), `30` columns were stripped from the distributed CSVs, including `year`, `semester`, `timeInterval`, `teamNumber`, `semesterId`, `18` `leadAdminHours*`/`globalLeadAdminHours*` fields, `5` commit-summary variants, and `productLetterGrade`.
- **Schema Compatibility vs. ProjectGuard's 10 Features:** `0 / 10` exact matches in Mendeley (`5` approximate enterprise proxies, `5` missing) and `1 / 10` unit-level match in SETAP (`teamMemberCount` `3–7` vs `[1, 20]`; `1` execution-hour proxy; `8` missing). Critically, **`student_skill_level`, `skill_gap`, `technology_familiarity`, `number_of_requirements`, and `number_of_features` are absent from both datasets**.

---

## 6. Preprocessing Methodology

Executed via [run_preprocessing.py](file:///E:/ProjectGuard/experiments/preprocessing/run_preprocessing.py) (`verify_preprocessing.py` confirmed all assertions):
- **Mendeley:** Parsed `;`-delimited, `,`-decimal CSV; dropped `6` post-outcome columns upfront; split `80/20` (`4,000` train / `1,000` test, stratified, `random_state=42`); transformed `23` predictors to `38` model-ready columns (`SimpleImputer` + `OneHotEncoder` on `3` nominal features, ordered `OrdinalEncoder` on `complexity`/`priority`, binary passthrough on `legacy_integration_required`, and `StandardScaler` on `17` numeric features), fitted strictly on `X_train`.
- **UCI SETAP (`T1` primary; `T2` and `T6` separate):** Parsed with `skiprows=1`; removed `2` gender attributes (`femaleTeamMembersPercent`, `teamLeadGender`); normalized target (`F=0`, `A=1`); split `80/20` stratified per interval (`T1`: `51/13`; `T2`: `59/15`; `T6`: `59/15`, `random_state=42`); applied train-only `SimpleImputer(median)` -> `VarianceThreshold(0.0)` (dropping all-zero `lateIssueCount` in `T1` -> `81` features; keeping `82` in `T2`/`T6`) -> `StandardScaler()`.

---

## 7. Feature Selection and Excluded Features

| Dataset | Selected Features | Excluded Columns | Reason for Exclusion |
|---|---|---|---|
| **Mendeley** | `23` pre-project features (`3` nominal -> `18` OHE, `2` ordinal, `1` binary, `17` numeric = `38` transformed) | `6` outcome-time columns (`schedule_delay_days`, `actual_duration_days`, `budget_overrun_pct`, `actual_budget_uah`, `deliverable_completion_pct`, `quality_score_1_5`) | Marked `"Result; do not include at the beginning"` in `Data_Dictionary`; severe target leakage. |
| **UCI SETAP (`T1`)** | `81` numeric milestone activity features | `2` gender columns (`femaleTeamMembersPercent`, `teamLeadGender`) + `1` constant column (`lateIssueCount`) | Protected demographic bias avoidance + zero variance in `T1` train split. |
| **UCI SETAP (`T2`, `T6`)** | `82` numeric milestone activity features | `2` gender columns (`femaleTeamMembersPercent`, `teamLeadGender`) | Protected demographic bias avoidance; later milestones `T3–T5`, `T7–T11` excluded as non-early-stage. |

---

## 8. Data Leakage Prevention

1. **Temporal Outcome Leakage (Mendeley):** Dropping all `6` post-execution result columns before feature transformation reduced Mendeley predictability from inflated post-hoc numbers (`schedule_delay_days` alone separates `high` >= 32d from `low` mean 18.4d) down to honest pre-start predictability (`ROC-AUC 0.65–0.67`).
2. **Train-Only Fitting:** All `SimpleImputer`, `OneHotEncoder`, `OrdinalEncoder`, `VarianceThreshold`, and `StandardScaler` instances were fit exclusively on `X_train` (`verify_preprocessing.py` verified `|mean(X_train_scaled)| < 1e-9` while `X_test` remained uncentered).
3. **Cross-Interval Separation (SETAP):** `T1` (`M1`), `T2` (`M2`), and `T6` (`M1–M2`) were split, scaled, trained, and evaluated independently without concatenation.
4. **Test Isolation During Selection:** `X_test` and `y_test` were never loaded in Step 3 (`train_mendeley.py`, `train_setap.py`); model selection used Step 3 training cross-validation `f1_macro_mean` exclusively.

---

## 9. Class Distribution and Imbalance Analysis

![Dataset Target Class Distributions](evaluation/charts/dataset_target_distributions.svg)

- **Mendeley (`target_project_risk_class`, `n = 5,000`):** Severe 3-class skew: `low = 3,462 (69.24%)`, `medium = 1,387 (27.74%)`, **`high = 151 (3.02%)`** (`22.93 : 1` `low` vs `high`). Stratified 80/20 splits preserved ratios (`Train`: `2,769 / 1,110 / 121`; `Test`: `693 / 277 / 30`).
- **UCI SETAP (`SE_Process_grade`):** Moderately imbalanced binary classes:
  - `T1` (`n=64`): `A = 44 (68.75%)`, `F = 20 (31.25%)` -> Train `35/16`, Test `9/4`.
  - `T2` & `T6` (`n=74` each): `A = 49 (66.22%)`, `F = 25 (33.78%)` -> Train `39/20`, Test `10/5`.
- **Imbalance Handling:** No synthetic oversampling (e.g., SMOTE) or fabricated rows were generated. Imbalance was handled solely on training data via `class_weight="balanced"` (Random Forest) and per-fold `compute_sample_weight("balanced", y_train_fold)` (Gradient Boosting).

---

## 10. Experimental Setup and Train/Test Methodology

- **Random Seed:** `random_state = 42` across splits, CV iterators, and stochastic tree ensembles.
- **Train/Test Ratio:** `80%` train / `20%` stratified holdout test per dataset.
- **Validation Protocol:**
  - Mendeley (`n_train=4,000`): `StratifiedKFold(n_splits=5, shuffle=True, random_state=42)`.
  - UCI SETAP (`n_train=51` or `59`): `RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)` (`50` CV evaluations) paired with single holdout testing (`13` or `15` test samples).

---

## 11 & 12. Machine Learning Algorithms, Configurations and Parameters

| Model | Role | Mendeley Hyperparameters (`n_train=4,000 x 38`) | SETAP Hyperparameters (`n_train=51..59 x 81..82`) |
|---|---|---|---|
| **MajorityBaseline** | Null reference | `DummyClassifier(strategy="most_frequent")` | `DummyClassifier(strategy="most_frequent")` |
| **RandomForest** | Bagged tree ensemble | `n_estimators=200, max_depth=12, min_samples_split=5, min_samples_leaf=3, max_features="sqrt", class_weight="balanced", random_state=42` | `n_estimators=100, max_depth=4, min_samples_split=4, min_samples_leaf=3, max_features="sqrt", class_weight="balanced", random_state=42` |
| **GradientBoosting** | Shallow boosted ensemble | `n_estimators=120, learning_rate=0.05, max_depth=3, min_samples_leaf=5, subsample=0.8, balanced sample_weight, random_state=42` | `n_estimators=60, learning_rate=0.05, max_depth=2, min_samples_leaf=3, subsample=0.8, balanced sample_weight, random_state=42` |

---

## 13. Cross-Validation Methodology and Results (Training Splits Only)

- **Mendeley (5-Fold Stratified CV on `4,000` train samples):**
  - `MajorityBaseline`: `Acc = 0.6923 ± 0.0005`, `Balanced Acc = 0.3333`, `Macro F1 = 0.2727 ± 0.0001`, `high Recall = 0.0000`
  - `RandomForest`: `Acc = 0.7060 ± 0.0112`, `Balanced Acc = 0.4054`, `Macro F1 = 0.4035 ± 0.0099`, `high Recall = 0.0000`
  - **`GradientBoosting` (Selected):** `Acc = 0.6102 ± 0.0208`, `Balanced Acc = 0.4616`, **`Macro F1 = 0.4342 ± 0.0138`**, **`high Recall = 0.2063`** (`25/121` OOF)
- **UCI SETAP (Repeated `5x10` Stratified CV on `51`/`59` train samples):**
  - **`T1` (`n_train=51`):** `RandomForest` selected (`Macro F1 = 0.6246 ± 0.1733`, `Acc = 0.7182 ± 0.1283`, `F Recall = 0.3967`) over `GradientBoosting` (`Macro F1 = 0.5217 ± 0.1429`) and `MajorityBaseline` (`0.4072`).
  - **`T2` (`n_train=59`):** `GradientBoosting` selected (`Macro F1 = 0.6359 ± 0.1185`, `Acc = 0.6927 ± 0.0997`, `F Recall = 0.4900`) over `RandomForest` (`0.5593 ± 0.1363`) and `MajorityBaseline` (`0.3978`).
  - **`T6` (`n_train=59`):** `GradientBoosting` selected (`Macro F1 = 0.5669 ± 0.1337`, `Acc = 0.6427 ± 0.1121`, `F Recall = 0.3700`) over `RandomForest` (`0.5285 ± 0.1315`) and `MajorityBaseline` (`0.3978`).

---

## 14, 15, 16 & 17. Held-Out Test Results & Model Comparison Tables

### 14 & 17A. Mendeley Held-Out Test Results (`n_test = 1,000`)

| Model | Test Acc | Bal Acc | Macro F1 | Weighted F1 | ROC-AUC (OvR) | `low` (`P / R / F1`, 693) | `medium` (`P / R / F1`, 277) | `high` (`P / R / F1`, 30) |
|---|---:|---:|---:|---:|---:|---|---|---|
| MajorityBaseline | `0.6930` | `0.3333` | `0.2729` | `0.5673` | `0.5000` | `0.6930 / 1.0000 / 0.8187` | `0 / 0 / 0` | `0 / 0 / 0` |
| **RandomForest** | **`0.6960`** | **`0.4077`** | **`0.4053`** | **`0.6715`** | **`0.6661`** | `0.7570 / 0.8586 / 0.8046` | `0.4720 / 0.3646 / 0.4114` | **`0.0000 / 0.0000 / 0.0000`** |
| **GradientBoosting** *(CV Best)* | `0.5920` | `0.4062` | `0.3965` | `0.6229` | `0.6527` | `0.8101 / 0.6710 / 0.7340` | `0.3735 / 0.4477 / 0.4072` | **`0.0319 / 0.1000 / 0.0484`** |

### 15, 16 & 17B. UCI SETAP `T1`, `T2`, `T6` Held-Out Test Results

| Interval (`n_test`) | Model | Test Acc | Bal Acc | Macro F1 | Weighted F1 | ROC-AUC | Class `F` (`P / R / F1`) | Class `A` (`P / R / F1`) |
|---|---|---:|---:|---:|---:|---:|---|---|
| **`T1`** (`13`) | MajorityBaseline | `0.6923` | `0.5000` | `0.4091` | `0.5664` | `0.5000` | `0 / 0 / 0` (`4`) | `0.6923 / 1.0000 / 0.8182` (`9`) |
| **`T1`** (`13`) | **RandomForest** *(CV Best)* | **`0.7692`** | **`0.7639`** | **`0.7451`** | **`0.7753`** | **`0.8889`** | `0.6000 / 0.7500 / 0.6667` | `0.8750 / 0.7778 / 0.8235` |
| **`T1`** (`13`) | GradientBoosting | `0.6923` | `0.7083` | `0.6750` | `0.7038` | `0.8333` | `0.5000 / 0.7500 / 0.6000` | `0.8571 / 0.6667 / 0.7500` |
| **`T2`** (`15`) | MajorityBaseline | `0.6667` | `0.5000` | `0.4000` | `0.5333` | `0.5000` | `0 / 0 / 0` (`5`) | `0.6667 / 1.0000 / 0.8000` (`10`) |
| **`T2`** (`15`) | RandomForest | `0.6667` | `0.6000` | `0.6032` | `0.6561` | `0.6400` | `0.5000 / 0.4000 / 0.4444` | `0.7273 / 0.8000 / 0.7619` |
| **`T2`** (`15`) | **GradientBoosting** *(CV Best)* | **`0.8000`** | **`0.8000`** | **`0.7847`** | **`0.8038`** | **`0.8000`** | `0.6667 / 0.8000 / 0.7273` | `0.8889 / 0.8000 / 0.8421` |
| **`T6`** (`15`) | MajorityBaseline | `0.6667` | `0.5000` | `0.4000` | `0.5333` | `0.5000` | `0 / 0 / 0` (`5`) | `0.6667 / 1.0000 / 0.8000` (`10`) |
| **`T6`** (`15`) | RandomForest | `0.8000` | `0.7000` | `0.7205` | `0.7702` | `0.8400` | `1.0000 / 0.4000 / 0.5714` | `0.7692 / 1.0000 / 0.8696` |
| **`T6`** (`15`) | **GradientBoosting** *(CV Best)* | **`0.8000`** | **`0.8000`** | **`0.7847`** | **`0.8038`** | **`0.9600`** | `0.6667 / 0.8000 / 0.7273` | `0.8889 / 0.8000 / 0.8421` |

---

## 18. Confusion Matrices and Graphs

- **Mendeley Held-Out Confusion Matrices (`[low, medium, high]`, `n=1,000`):**
  - MajorityBaseline: `[[693, 0, 0], [277, 0, 0], [30, 0, 0]]`
  - RandomForest: `[[595, 98, 0], [176, 101, 0], [15, 15, 0]]`
  - GradientBoosting: `[[465, 191, 37], [99, 124, 54], [10, 17, 3]]`
- **SETAP Held-Out Confusion Matrices (`[F, A]`):**
  - `T1` (`n=13`): Majority `[[0, 4], [0, 9]]` | RandomForest `[[3, 1], [2, 7]]` | GradientBoosting `[[3, 1], [3, 6]]`
  - `T2` (`n=15`): Majority `[[0, 5], [0, 10]]` | RandomForest `[[2, 3], [2, 8]]` | GradientBoosting `[[4, 1], [2, 8]]`
  - `T6` (`n=15`): Majority `[[0, 5], [0, 10]]` | RandomForest `[[2, 3], [0, 10]]` | GradientBoosting `[[4, 1], [2, 8]]`

![Mendeley Comparison](evaluation/charts/mendeley_model_comparison.svg)
![Mendeley Confusion Matrices](evaluation/charts/mendeley_confusion_matrices.svg)
![SETAP Comparison](evaluation/charts/setap_model_comparison.svg)
![SETAP Confusion Matrices](evaluation/charts/setap_confusion_matrices.svg)
![Top Feature Importances](evaluation/charts/top_feature_importances.svg)

---

## 19. Interpretation and Discussion

*(Measured observations vs. engineering interpretation clearly separated below.)*

1. **Leakage Removal Exposes True Signal Difficulty (Mendeley):** Measured test scores show that pre-start project attributes (`requirements_volatility_pct`, `complexity`, `risk_mitigation_maturity_1_5`, `resource_utilization_pct`, `planned_effort_hours`) yield only moderate ranking power (`ROC-AUC 0.653–0.666`) and fail to isolate the `3.02%` `high`-risk minority class (`RF high Recall = 0.00`, `GB high Recall = 0.10`, `Precision = 0.032`). **Interpretation:** In enterprise settings, severe failure often materializes through execution-phase slippage rather than baseline metadata alone; accuracy (`0.696`) hides total failure on minority classes, confirming why ProjectGuard prioritizes `Macro F1` and dual-class recall gates.
2. **Early Student Process Signals Are Informative but Volatile at Small `n` (SETAP):** Measured `T1`–`T6` models outperform majority baselines (`Macro F1` `0.567–0.636` in Repeated CV vs. `0.398–0.407` baseline; `0.745–0.785` on small `13–15` team test splits). Top predictors confirm domain intuition: early student survey participation (`teamMemberResponseCount`) and meeting consistency lead in `T1`, while early late-issue flags (`lateIssueCount`) and coding/help regularity dominate in `T2` and `T6`.
3. **Why Public Targets Are NOT Equivalent to ProjectGuard `FEASIBLE / NOT_FEASIBLE`:**
   - **Mendeley (`target_project_risk_class`):** Models 3-level enterprise IT risk (`low/medium/high`) for multi-million-UAH commercial projects (`team_size 3–22`, `planned_effort 1,230–100,000h`). It measures corporate budget/schedule risk rather than whether an individual student team has the assessed skills, technology familiarity, and weekly hours to finish an academic project.
   - **UCI SETAP (`SE_Process_grade`):** Evaluates whether a `3–7` student SFSU team followed disciplined software engineering *process* (`A/F`) based on **in-semester activity logs** (weekly timecards, commits, instructor issues), **not** pre-project feasibility matched against skill assessments and requirements (`student_skill_level`, `skill_gap`, `technology_familiarity`, `number_of_requirements`, `number_of_features` are completely absent).

---

## 20. Dataset Limitations and Threats to Validity

1. **Missing Schema Features:** `5/10` ProjectGuard core features are missing from Mendeley and `8/10` are missing from SETAP.
2. **Severe Sample Size Limits & High Variance (SETAP):** `n=64–74` teams (`13–15` test samples) yields CV Macro F1 standard deviations of `±0.11–0.17`; single holdout scores fluctuate by `6.7%–7.7%` per single sample flip.
3. **Missing Team Identifiers (SETAP):** `teamNumber`, `year`, and `semesterId` were stripped from the downloaded CSVs, preventing cross-interval or cross-semester team-grouped validation.
4. **Partial Observation on Global Teams (SETAP):** `15` of `74` teams reflect SFSU-only student measurements (`README.txt`).
5. **Unverified External License & Probable Synthetic Origin (Mendeley):** No bundled license/DOI exists locally, so Mendeley artifacts must stay strictly local.

---

## 21. UCI Product Grade Experiment Status (`BLOCKED`)

- **Status:** **`BLOCKED`** ([product_dataset_status.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/product_dataset_status.json)).
- **Reason:** Zero `setapProductT1..T11.csv` files and zero `productLetterGrade` columns exist in `experiments/SETAP PROCESS DATA CORRECT AS FIE2016/`. Per `README.txt`, SE Process and SE Product are separate class evaluations; product grades were neither derived nor fabricated.

---

## 22. Conclusion and Future Work

These public dataset experiments validate ProjectGuard's core Phase 9/10 ML governance decisions:
- **Never** mix external enterprise IT or course-process logs into ProjectGuard's production feasibility table (`projectguard.ml_dataset`).
- Retain the strict production eligibility gate (`>= 50` authentic, admin-verified completed student projects covering both `FEASIBLE` and `NOT_FEASIBLE`, `student_profile_id`-grouped splitting, and dual-class recall verification) cleanly documented in [outcome-data-collection.md](file:///E:/ProjectGuard/docs/outcome-data-collection.md).
- Future integration of SETAP-like in-execution telemetry (milestone log regularity, late task flags) belongs in ProjectGuard's **Phase 11 Risk Analysis** early warnings rather than replacing pre-start feasibility prediction.

### Reproducibility Instructions
See [experiments/README.md](file:///E:/ProjectGuard/experiments/README.md) for full environment setup and sequential reproduction commands.

---

## 23. References

1. D. Petkovic, M. Sosnick-Perez, K. Okada, R. Todtenhoefer, S. Huang, N. Miglani, A. Vigil, *"Using the Random Forest Classifier to Assess and Predict Student Learning of Software Engineering Teamwork"*, Frontiers in Education (FIE 2016), Erie, PA, 2016. Cited verbatim in local [README.txt](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/README.txt) (`NSF-TUES1140172`, `CC BY-NC 4.0`).
2. San Francisco State University SETAP Project Dataset Archive (`v0.7`), [experiments/SETAP PROCESS DATA CORRECT AS FIE2016/](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016).
3. Mendeley IT Project Risk Dataset local workbook (`it_project_dataset_risk.csv`, `it_project_dataset_risk.xlsx`, `Data_Dictionary` sheet, OpenXML metadata `lastModifiedBy = Елена Шаповалова`), [experiments/Risk of IT project failure/](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure) *(external DOI/license unverified locally)*.
4. ProjectGuard Phase 9/10 Dataset Schema & Leakage Audit: [ml-correctness-audit.md](file:///E:/ProjectGuard/docs/ml-correctness-audit.md), [ml-defect-verification.md](file:///E:/ProjectGuard/docs/ml-defect-verification.md), and [public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md).

