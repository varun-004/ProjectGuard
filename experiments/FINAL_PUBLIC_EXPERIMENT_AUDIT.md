# ProjectGuard Step 6 — Final Public Experiment Verification & Completion Audit

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> **Audit Date:** 2026-12-11  
> **Reproducibility Script:** [final_audit.py](file:///E:/ProjectGuard/experiments/evaluation/final_audit.py) | **Audit Output JSON:** [final_audit_summary.json](file:///E:/ProjectGuard/experiments/evaluation/final_audit_summary.json)

---

## 1. Completed Experiments (`COMPLETED`)

| Experiment / Step | Status | Evidence |
|---|---|---|
| **Step 1: Dataset Inspection** (`Mendeley` & `UCI SETAP`) | **COMPLETED** | [public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md) |
| **Step 2A: Mendeley Preprocessing (`5,000 -> 4,000/1,000`, `23 -> 38` features)** | **COMPLETED** | [preprocess_mendeley.py](file:///E:/ProjectGuard/experiments/preprocessing/preprocess_mendeley.py), [PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md) |
| **Step 2B: UCI SETAP Early-Stage Preprocessing (`T1=64`, `T2=74`, `T6=74`)** | **COMPLETED** | [preprocess_setap.py](file:///E:/ProjectGuard/experiments/preprocessing/preprocess_setap.py), [PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md) |
| **Step 3A & 3B: Model Training & Train-Split CV (`12` models)** | **COMPLETED** | [run_training.py](file:///E:/ProjectGuard/experiments/training/run_training.py), [TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md) |
| **Step 4: Held-Out Test Evaluation & 7 SVG Visualizations** | **COMPLETED** | [evaluate_all.py](file:///E:/ProjectGuard/experiments/evaluation/evaluate_all.py), [plot_charts.py](file:///E:/ProjectGuard/experiments/evaluation/plot_charts.py), [EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md) |
| **Step 5: Complete Research Report & Experiment README** | **COMPLETED** | [PUBLIC_DATA_EXPERIMENT_REPORT.md](file:///E:/ProjectGuard/experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md), [experiments/README.md](file:///E:/ProjectGuard/experiments/README.md) |
| **Step 6: Full Reproducibility & Production Isolation Audit** | **COMPLETED** | [final_audit_summary.json](file:///E:/ProjectGuard/experiments/evaluation/final_audit_summary.json) |

---

## 2. Blocked Experiments (`BLOCKED`)

| Experiment / Artifact | Status | Reason |
|---|---|---|
| **UCI SETAP SE Product Grade Experiment** | **BLOCKED** | Zero `setapProductT1..T11.csv` files and zero `productLetterGrade` columns exist in the downloaded folder ([product_dataset_status.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/product_dataset_status.json)). Per `README.txt`, SE Process and SE Product are distinct targets; product grades were neither derived nor fabricated. |
| **ProjectGuard Production Model Training / Activation** | **BLOCKED** | Read-only MySQL inspection of `projectguard.ml_dataset` confirms `9` total records, `0` `VALIDATED`, `0` `FEASIBLE`, `0` `NOT_FEASIBLE`. Production model training remains locked below the `50`-record dual-class authentic gate (`ml-service/models/` = `0` models). |

---

## 3. Items Needing Review (`NEEDS REVIEW`)

| Item | Status | Details |
|---|---|---|
| **Mendeley Licensing Provenance** | **NEEDS REVIEW** | No bundled `LICENSE` or `README` file exists in `experiments/Risk of IT project failure/`. Treated strictly as local non-redistributed research artifacts until original Mendeley repository license terms are verified. |
| **Mendeley Minority `high`-Risk Generalization** | **NEEDS REVIEW** | After removing the `6` outcome-time leakage columns, held-out test detection of the `3.02%` `high`-risk class (`n=30`) is weak (`RF`: `0/30` recall; `GB`: `3/30` recall = `0.1000`, `P = 0.0319`, `F1 = 0.0484`), proving baseline metadata alone cannot separate severe risk cleanly. |
| **SETAP Small-Sample Variance & Missing Team IDs** | **NEEDS REVIEW** | Sample counts (`n=64–74`) yield wide CV variance (`±0.11–0.17` Macro F1), and omitted `teamNumber`/`year`/`semesterId` columns prevent cross-interval team-grouped split validation. |

---

## 4. Actual Execution & Verification Results

All Step 2–4 pipelines were re-executed end-to-end inside `E:\ProjectGuard\experiments\` via [final_audit.py](file:///E:/ProjectGuard/experiments/evaluation/final_audit.py):
- `run_preprocessing.py` & `verify_preprocessing.py` → Exit `0` (`ALL STEP 2 PREPROCESSING VERIFICATION CHECKS PASSED.`). Confirmed `0` missing/duplicate leaks, `|mean(X_train_scaled)| < 1e-9` train-only scaler fit, and `BLOCKED` Product Grade status.
- `run_training.py` & `verify_models.py` → Exit `0` (`ALL 12 EXPERIMENTAL MODELS LOADED AND INFERRED CLEANLY. PRODUCTION REGISTRY UNTOUCHED (0 MODELS).`).
- `evaluate_all.py` & `plot_charts.py` → Exit `0`; generated `7` SVG charts and confirmed **`reproducibility_exact_match: true`** (`evaluation_results.json` matches byte-for-byte on re-execution with `random_state=42`).

---

## 5. Final Model Comparison Summary

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**

| Dataset / Target | Interval (`n_test`) | Model | Train CV Acc / Macro F1 | Held-Out Test Acc | Held-Out Test Macro F1 | Held-Out Test Weighted F1 | Minority Class (`P / R / F1`) |
|---|---|---|---|---:|---:|---:|---|
| **Mendeley** (`low/med/high`) | Baseline (`1,000`) | MajorityBaseline | `0.6923 / 0.2727` | `0.6930` | `0.2729` | `0.5673` | `high`: `0 / 0 / 0` (`30`) |
| **Mendeley** (`low/med/high`) | Baseline (`1,000`) | **RandomForest** | `0.7060 / 0.4035` | **`0.6960`** | **`0.4053`** | **`0.6715`** | `high`: `0.0000 / 0.0000 / 0.0000` |
| **Mendeley** (`low/med/high`) | Baseline (`1,000`) | **GradientBoosting** *(CV Best)* | `0.6102 /` **`0.4342`** | `0.5920` | `0.3965` | `0.6229` | `high`: **`0.0319 / 0.1000 / 0.0484`** |
| **SETAP** (`SE_Process_grade`) | `T1` (`13`) | MajorityBaseline | `0.6873 / 0.4072` | `0.6923` | `0.4091` | `0.5664` | `F`: `0 / 0 / 0` (`4`) |
| **SETAP** (`SE_Process_grade`) | `T1` (`13`) | **RandomForest** *(CV Best)* | **`0.7182 / 0.6246`** | **`0.7692`** | **`0.7451`** | **`0.7753`** | `F`: **`0.6000 / 0.7500 / 0.6667`** |
| **SETAP** (`SE_Process_grade`) | `T1` (`13`) | GradientBoosting | `0.6187 / 0.5217` | `0.6923` | `0.6750` | `0.7038` | `F`: `0.5000 / 0.7500 / 0.6000` |
| **SETAP** (`SE_Process_grade`) | `T2` (`15`) | MajorityBaseline | `0.6606 / 0.3978` | `0.6667` | `0.4000` | `0.5333` | `F`: `0 / 0 / 0` (`5`) |
| **SETAP** (`SE_Process_grade`) | `T2` (`15`) | RandomForest | `0.6532 / 0.5593` | `0.6667` | `0.6032` | `0.6561` | `F`: `0.5000 / 0.4000 / 0.4444` |
| **SETAP** (`SE_Process_grade`) | `T2` (`15`) | **GradientBoosting** *(CV Best)* | **`0.6927 / 0.6359`** | **`0.8000`** | **`0.7847`** | **`0.8038`** | `F`: **`0.6667 / 0.8000 / 0.7273`** |
| **SETAP** (`SE_Process_grade`) | `T6` (`15`) | MajorityBaseline | `0.6606 / 0.3978` | `0.6667` | `0.4000` | `0.5333` | `F`: `0 / 0 / 0` (`5`) |
| **SETAP** (`SE_Process_grade`) | `T6` (`15`) | RandomForest | `0.6397 / 0.5285` | `0.8000` | `0.7205` | `0.7702` | `F`: `1.0000 / 0.4000 / 0.5714` |
| **SETAP** (`SE_Process_grade`) | `T6` (`15`) | **GradientBoosting** *(CV Best)* | **`0.6427 / 0.5669`** | **`0.8000`** | **`0.7847`** | **`0.8038`** | `F`: **`0.6667 / 0.8000 / 0.7273`** |

---

## 6. Generated Reports, Charts, Tables & Model Files

- **Reports:**
  - [docs/public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md)
  - [experiments/PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md)
  - [experiments/TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md)
  - [experiments/EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md)
  - [experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md](file:///E:/ProjectGuard/experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md)
  - [experiments/README.md](file:///E:/ProjectGuard/experiments/README.md)
  - [experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md](file:///E:/ProjectGuard/experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md)
- **Metric Tables & Summaries:** `experiments/evaluation/evaluation_results.json`, `experiments/evaluation/comparison_tables.csv`, `experiments/evaluation/final_audit_summary.json`, `experiments/models/training_summary.json`.
- **Charts (`7` SVGs under `experiments/evaluation/charts/`):** `dataset_target_distributions.svg`, `mendeley_model_comparison.svg`, `mendeley_per_class_metrics.svg`, `mendeley_confusion_matrices.svg`, `setap_model_comparison.svg`, `setap_confusion_matrices.svg`, `top_feature_importances.svg`.
- **Model Files (`12` `.joblib` files under `experiments/models/`):** `3` Mendeley classifiers + `9` SETAP (`T1`, `T2`, `T6`) classifiers.

---

## 7. Remaining Limitations

1. Neither dataset supplies ProjectGuard's core skill-matching inputs (`student_skill_level`, `skill_gap`, `technology_familiarity`, `number_of_requirements`, `number_of_features`), nor binary `FEASIBLE / NOT_FEASIBLE` outcomes.
2. Mendeley reflects enterprise IT risk (`UAH` budgets up to `865,827`, effort up to `100,000h`), while SETAP reflects SFSU semester-long teamwork process grades (`n=64–74`, missing team IDs across intervals, `15` global teams with SFSU-only records).

---

## 8. Dataset License Notes

- **UCI SETAP:** `CC BY-NC 4.0` — non-commercial research with attribution (`ATTRIBUTION_CC_BY_NC_4.0.txt`); commercial redistribution disallowed.
- **Mendeley (`Risk of IT project failure`):** Local license/DOI absent; stored locally as `.npz` split arrays for non-redistributed experiment use only (**NEEDS REVIEW** before sharing).

---

## 9. Confirmation of Production Isolation

Verified programmatically ([final_audit_summary.json](file:///E:/ProjectGuard/experiments/evaluation/final_audit_summary.json)) and via read-only `mysql` inspection:
- **React frontend (`frontend/`):** Unchanged (`0` modifications).
- **Spring Boot backend (`backend/`):** Unchanged (`0` modifications).
- **MySQL (`projectguard.ml_dataset`):** Unchanged (`9` rows, `0` `VALIDATED`, `0` `FEASIBLE`, `0` `NOT_FEASIBLE`; zero public data mixed in).
- **Production ML service (`ml-service/`):** Unchanged; `MIN_TRAINING_RECORDS: int = 50` gate intact; `ml-service/models/` remains empty (`0` models).
- **Git history:** Zero commits or pushes performed (`git status --short` shows only `docs/public-dataset-inspection.md` and `experiments/`).

---

## 10. Exact Reproduction Commands

```powershell
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\run_preprocessing.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\verify_preprocessing.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\run_training.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\verify_models.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\evaluation\evaluate_all.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\evaluation\plot_charts.py
E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\evaluation\final_audit.py
```

