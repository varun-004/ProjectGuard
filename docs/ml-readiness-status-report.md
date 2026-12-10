# ML Training Readiness Status Report (Item 6.3)

**Date:** 2026-12-10  
**Branch:** `ml-fixes`  
**Database Checked (Read-Only):** `projectguard` (`ml_dataset`)  
**Trained Model Registry (`ml-service/models/`):** Empty (`0` trained or active models)

---

## Current Dataset Counts & Class Balance (`projectguard.ml_dataset`)

| Metric (aligned with `/api/ml-dataset/statistics` & `/api/ml-dataset/governance/quality`) | Count | Notes |
|---|---:|---|
| Total records | **9** | All 9 existing rows are pre-Item-5 dev/QA artifacts ([docs/ml-dataset-provenance.md](file:///E:/ProjectGuard/docs/ml-dataset-provenance.md)). |
| Verified / training-eligible records (`VALIDATED`) | **0** | `0` eligible for supervised training. |
| Pending initial snapshot (`PENDING`) | **5** | Rows `1, 36, 37, 38, 39` (`PENDING_OUTCOME`). |
| Submitted awaiting admin verification (`SUBMITTED_FOR_VERIFICATION`) | **3** | Rows `8, 28, 31` (`PENDING_OUTCOME`). |
| Incomplete baseline features (`INCOMPLETE`) | **1** | Row `9` (`PENDING_OUTCOME`, missing weekly hours & effort). |
| Rejected (`REJECTED`) | **0** | — |
| Verified `FEASIBLE` outcomes | **0** | `0` validated `FEASIBLE` records. |
| Verified `NOT_FEASIBLE` outcomes | **0** | `0` validated `NOT_FEASIBLE` records. |
| Pending outcome (`PENDING_OUTCOME`) | **9** | `100%` of existing records lack verified outcome labels. |

---

## Eligibility Verdict (`50`-Record Dual-Class Gate)

- **Verdict:** **NOT ELIGIBLE — TRAINING BLOCKED (`TRAINING_BLOCKED` / `MODEL_TRAINING_PENDING`)**
- **Verified records present:** `0 / 50`
- **Verified records still needed:** **`50`** validated, feature-complete records total (`recordsNeededForTraining = 50`).
- **Missing per outcome class:**
  - Verified **`FEASIBLE`** records missing: at least **`2`** distinct-student records (both `dataset_splitter.py` stratified splitting and grouped splitting require `>= 2` verified examples across `>= 2` distinct student groups for each outcome class; Java governance requires `> 0` and recommends balanced dual-class coverage summing to **`>= 50`** total verified records).
  - Verified **`NOT_FEASIBLE`** records missing: at least **`2`** distinct-student records (minimum `>= 2` across `>= 2` distinct student profiles, with balanced collection toward the `50`-record threshold).
- **Important note on the existing `9` rows:** Six (`28, 31, 36–39`) are explicitly QA/E2E artifacts and two (`8, 9`) have missing baseline features / weak evidence; none should be promoted into real training data without user decision (`5.7`).

---

## Stop Notice for Item 6.4

Because **0 / 50** verified records exist (`FEASIBLE = 0`, `NOT_FEASIBLE = 0`), **Item 6.4 (Training and Activation)** is **STOPPED / BLOCKED**. No synthetic training records were generated, and no model was trained or activated.
