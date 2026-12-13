# ProjectGuard Public Dataset Experiments — Closeout & Handoff Report

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> **Handoff Date:** 2026-12-11  
> **Git Branch:** `main` (uncommitted research artifacts only; zero commits/pushes made)  
> **Production State:** React frontend, Spring Boot backend, MySQL (`projectguard`), and production ML service (`ml-service/models/` = `0` models) remain completely unchanged and isolated.

---

## 1. Closeout Verification & Preservation Summary

1. **No Retraining or Code Mutation:** Existing experimental models (`12` `.joblib` files under [experiments/models/](file:///E:/ProjectGuard/experiments/models)), preprocessing artifacts, scripts, charts, and reports were preserved verbatim without retraining or modification.
2. **Production Isolation Confirmed:** `ml-service/` code and `ml-service/models/` (`0` models; `MIN_TRAINING_RECORDS: int = 50`, `MIN_CLASS_COUNT: int = 5` in [model_trainer.py](file:///E:/ProjectGuard/ml-service/app/model_trainer.py#L22-L25)), `backend/`, `frontend/`, MySQL schema/records, and raw public datasets (`Risk of IT project failure/` and `SETAP PROCESS DATA CORRECT AS FIE2016/`) remain untouched.
3. **Documentation Accuracy Verified:** [experiments/README.md](file:///E:/ProjectGuard/experiments/README.md), [PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md), [TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md), [EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md), [PUBLIC_DATA_EXPERIMENT_REPORT.md](file:///E:/ProjectGuard/experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md), [FINAL_PUBLIC_EXPERIMENT_AUDIT.md](file:///E:/ProjectGuard/experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md), and [public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md) accurately report exact dataset sizes, target distributions, removed leakage/protected columns, train-CV vs. held-out test metrics, schema mismatch vs. ProjectGuard (`0/10` exact matches in Mendeley, `1/10` in SETAP), and all statistical/licensing limitations.

---

## 2. What Is Completed (Steps 1–6)

| Step | Scope & Verified Deliverables | Status |
|---|---|---|
| **Step 1 — Dataset Inspection** | Audited Mendeley (`5,000` rows x `30` cols) and UCI SETAP (`793` team-interval rows across `T1–T11`, `74` unique teams, `85` cols); identified `6` post-outcome leakage columns and `0/10` + `1/10` schema overlap in [public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md). | **COMPLETED** |
| **Step 2 — Leakage-Free Preprocessing** | Built reproducible `80/20` train-fitted pipelines (`random_state=42`): Mendeley (`4,000/1,000`, `23 -> 38` encoded features) and SETAP isolated early intervals (`T1=64 -> 51/13 x 81`, `T2=74 -> 59/15 x 82`, `T6=74 -> 59/15 x 82`; gender attributes excluded, `T1–T11` never pooled). Verified in [PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md). | **COMPLETED** |
| **Step 3 — Experimental Model Training** | Trained `MajorityBaseline`, `RandomForest`, and `GradientBoosting` strictly on training splits (`5`-fold CV on Mendeley; `5x10` repeated CV on SETAP `T1/T2/T6`); saved `12` `.joblib` models exclusively inside [experiments/models/](file:///E:/ProjectGuard/experiments/models). Documented in [TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md). | **COMPLETED** |
| **Step 4 — Held-Out Evaluation & Charts** | Evaluated all `12` models once on untouched test splits: Mendeley best CV `GradientBoosting` (`Test Macro F1 = 0.3965`, `high` recall `3/30 = 0.1000`), `RandomForest` (`Test Macro F1 = 0.4053`, `high` recall `0/30`); SETAP CV-selected models (`T1 RF Macro F1 = 0.7451`, `T2 GB = 0.7847`, `T6 GB = 0.7847`). Generated `7` SVG charts under [experiments/evaluation/charts/](file:///E:/ProjectGuard/experiments/evaluation/charts). Documented in [EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md). | **COMPLETED** |
| **Step 5 — Research Report & README** | Compiled 23-section [PUBLIC_DATA_EXPERIMENT_REPORT.md](file:///E:/ProjectGuard/experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md) and reproduction guide [experiments/README.md](file:///E:/ProjectGuard/experiments/README.md). | **COMPLETED** |
| **Step 6 — Final Reproducibility & Audit** | Executed [final_audit.py](file:///E:/ProjectGuard/experiments/evaluation/final_audit.py) end-to-end (`reproducibility_exact_match: true`, `production_models_count: 0`, `production_gate_intact: true`, `non_experiment_changes: []`). Finalized [FINAL_PUBLIC_EXPERIMENT_AUDIT.md](file:///E:/ProjectGuard/experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md). | **COMPLETED** |

---

## 3. What Remains Blocked, Licensing & Experimental Limitations

### Blocked Experiments (`BLOCKED`)
1. **UCI SETAP SE Product Grade Experiment — `BLOCKED`:**
   - Verified in [product_dataset_status.json](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/product_dataset_status.json): `0` `setapProductT*.csv` files and `0` `productLetterGrade` columns exist in `experiments/SETAP PROCESS DATA CORRECT AS FIE2016/`. Per `README.txt`, SE Process and SE Product are distinct evaluation outcomes; product grades were neither derived nor fabricated.
2. **ProjectGuard Production ML Training & Activation — `BLOCKED`:**
   - As documented in [FINAL_PUBLIC_EXPERIMENT_AUDIT.md](file:///E:/ProjectGuard/experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md), MySQL `projectguard.ml_dataset` currently holds `9` total records with **`0` `VALIDATED`**, **`0` `FEASIBLE`**, and **`0` `NOT_FEASIBLE`** outcomes — below the production gate (`MIN_TRAINING_RECORDS: int = 50`, `MIN_CLASS_COUNT: int = 5`). Production registry (`ml-service/models/`) remains empty (`0` models).

### Licensing & Scientific Limitations (`NEEDS REVIEW`)
1. **Unverified Mendeley Dataset License (`experiments/Risk of IT project failure/`):**
   - No `LICENSE` or `README` file is bundled in the local download directory, and no verified external DOI/license URL was confirmed. All derived Mendeley split arrays (`.npz`) and models remain **strictly local, non-redistributed research artifacts** until original Mendeley Data licensing terms are confirmed.
2. **UCI SETAP License (`CC BY-NC 4.0`):**
   - Permits non-commercial academic/research reuse with attribution ([ATTRIBUTION_CC_BY_NC_4.0.txt](file:///E:/ProjectGuard/experiments/preprocessing/artifacts/setap/ATTRIBUTION_CC_BY_NC_4.0.txt)); **commercial use is prohibited**.
3. **Experimental Limitations & Non-Transferability to Production:**
   - **Mendeley minority `high`-risk weakness:** Removing the `6` post-outcome leakage columns shows pre-start metadata alone cannot reliably detect the `3.02%` `high`-risk class (`RF` `0/30` recall; `GB` `3/30` recall at `0.0319` precision).
   - **SETAP small-sample variance & omitted team IDs:** `n = 64–74` produces wide `5x10` CV `Macro F1` standard deviations (`±0.11–0.17`), and omitted `teamNumber`/`year`/`semesterId` columns prevent cross-interval team-grouped validation.
   - **Target & feature mismatch:** Neither public dataset provides student skill assessments (`student_skill_level`, `skill_gap`, `technology_familiarity`, `number_of_requirements`, `number_of_features`) or academic `FEASIBLE / NOT_FEASIBLE` labels. Public experimental models must **never** be moved into `ml-service/models/` or mixed into `projectguard.ml_dataset`.

---

## 4. Git Status Review (`main`)

Checked with `git status --short` and `git status -uall --short` (zero commits, pushes, deletions, or cleanups performed):
- **Modified / Staged / Deleted Tracked Files:** `0` (all production application files clean).
- **Untracked Files / Directories (`git status --short`):**
  - `?? docs/public-dataset-inspection.md` (`1` file — Step 1 inspection report)
  - `?? experiments/` (`88` untracked tracked-eligible files across raw datasets, scripts, artifacts, models, SVGs, and reports, including this handoff document `[88]` — note runtime `.log` files in `experiments/training/logs/` are ignored by `.gitignore`):
    - Reports & README (`7`): `README.md`, `PREPROCESSING_REPORT.md`, `TRAINING_REPORT.md`, `EVALUATION_REPORT.md`, `PUBLIC_DATA_EXPERIMENT_REPORT.md`, `FINAL_PUBLIC_EXPERIMENT_AUDIT.md`, `EXPERIMENT_HANDOFF.md`
    - Original Unmodified Datasets (`14`): `Risk of IT project failure/{it_project_dataset_risk.csv,it_project_dataset_risk.xlsx}` (`2`), `SETAP PROCESS DATA CORRECT AS FIE2016/{README.txt,setapProcessT1.csv..setapProcessT11.csv}` (`12`)
    - Preprocessing Scripts & Local Artifacts (`32`): `5` Python scripts in `experiments/preprocessing/` + `27` artifact files under `experiments/preprocessing/artifacts/` (`mendeley/`, `setap/{T1,T2,T6}/`, `product_dataset_status.json`, `preprocessing_run_summary.json`)
    - Training Scripts & Experimental Models (`22`): `4` Python scripts in `experiments/training/` + `18` model/result files under `experiments/models/` (`12` `.joblib` models + `6` `.json` logs/summaries)
    - Evaluation Scripts, Tables & Charts (`13`): `3` Python scripts (`evaluate_all.py`, `plot_charts.py`, `final_audit.py`), `3` data summaries (`evaluation_results.json`, `comparison_tables.csv`, `final_audit_summary.json`), and `7` SVGs under `experiments/evaluation/charts/`

---

## 5. Requirements for Future Production ML Training (Next Stage)

Before `ml-service` training and model activation can proceed safely (per [outcome-data-collection.md](file:///E:/ProjectGuard/docs/outcome-data-collection.md) and [model_trainer.py](file:///E:/ProjectGuard/ml-service/app/model_trainer.py)):
1. **Accumulate Authentic Verified Student Outcomes:** Collect at least **`50` `VALIDATED` completed-project rows** in MySQL `projectguard.ml_dataset` (currently `9` unvalidated / `0` `VALIDATED`).
2. **Satisfy Dual-Class & Diversity Requirements:** Ensure both `FEASIBLE` and `NOT_FEASIBLE` outcomes are genuinely represented (`>= MIN_CLASS_COUNT` = `5` per class minimum; recommended balanced cohorts across **`>= 2` distinct `student_profile_id` groups per class** so `StratifiedGroupKFold` / grouped splitting runs without leakage or single-class folds).
3. **Complete All 10 Baseline Features Without Defaults:** Populate observed registration-time `student_skill_level`, `skill_gap`, `project_complexity`, `team_size`, `available_hours_per_week` (distinct from `StudentProfile.availableTimeWeeks`), `technology_familiarity`, `number_of_requirements`, `number_of_features`, `previous_experience`, and `estimated_effort` inside validated ranges.
4. **Enforce Independent Admin Verification:** Require student outcome submission (`evidence >= 10` chars + completion metrics) followed by `ADMIN` review (`verifiedBy != student.user`) backed by faculty/guide sign-off, submission records, and working repository/artifact links.
5. **Preserve Strict Public-Data Separation:** Keep `experiments/models/` archival only; trigger production training exclusively through the authenticated production pipeline (`POST /api/ml-dataset/pipeline/run` or `ml-service` `/model/train` after the `>= 50` dual-class gate passes) and require explicit review of grouped CV metrics, confusion matrices, and minority-class recall before activating any production model.

