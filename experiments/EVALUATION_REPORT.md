# ProjectGuard Step 4 — Public Dataset Model Evaluation & Comparison Report

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> Held-out test-set evaluations (`X_test`, `y_test`) below were executed strictly once after Step 3 cross-validation model selection completed. Step 3 CV metrics and Step 4 held-out test metrics are reported separately. Production code, database, and `ml-service/models/` remain untouched.

---

## 1. Evaluation Artifacts & Charts Generated

- **Evaluation Scripts:** [evaluate_all.py](file:///E:/ProjectGuard/experiments/evaluation/evaluate_all.py), [plot_charts.py](file:///E:/ProjectGuard/experiments/evaluation/plot_charts.py)
- **Measured Output Tables:** [evaluation_results.json](file:///E:/ProjectGuard/experiments/evaluation/evaluation_results.json), [comparison_tables.csv](file:///E:/ProjectGuard/experiments/evaluation/comparison_tables.csv)
- **Generated Charts (`experiments/evaluation/charts/`):**
  1. [dataset_target_distributions.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/dataset_target_distributions.svg)
  2. [mendeley_model_comparison.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/mendeley_model_comparison.svg)
  3. [mendeley_per_class_metrics.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/mendeley_per_class_metrics.svg)
  4. [mendeley_confusion_matrices.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/mendeley_confusion_matrices.svg)
  5. [setap_model_comparison.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/setap_model_comparison.svg)
  6. [setap_confusion_matrices.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/setap_confusion_matrices.svg)
  7. [top_feature_importances.svg](file:///E:/ProjectGuard/experiments/evaluation/charts/top_feature_importances.svg)

![Dataset Target Distributions](evaluation/charts/dataset_target_distributions.svg)

---

## 2. Section A — Mendeley IT Project Risk Evaluation (`target_project_risk_class`)

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**

### 2.1 Train CV vs. Held-Out Test Comparison (`n_test = 1,000`: `low=693, medium=277, high=30`)

| Model | CV Acc (Mean ± Std) | CV Macro F1 | Test Acc | Test Balanced Acc | Test Macro Prec | Test Macro Rec | Test Macro F1 | Test Weighted Prec / Rec / F1 | Test ROC-AUC (OvR Macro) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **MajorityBaseline** | `0.6923 ± 0.0005` | `0.2727` | `0.6930` | `0.3333` | `0.2310` | `0.3333` | `0.2729` | `0.4802 / 0.6930 / 0.5673` | `0.5000` |
| **RandomForest** | **`0.7060 ± 0.0112`** | `0.4035` | **`0.6960`** | **`0.4077`** | **`0.4097`** | **`0.4077`** | **`0.4053`** | `0.6553 / 0.6960 /` **`0.6715`** | **`0.6661`** |
| **GradientBoosting** *(Selected by Train CV Macro F1)* | `0.6102 ± 0.0208` | **`0.4342`** | `0.5920` | `0.4062` | `0.4052` | `0.4062` | `0.3965` | `0.6658 / 0.5920 / 0.6229` | `0.6527` |

### 2.2 Per-Class Test Performance (Highlighting Minority `high` Risk Class)

| Model | Class | Precision | Recall | F1-score | Support |
|---|---|---:|---:|---:|---:|
| **MajorityBaseline** | `low` | `0.6930` | `1.0000` | `0.8187` | `693` |
| **MajorityBaseline** | `medium` | `0.0000` | `0.0000` | `0.0000` | `277` |
| **MajorityBaseline** | `high` | `0.0000` | `0.0000` | `0.0000` | `30` |
| **RandomForest** | `low` | `0.7570` | `0.8586` | `0.8046` | `693` |
| **RandomForest** | `medium` | `0.4720` | `0.3646` | `0.4114` | `277` |
| **RandomForest** | `high` | **`0.0000`** | **`0.0000`** | **`0.0000`** | `30` |
| **GradientBoosting** | `low` | `0.8101` | `0.6710` | `0.7340` | `693` |
| **GradientBoosting** | `medium` | `0.3735` | `0.4477` | `0.4072` | `277` |
| **GradientBoosting** | `high` | **`0.0319`** | **`0.1000`** | **`0.0484`** | `30` |

### 2.3 Held-Out Confusion Matrices (`[low, medium, high]`)

- **MajorityBaseline:** `[[693, 0, 0], [277, 0, 0], [30, 0, 0]]`
- **RandomForest:** `[[595, 98, 0], [176, 101, 0], [15, 15, 0]]`
- **GradientBoosting:** `[[465, 191, 37], [99, 124, 54], [10, 17, 3]]`

![Mendeley Model Comparison](evaluation/charts/mendeley_model_comparison.svg)
![Mendeley Per-Class Metrics](evaluation/charts/mendeley_per_class_metrics.svg)
![Mendeley Confusion Matrices](evaluation/charts/mendeley_confusion_matrices.svg)

**Honest Minority-Class Finding:** With the `6` outcome-time leakage columns removed, **neither tree ensemble reliably detects the `3.02%` `high`-risk class on held-out projects**. `RandomForest` predicted `0` high-risk cases (`0 / 30` recall, splitting high cases evenly across `low` and `medium`). `GradientBoosting` (selected on train CV `Macro F1 = 0.4342`) detected `3 / 30` (`10.00%` recall) at `3.19%` precision (`91` false alarms from `low`/`medium`). Pre-project features alone (`requirements_volatility_pct` `0.1785`, `complexity` `0.1079`, `risk_mitigation_maturity_1_5` `0.1027`) show moderate `low` vs `medium` separation (`ROC-AUC 0.653–0.666`) but insufficient separability for severe enterprise risk without execution-stage telemetry.

---

## 3. Section B — UCI SETAP Process Grade Evaluation (`SE_Process_grade`: `F=0`, `A=1`)

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**

### 3.1 Train CV (Repeated `5x10`) vs. Held-Out Test Comparison (`T1`, `T2`, `T6` Evaluated Separately)

| Interval (`n_test`) | Model | CV Acc (Mean ± Std) | CV Macro F1 (Mean ± Std) | Test Acc | Test Balanced Acc | Test Macro Prec / Rec / F1 | Test Weighted F1 | Test ROC-AUC | Test CM `[[TN(F), FP], [FN, TP(A)]]` |
|---|---|---:|---:|---:|---:|---|---:|---:|---|
| **`T1` Primary** (`13`) | MajorityBaseline | `0.6873 ± 0.0255` | `0.4072 ± 0.0092` | `0.6923` | `0.5000` | `0.3462 / 0.5000 / 0.4091` | `0.5664` | `0.5000` | `[[0, 4], [0, 9]]` |
| **`T1` Primary** (`13`) | **RandomForest** *(CV Best)* | **`0.7182 ± 0.1283`** | **`0.6246 ± 0.1733`** | **`0.7692`** | **`0.7639`** | **`0.7375 / 0.7639 / 0.7451`** | **`0.7753`** | **`0.8889`** | `[[3, 1], [2, 7]]` |
| **`T1` Primary** (`13`) | GradientBoosting | `0.6187 ± 0.1288` | `0.5217 ± 0.1429` | `0.6923` | `0.7083` | `0.6786 / 0.7083 / 0.6750` | `0.7038` | `0.8333` | `[[3, 1], [3, 6]]` |
| **`T2` Separate** (`15`) | MajorityBaseline | `0.6606 ± 0.0121` | `0.3978 ± 0.0044` | `0.6667` | `0.5000` | `0.3333 / 0.5000 / 0.4000` | `0.5333` | `0.5000` | `[[0, 5], [0, 10]]` |
| **`T2` Separate** (`15`) | RandomForest | `0.6532 ± 0.1116` | `0.5593 ± 0.1363` | `0.6667` | `0.6000` | `0.6136 / 0.6000 / 0.6032` | `0.6561` | `0.6400` | `[[2, 3], [2, 8]]` |
| **`T2` Separate** (`15`) | **GradientBoosting** *(CV Best)* | **`0.6927 ± 0.0997`** | **`0.6359 ± 0.1185`** | **`0.8000`** | **`0.8000`** | **`0.7778 / 0.8000 / 0.7847`** | **`0.8038`** | **`0.8000`** | `[[4, 1], [2, 8]]` |
| **`T6` Separate** (`15`) | MajorityBaseline | `0.6606 ± 0.0121` | `0.3978 ± 0.0044` | `0.6667` | `0.5000` | `0.3333 / 0.5000 / 0.4000` | `0.5333` | `0.5000` | `[[0, 5], [0, 10]]` |
| **`T6` Separate** (`15`) | RandomForest | `0.6397 ± 0.1038` | `0.5285 ± 0.1315` | **`0.8000`** | `0.7000` | **`0.8846 / 0.7000 / 0.7205`** | `0.7702` | `0.8400` | `[[2, 3], [0, 10]]` |
| **`T6` Separate** (`15`) | **GradientBoosting** *(CV Best)* | **`0.6427 ± 0.1121`** | **`0.5669 ± 0.1337`** | **`0.8000`** | **`0.8000`** | `0.7778 /` **`0.8000 / 0.7847`** | **`0.8038`** | **`0.9600`** | `[[4, 1], [2, 8]]` |

### 3.2 Per-Class Test Breakdown (`F` vs `A`)

| Interval | Model | Class `F` (`P / R / F1`, Support) | Class `A` (`P / R / F1`, Support) |
|---|---|---|---|
| `T1` | MajorityBaseline | `0.0000 / 0.0000 / 0.0000` (`4`) | `0.6923 / 1.0000 / 0.8182` (`9`) |
| `T1` | **RandomForest** | `0.6000 / 0.7500 / 0.6667` (`4`) | `0.8750 / 0.7778 / 0.8235` (`9`) |
| `T1` | GradientBoosting | `0.5000 / 0.7500 / 0.6000` (`4`) | `0.8571 / 0.6667 / 0.7500` (`9`) |
| `T2` | MajorityBaseline | `0.0000 / 0.0000 / 0.0000` (`5`) | `0.6667 / 1.0000 / 0.8000` (`10`) |
| `T2` | RandomForest | `0.5000 / 0.4000 / 0.4444` (`5`) | `0.7273 / 0.8000 / 0.7619` (`10`) |
| `T2` | **GradientBoosting** | `0.6667 / 0.8000 / 0.7273` (`5`) | `0.8889 / 0.8000 / 0.8421` (`10`) |
| `T6` | MajorityBaseline | `0.0000 / 0.0000 / 0.0000` (`5`) | `0.6667 / 1.0000 / 0.8000` (`10`) |
| `T6` | RandomForest | `1.0000 / 0.4000 / 0.5714` (`5`) | `0.7692 / 1.0000 / 0.8696` (`10`) |
| `T6` | **GradientBoosting** | `0.6667 / 0.8000 / 0.7273` (`5`) | `0.8889 / 0.8000 / 0.8421` (`10`) |

![UCI SETAP Model Comparison](evaluation/charts/setap_model_comparison.svg)
![UCI SETAP Confusion Matrices](evaluation/charts/setap_confusion_matrices.svg)
![Top Feature Importances](evaluation/charts/top_feature_importances.svg)

### 3.3 Methodological Interpretation & Caveats (SETAP)
- In `T1`, `T2`, and `T6`, **the CV-selected model (`RandomForest` for `T1`, `GradientBoosting` for `T2` & `T6`) also achieved the highest held-out test `Macro F1`** (`0.7451` in `T1`, `0.7847` in `T2`/`T6`), beating `MajorityBaseline` (`0.400–0.409`) comfortably.
- However, `RepeatedStratifiedKFold` CV scores (`Macro F1` `0.6246 ± 0.1733` for `T1`, `0.6359 ± 0.1185` for `T2`, `0.5669 ± 0.1337` for `T6`) are **much more conservative** than the small single-holdout splits (`n_test = 13` or `15`, where shifting 1 team changes accuracy by `6.7%–7.7%`).
- Note in `T2` and `T6`, `lateIssueCount` emerges as a top predictor (`importance 0.201` in `T2`, `0.135` in `T6`) because instructor-flagged late issues during Milestone 2 directly foreshadow end-of-semester `F` process grades, whereas `T1` (`lateIssueCount` always `0`) relies on student survey response count and early meeting consistency.
- Intervals `T1`–`T11` were **never concatenated**, and cross-interval team-level validation cannot be claimed because `teamNumber`, `year`, and `semesterId` are absent from the CSVs.

---

## 4. Product Grade Experiment Status (`BLOCKED`)

- **Status:** **`BLOCKED`** — `setapProductT*` CSV files and `productLetterGrade` columns do not exist in the downloaded archive. Product grades were neither derived nor fabricated.

