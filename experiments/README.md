# ProjectGuard Public Dataset ML Experiments

> **PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA**  
> All scripts and outputs inside `experiments/` run strictly on external public benchmark datasets for exploratory research only. Production `ml-service/` (`ml-service/models/` = `0` models), MySQL `projectguard`, Spring Boot backend, and React frontend remain completely isolated and unchanged.

---

## 1. Dataset Locations & Sources

1. **Mendeley IT Project Risk Dataset** (`experiments/Risk of IT project failure/it_project_dataset_risk.csv`, `.xlsx`)
   - `5,000` synthetic/simulated enterprise IT projects (`;` delimiter, `,` decimals), target `target_project_risk_class` (`low` / `medium` / `high`).
   - XLSX OpenXML metadata attributes modification to **Елена Шаповалова** (`2026-11-01`). Local folder includes no `LICENSE` or `README` file; treat outputs as local non-redistributed research artifacts only until external licensing is confirmed.
2. **UCI SETAP Process Dataset** (`experiments/SETAP PROCESS DATA CORRECT AS FIE2016/setapProcessT1.csv`–`setapProcessT11.csv`, `README.txt`)
   - San Francisco State University Software Engineering Team Assessment and Prediction (SETAP) Project v0.7 by **Dragutin Petkovic**, **Marc Sosnick-Perez**, et al. (NSF `NSF-TUES1140172`, FIE 2016).
   - Licensed under **Creative Commons Attribution-NonCommercial 4.0 International (`CC BY-NC 4.0`)** — non-commercial research with attribution permitted; commercial use prohibited.
   - `74` unique student teams (`T1`: `64`, `T4`: `63`, `T2/T3/T5–T11`: `74`), target `SE Process grade` (`A` / `F`). `setapProductT*` files are not present (`BLOCKED`).

---

## 2. Required Python Dependencies

Use the isolated Python 3.12 virtual environment already present at `E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe` (zero extra packages need to be installed; charting uses pure-Python SVG output):
- `pandas==2.2.3`
- `numpy==1.26.4`
- `scikit-learn==1.5.2`
- `scipy==1.13.1`
- `joblib==1.4.2`

---

## 3. Execution Order & Reproducibility Commands

Run commands sequentially from `E:\ProjectGuard` (all inputs read-only; all outputs written inside `experiments/`):

1. **Step 2 — Preprocessing & Feature Preparation (`experiments/preprocessing/`):**
   ```powershell
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\run_preprocessing.py
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\preprocessing\verify_preprocessing.py
   ```
2. **Step 3 — Experimental Model Training (`experiments/training/`, train split CV only):**
   ```powershell
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\run_training.py
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\training\verify_models.py
   ```
3. **Step 4 — Held-Out Evaluation & SVG Charts (`experiments/evaluation/`):**
   ```powershell
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\evaluation\evaluate_all.py
   E:\ProjectGuard\ml-service\.venv312\Scripts\python.exe E:\ProjectGuard\experiments\evaluation\plot_charts.py
   ```

---

## 4. Saved Outputs Directory Map

- **Inspection Report (Step 1):** [docs/public-dataset-inspection.md](file:///E:/ProjectGuard/docs/public-dataset-inspection.md)
- **Preprocessed Artifacts & Configs:** `experiments/preprocessing/artifacts/` (`mendeley/`, `setap/{T1,T2,T6}/`, `product_dataset_status.json`), documented in [PREPROCESSING_REPORT.md](file:///E:/ProjectGuard/experiments/PREPROCESSING_REPORT.md)
- **Experimental Models & Logs:** `experiments/models/` (`mendeley/`, `setap/{T1,T2,T6}/`) & `experiments/training/logs/`, documented in [TRAINING_REPORT.md](file:///E:/ProjectGuard/experiments/TRAINING_REPORT.md)
- **Evaluations & SVG Charts:** `experiments/evaluation/` (`evaluation_results.json`, `comparison_tables.csv`, `charts/*.svg`), documented in [EVALUATION_REPORT.md](file:///E:/ProjectGuard/experiments/EVALUATION_REPORT.md)
- **Full Research Report (Step 5):** [PUBLIC_DATA_EXPERIMENT_REPORT.md](file:///E:/ProjectGuard/experiments/PUBLIC_DATA_EXPERIMENT_REPORT.md)
- **Completion Audit (Step 6):** [FINAL_PUBLIC_EXPERIMENT_AUDIT.md](file:///E:/ProjectGuard/experiments/FINAL_PUBLIC_EXPERIMENT_AUDIT.md)

