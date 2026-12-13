# ProjectGuard Step 3 — Public Dataset Experimental Model Training Report

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> All training and cross-validation metrics below come exclusively from public datasets inside `E:\ProjectGuard\experiments\` using Step 2 **training splits only**. Held-out test splits (`X_test`, `y_test`) remain completely untouched for Step 4. Production `ml-service/` code, endpoints, database tables, and `ml-service/models/` (`0` models) remain completely unchanged.

---

## 1. Training Pipeline, Scripts & Saved Artifacts

- **Training Scripts:**
  - [train_mendeley.py](file:///E:/ProjectGuard/experiments/training/train_mendeley.py)
  - [train_setap.py](file:///E:/ProjectGuard/experiments/training/train_setap.py)
  - [run_training.py](file:///E:/ProjectGuard/experiments/training/run_training.py)
  - [verify_models.py](file:///E:/ProjectGuard/experiments/training/verify_models.py)
- **Training Logs:**
  - [mendeley_training.log](file:///E:/ProjectGuard/experiments/training/logs/mendeley_training.log)
  - [setap_training.log](file:///E:/ProjectGuard/experiments/training/logs/setap_training.log)
- **Experimental Model Registry (`experiments/models/`, completely separate from production `ml-service/models/`):**
  - **Mendeley (`target_project_risk_class`, `n_train = 4,000 x 38`):**
    - [mendeley_risk_majority_baseline.joblib](file:///E:/ProjectGuard/experiments/models/mendeley/mendeley_risk_majority_baseline.joblib)
    - [mendeley_risk_random_forest.joblib](file:///E:/ProjectGuard/experiments/models/mendeley/mendeley_risk_random_forest.joblib)
    - [mendeley_risk_gradient_boosting.joblib](file:///E:/ProjectGuard/experiments/models/mendeley/mendeley_risk_gradient_boosting.joblib)
    - Config & CV JSON: [mendeley/training_results.json](file:///E:/ProjectGuard/experiments/models/mendeley/training_results.json)
  - **UCI SETAP (`SE_Process_grade`, separate experiments `T1`, `T2`, `T6`):**
    - `T1` (`n_train = 51 x 81`): `setap_t1_process_{majority_baseline,random_forest,gradient_boosting}.joblib` + [T1/training_results.json](file:///E:/ProjectGuard/experiments/models/setap/T1/training_results.json)
    - `T2` (`n_train = 59 x 82`): `setap_t2_process_{majority_baseline,random_forest,gradient_boosting}.joblib` + [T2/training_results.json](file:///E:/ProjectGuard/experiments/models/setap/T2/training_results.json)
    - `T6` (`n_train = 59 x 82`): `setap_t6_process_{majority_baseline,random_forest,gradient_boosting}.joblib` + [T6/training_results.json](file:///E:/ProjectGuard/experiments/models/setap/T6/training_results.json)
  - Combined JSON summaries: [training_summary.json](file:///E:/ProjectGuard/experiments/models/training_summary.json), [setap_training_results.json](file:///E:/ProjectGuard/experiments/models/setap/setap_training_results.json).

---

## 2. Section A — Mendeley IT Project Risk Training (`target_project_risk_class`)

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**

### 2.1 Configuration & Leakage Controls
- **Training Split Used:** `X_train (4000, 38)`, `y_train (4000,)` (`low = 2,769`, `medium = 1,110`, `high = 121`).
- **Held-Out Test Split Status:** `X_test (1000, 38)` **untouched**.
- **Cross-Validation Strategy:** `StratifiedKFold(n_splits=5, shuffle=True, random_state=42)` fitted on `X_train` only.
- **Leakage Columns Excluded (`6`):** `schedule_delay_days`, `actual_duration_days`, `budget_overrun_pct`, `actual_budget_uah`, `deliverable_completion_pct`, `quality_score_1_5`.
- **Hyperparameters (`random_state = 42`):**
  - **MajorityBaseline:** `DummyClassifier(strategy="most_frequent")`
  - **RandomForest:** `n_estimators=200`, `max_depth=12`, `min_samples_split=5`, `min_samples_leaf=3`, `max_features="sqrt"`, `class_weight="balanced"`, `random_state=42`
  - **GradientBoosting:** `n_estimators=120`, `learning_rate=0.05`, `max_depth=3`, `min_samples_leaf=5`, `subsample=0.8`, per-fold `compute_sample_weight("balanced", y_tr_fold)`, `random_state=42`

### 2.2 5-Fold Stratified Cross-Validation Comparison (`X_train` Only)

| Model | Accuracy (Mean ± Std) | Balanced Accuracy | Macro F1 (Mean ± Std) | Weighted F1 | Minority `high` Recall (Mean) | `high` OOF F1 (`n=121`) |
|---|---:|---:|---:|---:|---:|---:|
| **MajorityBaseline** | `0.6923 ± 0.0005` | `0.3333` | `0.2727 ± 0.0001` | `0.5664` | `0.0000` | `0.0000` |
| **RandomForest** | **`0.7060 ± 0.0112`** | `0.4054` | `0.4035 ± 0.0099` | **`0.6736`** | `0.0000` | `0.0000` |
| **GradientBoosting** | `0.6102 ± 0.0208` | **`0.4616`** | **`0.4342 ± 0.0138`** | `0.6332` | **`0.2063`** | **`0.1247`** |

- **Best CV Model by Macro F1:** **`GradientBoosting`** (`f1_macro_mean = 0.4342`).
- **Minority-Class Finding:** Without outcome-time leakage columns, `RandomForest` (`class_weight="balanced"`) achieved slightly higher accuracy (`0.7060`) solely by favoring `low`/`medium` while recalling **`0 / 121` (`0.00%`)** `high`-risk projects in OOF predictions (`[[2460, 309, 0], [746, 364, 0], [67, 54, 0]]`). `GradientBoosting` with per-fold balanced sample weights was the only model able to recall `high`-risk cases (`25 / 121` = `20.66%` OOF recall; `[[1849, 789, 131], [419, 567, 124], [25, 71, 25]]`), trading overall accuracy (`0.6102`) for meaningful minority sensitivity.

---

## 3. Section B — UCI SETAP Process Grade Training (`SE_Process_grade`: `A` / `F`)

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**

### 3.1 Configuration & Small-Sample Validation Controls
- **Intervals Trained Separately (never concatenated):** **`T1`** (primary Milestone 1 baseline), **`T2`** (Milestone 2 specs), **`T6`** (cumulative `M1–M2` design phase). `T3–T5` and `T7–T11` excluded from early-stage experiments.
- **Excluded Protected Columns (`2`):** `femaleTeamMembersPercent`, `teamLeadGender`.
- **Cross-Validation Strategy:** `RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)` (`50` CV evaluations per model on `X_train` only; `X_test` untouched).
- **Hyperparameters (`random_state = 42`):**
  - **MajorityBaseline:** `DummyClassifier(strategy="most_frequent")`
  - **RandomForest:** `n_estimators=100`, `max_depth=4`, `min_samples_split=4`, `min_samples_leaf=3`, `max_features="sqrt"`, `class_weight="balanced"`, `random_state=42`
  - **GradientBoosting:** `n_estimators=60`, `learning_rate=0.05`, `max_depth=2`, `min_samples_leaf=3`, `subsample=0.8`, per-fold balanced `sample_weight`, `random_state=42`

### 3.2 Repeated 5x10 Stratified CV Comparison (`X_train` Only)

| Interval (`X_train` shape) | Model | Accuracy (Mean ± Std) | Balanced Accuracy | Macro F1 (Mean ± Std) | Weighted F1 | Minority `F` Recall (Mean) | Selected Best CV |
|---|---|---:|---:|---:|---:|---:|---|
| **`T1` Primary** (`51 x 81`) | MajorityBaseline | `0.6873 ± 0.0255` | `0.5000` | `0.4072 ± 0.0092` | `0.5602` | `0.0000` | — |
| **`T1` Primary** (`51 x 81`) | **RandomForest** | **`0.7182 ± 0.1283`** | **`0.6312`** | **`0.6246 ± 0.1733`** | **`0.6928`** | **`0.3967`** | **Selected (`T1`)** |
| **`T1` Primary** (`51 x 81`) | GradientBoosting | `0.6187 ± 0.1288` | `0.5350` | `0.5217 ± 0.1429` | `0.5985` | `0.3100` | — |
| **`T2` Separate** (`59 x 82`) | MajorityBaseline | `0.6606 ± 0.0121` | `0.5000` | `0.3978 ± 0.0044` | `0.5257` | `0.0000` | — |
| **`T2` Separate** (`59 x 82`) | RandomForest | `0.6532 ± 0.1116` | `0.5737` | `0.5593 ± 0.1363` | `0.6215` | `0.3250` | — |
| **`T2` Separate** (`59 x 82`) | **GradientBoosting** | **`0.6927 ± 0.0997`** | **`0.6434`** | **`0.6359 ± 0.1185`** | **`0.6788`** | **`0.4900`** | **Selected (`T2`)** |
| **`T6` Separate** (`59 x 82`) | MajorityBaseline | `0.6606 ± 0.0121` | `0.5000` | `0.3978 ± 0.0044` | `0.5257` | `0.0000` | — |
| **`T6` Separate** (`59 x 82`) | RandomForest | `0.6397 ± 0.1038` | `0.5464` | `0.5285 ± 0.1315` | `0.5998` | `0.2550` | — |
| **`T6` Separate** (`59 x 82`) | **GradientBoosting** | **`0.6427 ± 0.1121`** | **`0.5761`** | **`0.5669 ± 0.1337`** | **`0.6227`** | **`0.3700`** | **Selected (`T6`)** |

- **Limitations & Validation Caveats:**
  - High fold-to-fold variance (`±0.10–0.17` Macro F1 std) due to very small training sizes (`n = 51–59`) paired with `81–82` activity features.
  - Because `teamNumber`, `year`, and `semesterId` are unavailable in the CSV files, cross-interval team-grouped validation is not claimed; `T1`, `T2`, and `T6` represent separate milestone views of the same `74` SFSU cohort (`15` global teams have partial SFSU-only data).

---

## 4. Verification Summary

- `E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\run_training.py` → Exit `0`, `0` failures/warnings.
- `E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\verify_models.py` → Exit `0` (`ALL 12 EXPERIMENTAL MODELS LOADED AND INFERRED CLEANLY. PRODUCTION REGISTRY UNTOUCHED (0 MODELS).`).
- Held-out evaluation (`X_test`, `y_test`), test-set graphs, and final Step 4 comparative report were **not** started.
