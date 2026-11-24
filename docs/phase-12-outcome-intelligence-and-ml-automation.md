# ProjectGuard — Phase 12: Real-World Project Outcome Intelligence & ML Feasibility Automation

## 1. Executive Summary

Phase 12 completes ProjectGuard's machine learning lifecycle by bridging student project execution outcomes with supervised feasibility prediction models. Rather than relying on synthetic data or unverified claims, Phase 12 operationalizes the feasibility prediction system using **authentic, verified, post-execution project outcome records**.

Phase 12 interconnects three preceding milestones:
- **Phase 9 (Dataset Collection & Validation Pipeline)**: 10-feature schema, strict numerical range constraints, validation rules, and export pipelines.
- **Phase 10 (Model Training, Evaluation & Registry)**: Dual-model framework (Random Forest & Gradient Boosting), hyperparameter optimization, class balance weighting, stratified splits, and model version registry.
- **Phase 11 (Execution Tracking & Risk Analysis)**: Milestones, granular tasks, real effort logging, five-dimensional risk scoring, and early warning detection.
- **Phase 12 (Outcome Intelligence & Automation)**: Authentic outcome collection, objective verification policy with assist heuristics, database-driven dataset governance, training readiness enforcement ($\ge 50$ verified records), and student feasibility predictions with explainability signals.

---

## 2. Architectural Guardrails & Invariants Preserved

In accordance with ProjectGuard's foundational design rules:
1. **Separation of Initial Features & Execution Outcomes**: When a project is registered or evaluated, its original 10-feature snapshot (student skill level, skill gap, complexity, team size, weekly hours, tech familiarity, requirements count, feature count, previous experience, estimated effort) is permanently preserved. Final execution metrics (actual effort, actual timeline, requirements achieved) are stored in dedicated execution columns and never overwrite baseline features.
2. **Anti-Fabrication & Strict Training Gate**: The system strictly enforces the threshold of $\ge 50$ authentic, verified project records containing both `FEASIBLE` and `NOT_FEASIBLE` classes. When the verified count is below this threshold, model training remains locked, and student predictions transparently return a `MODEL_TRAINING_PENDING` status with an advisory disclaimer and heuristic risk signals.
3. **No Self-Verification**: Students can submit execution outcomes and evidence for their own projects, but cannot approve or verify their own records. Verification is restricted to authorized faculty evaluators and administrators (`ROLE_ADMIN`).
4. **Ownership & Cross-Student Isolation**: Students cannot view or modify outcomes belonging to other students. Submissions are strictly bound to the authenticated JWT principal.
5. **Preservation of Phases 1–11**:
   - Phase 7 skill-gap calculations ($0.0 - 25.0$ scale) remain unchanged.
   - Phase 8 quality scoring and project recommendation matchers remain intact.
   - Phase 9 dataset validation rules and feature schemas remain intact.
   - Phase 11 five-dimensional execution risk models and early warning triggers remain intact.

---

## 3. Python ML Environment Architecture & Windows Security Resolution

### 3.1 Python 3.14 Diagnostic & Root Cause
During early Phase 12 development, testing the ML pipeline on Windows under Python 3.14.4 produced fatal DLL load errors:
```
ImportError: DLL load failed while importing _vector_sentinel: An Application Control policy has blocked this file.
```
Followed by downstream scikit-learn registry failures:
```
KeyError: '__reduce_cython__' in RadiusNeighborsClassifier / check_array
```
**Root Cause**: Python 3.14 is an unreleased/experimental development release. On Windows with Smart App Control or Windows Defender Application Control (WDAC) enabled, unsigned C-extension modules compiled for Python 3.14 (`_vector_sentinel.cp314-win_amd64.pyd`) are blocked by security policy, breaking core SciPy and Scikit-Learn Cython bindings.

### 3.2 Python 3.12 Production ML Virtual Environment
To resolve this without weakening OS security or modifying scikit-learn internals:
1. Isolated a dedicated production environment using official 64-bit Python 3.12:
   - Path: `E:\ProjectGuard\ml-service\.venv312`
   - Python Interpreter: `Python 3.12.10 (AMD64)`
2. Installed stable, cryptographically signed wheels:
   - `numpy==1.26.4`
   - `scipy==1.13.1`
   - `scikit-learn==1.5.2`
   - `pandas==2.2.3`
   - `joblib==1.4.2`
   - `threadpoolctl==3.5.0`
   - `fastapi==0.111.1`
   - `uvicorn[standard]==0.30.6`
   - `pydantic==2.8.2`
   - `pytest==8.3.2`
   - `httpx==0.27.2`
3. Documented exact pins in `ml-service/requirements-312.txt`.
4. Reverted custom NumPy stratified split workarounds in `ml-service/app/model_trainer.py`, restoring native scikit-learn `train_test_split`.
5. **Result**: 20/20 ML service unit and integration tests passed cleanly in 8.99s.

---

## 4. Database Schema Migration (Phase 12)

Phase 12 updates the MySQL schema via `backend/src/main/resources/schema-phase12.sql`:

```sql
-- Add SUBMITTED_FOR_VERIFICATION to validation_status enum
ALTER TABLE ml_dataset 
MODIFY COLUMN validation_status ENUM('PENDING', 'SUBMITTED_FOR_VERIFICATION', 'VALIDATED', 'REJECTED') 
NOT NULL DEFAULT 'PENDING';

-- Execution outcome metrics
ALTER TABLE ml_dataset
ADD COLUMN actual_completion_date DATE NULL,
ADD COLUMN actual_effort_hours INT NULL,
ADD COLUMN requirements_achieved INT NULL,
ADD COLUMN features_completed INT NULL,
ADD COLUMN timeline_variance_days INT NULL,
ADD COLUMN technical_difficulties TEXT NULL,
ADD COLUMN resource_limitations TEXT NULL,
ADD COLUMN delay_reasons TEXT NULL,
ADD COLUMN final_completion_status VARCHAR(50) NULL,
ADD COLUMN submitted_at DATETIME NULL,
ADD COLUMN verified_at DATETIME NULL,
ADD COLUMN verified_by_id BIGINT NULL,
ADD COLUMN rejection_reason TEXT NULL,
ADD COLUMN verification_notes TEXT NULL;

-- Foreign key for audit integrity
ALTER TABLE ml_dataset
ADD CONSTRAINT fk_ml_dataset_verified_by
FOREIGN KEY (verified_by_id) REFERENCES users(id) ON DELETE SET NULL;
```

---

## 5. Project Outcome Collection & Verification Workflow

```mermaid
flowchart TD
    A[Student Completes Project] --> B[Capture Initial 10-Feature Snapshot]
    B --> C[Fill Outcome Evidence: Effort, Dates, Completed Scope, Blockers]
    C --> D[Submit for Verification: Status = SUBMITTED_FOR_VERIFICATION]
    D --> E{Authorized Evaluator Audit}
    E -->|Objective Policy Pass| F[Approve: Status = VALIDATED, Outcome = FEASIBLE / NOT_FEASIBLE]
    E -->|Insufficient / Reject| G[Reject: Status = REJECTED + Mandatory Rejection Reason]
    F --> H{Total Verified >= 50 & Both Classes?}
    H -->|Yes| I[Dataset Training Gate Unlocked: Train Models]
    H -->|No| J[Dataset Quality Governance: MODEL_TRAINING_PENDING]
    G --> K[Student Reviews Feedback]
```

### 5.1 Outcome Collection Fields
- **Actual Completion Date**: Real calendar completion date.
- **Actual Effort Hours**: Verified cumulative effort logged by the team.
- **Requirements Achieved**: Number of agreed functional requirements delivered.
- **Features Completed**: Count of demonstrable, tested software features.
- **Timeline Variance (Days)**: Negative (ahead of schedule), zero (on time), or positive (delayed).
- **Technical Difficulties**: Concrete engineering blockers encountered (e.g. database migration bottlenecks, memory leaks).
- **Resource Limitations**: Hardware, cloud credit, or team availability constraints.
- **Reasons for Delay / Failure**: Root causes if milestones were missed.
- **Final Project Completion Status**: `COMPLETED`, `PARTIALLY_COMPLETED`, or `ABANDONED`.
- **Quality & Acceptance Evidence**: Public repository URL, deployment URL, documentation link, or defense notes.

### 5.2 Objective Evaluation Policy & Assistance Engine
Evaluators are assisted by an objective heuristic evaluation engine (`getOutcomeEvaluationAssistance`) that scores the submission against standardized criteria:
1. **Requirements Completion Ratio**: $\ge 80\%$ required for baseline feasibility.
2. **Features Completion Ratio**: $\ge 75\%$ required for baseline feasibility.
3. **Effort Variance Ratio**: Actual effort within $0.5\times$ to $2.0\times$ of original estimate.
4. **Timeline Adherence**: Completion within $\le 30$ days of scheduled delivery date.
5. **Project Non-Abandonment**: Project must have reached `COMPLETED` or substantive `PARTIALLY_COMPLETED` status.

The engine provides a `suggestedOutcome` (`FEASIBLE` or `NOT_FEASIBLE`) alongside an explainable `policyRationale`, while leaving the final authoritative decision to the verified evaluator.

---

## 6. Dataset Quality Governance & Training Readiness Gate

The dataset governance service (`MlDatasetService.getDatasetQualityGovernance`) inspects authentic database records to evaluate model training feasibility:

| Metric | Verification Rule / Condition |
|---|---|
| **Total Records** | Exact row count in `ml_dataset` |
| **Submitted Records** | Records awaiting audit (`SUBMITTED_FOR_VERIFICATION`) |
| **Validated Records** | Approved records (`VALIDATED`) |
| **Rejected Records** | Rejected records (`REJECTED`) |
| **FEASIBLE Count** | Validated records with `actual_outcome = 'FEASIBLE'` |
| **NOT_FEASIBLE Count** | Validated records with `actual_outcome = 'NOT_FEASIBLE'` |
| **Missing Features** | Count of records with null values in any of the 10 required features |
| **Duplicate Records** | Records sharing identical feature signatures |
| **Training Eligible** | **`true` ONLY IF `validatedCount >= 50` AND `feasibleCount > 0` AND `notFeasibleCount > 0`** |

If training is ineligible, the system outputs the precise blocking reasons (e.g., `"Need at least 50 validated records (currently 0). Need at least 1 validated NOT_FEASIBLE record."`).

---

## 7. Real-World Feasibility Prediction Engine

When a student requests feasibility evaluation for a proposed or active project (`predictProjectFeasibilityForStudent`):

1. **Feature Extraction**: Extracts the student's profile baseline and project parameters:
   - Student skill level ($1.0 - 5.0$)
   - Skill gap from Phase 7 evaluation ($0.0 - 25.0$)
   - Project complexity (mapped: `EASY`=1.0, `MEDIUM`=2.5, `COMPLEX`=4.0, `ADVANCED`=5.0)
   - Planned team size ($1 - 10$)
   - Available weekly hours ($1 - 60$)
   - Technology familiarity ($1.0 - 5.0$)
   - Requirement count ($1 - 50$)
   - Feature count ($1 - 30$)
   - Previous project experience count ($0 - 20$)
   - Estimated total effort hours ($10 - 2000$)
2. **Model Availability Check**:
   - Queries `ml_model_registry` for an `ACTIVE` production model.
   - If found: calls ML microservice (`POST /predict`) to compute predicted class and confidence.
   - If not found (or $< 50$ verified records): returns status `MODEL_TRAINING_PENDING`.
3. **Explainability & Heuristic Signals**:
   - **Positive Factors**: Strong familiarity ($\ge 3.5$), healthy team size ($\ge 2$), manageable feature scope ($\le 7$), low skill gap ($\le 6.0$).
   - **Risk Signals**: High skill gap ($> 12.0$), extreme complexity with solo developer, velocity deficit ($> 25$ hrs/week required), excessive feature count ($> 10$).
   - **Personalized Recommendations**: Concrete advice (e.g. "Reduce requirement count by 20%", "Conduct prerequisite tutorials to close skill gap").
   - **Advisory Disclaimer**: Clearly states that predictions are guidance tools, pending full statistical training on $\ge 50$ verified records.

---

## 8. API Reference

### 8.1 Backend Endpoints (`/api/ml`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/ml/dataset/outcome/submit` | Student (`ROLE_STUDENT`, `ROLE_ADMIN`) | Submit project execution outcome and evidence |
| `GET` | `/api/ml/dataset/outcome/my-submissions` | Student (`ROLE_STUDENT`, `ROLE_ADMIN`) | List student's own outcome submissions |
| `GET` | `/api/ml/dataset/outcome/pending-verifications` | Admin (`ROLE_ADMIN`) | List pending outcome submissions for verification |
| `GET` | `/api/ml/dataset/outcome/{datasetId}/evaluation-assistance` | Admin (`ROLE_ADMIN`) | Get objective evaluation metrics, suggested class & rationale |
| `POST` | `/api/ml/dataset/outcome/{datasetId}/verify` | Admin (`ROLE_ADMIN`) | Approve (`VALIDATED`) or reject (`REJECTED`) an outcome |
| `GET` | `/api/ml/dataset/quality-governance` | Admin (`ROLE_ADMIN`) | Get database-driven data governance & training readiness |
| `POST` | `/api/ml/predict/student-profile` | Authenticated | Get feasibility prediction for a student & project with explainability |

### 8.2 ML Service Endpoints (Port 8000)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Service health status |
| `POST` | `/validate` | Validate raw dataset against Phase 9 schema and bounds |
| `POST` | `/train` | Train Random Forest & Gradient Boosting with registry versioning |
| `POST` | `/predict` | Real-time feasibility prediction with feature contribution explanations |
| `GET` | `/models` | List registered models and evaluation metrics |
| `GET` | `/models/active` | Get active model metadata and ROC-AUC / F1 scores |

---

## 9. Verification & Testing Evidence

### 9.1 Python ML Microservice Test Suite
Executed under Python 3.12 (`ml-service\.venv312`):
```powershell
pytest tests -v
```
**Results**:
```
tests/test_dataset.py::test_valid_dataset_passes PASSED                   [  5%]
tests/test_dataset.py::test_missing_required_column_fails PASSED         [ 10%]
tests/test_dataset.py::test_out_of_range_feature_fails PASSED            [ 15%]
tests/test_dataset.py::test_invalid_target_fails PASSED                  [ 20%]
tests/test_dataset.py::test_extreme_class_imbalance_fails PASSED         [ 25%]
tests/test_dataset.py::test_insufficient_sample_size_fails PASSED        [ 30%]
tests/test_dataset.py::test_duplicate_rows_warning PASSED                [ 35%]
tests/test_dataset.py::test_dataset_summary_statistics PASSED            [ 40%]
tests/test_dataset.py::test_dataset_validation_endpoint_valid PASSED     [ 45%]
tests/test_dataset.py::test_dataset_validation_endpoint_invalid PASSED   [ 50%]
tests/test_dataset.py::test_nan_handling_in_validation PASSED            [ 55%]
tests/test_dataset.py::test_categorical_complexity_mapping PASSED        [ 60%]
tests/test_dataset.py::test_large_valid_dataset PASSED                   [ 65%]
tests/test_model.py::test_training_pipeline_and_comparison PASSED        [ 70%]
tests/test_model.py::test_model_registry_lifecycle PASSED                [ 75%]
tests/test_model.py::test_predictor_with_mock_model PASSED              [ 80%]
tests/test_model.py::test_train_endpoint PASSED                          [ 85%]
tests/test_model.py::test_predict_endpoint PASSED                        [ 90%]
tests/test_model.py::test_models_list_endpoint PASSED                    [ 95%]
tests/test_model.py::test_active_model_endpoint PASSED                   [100%]

============================== 20 passed in 8.99s ==============================
```

### 9.2 Spring Boot Backend Test Suite
Executed with JDK 21 (`.\mvnw.cmd test`):
```
[INFO] Tests run: 111, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  01:25 min
```
Includes 8 Phase 12 specific tests in `Phase12OutcomeAndPredictionTest`:
- `testSubmitOutcome_Success`: Verifies outcome submission, evidence capture, snapshot preservation, status change to `SUBMITTED_FOR_VERIFICATION`.
- `testSubmitOutcome_EvidenceRequired`: Enforces non-blank evidence.
- `testSubmitOutcome_UnauthorizedStudent`: Rejects attempts by a student to submit outcomes for another student's project.
- `testVerifyOutcome_AdminApproval_Success`: Confirms admin verification, status transition to `VALIDATED`, audit timestamps, and verifier user recording.
- `testVerifyOutcome_StudentCannotSelfVerify`: Strictly enforces that a student cannot verify their own project outcome (`AccessDeniedException`).
- `testVerifyOutcome_NonAdminCannotVerify`: Rejects verification attempts by non-administrators.
- `testVerifyOutcome_RejectionRequiresReason`: Enforces mandatory rejection reason when an outcome is rejected.
- `testGetEvaluationAssistance_CalculatesCriteria`: Validates evaluation checklist heuristics and suggested outcome.
- `testGetDatasetQualityGovernance_TrainingGateLocked`: Confirms that training eligibility is strictly `false` when verified records are below 50.

### 9.3 Frontend Build Verification
Executed via Vite:
```powershell
npx vite build
```
**Results**:
```
✓ 164 modules transformed.
dist/index.html                   0.85 kB │ gzip:  0.42 kB
dist/assets/index-Dms-711G.css   57.65 kB │ gzip: 10.38 kB
dist/assets/index-D7U3O8c3.js   366.42 kB │ gzip: 96.86 kB
✓ built in 3.32s
```

---

## 10. Operational Guidelines

### 10.1 Running the Services
1. **Database**: MySQL 8.0 on `localhost:3306` with database `projectguard`. Run schema migrations if not applied.
2. **ML Service**:
   ```powershell
   cd ml-service
   .\.venv312\Scripts\Activate.ps1
   uvicorn app.main:app --reload --port 8000
   ```
3. **Backend**:
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
4. **Frontend**:
   ```powershell
   cd frontend
   npm run dev
   ```

### 10.2 Next Steps for Production Rollout
- As student cohorts complete their capstone projects, faculty evaluators review submissions via the **Dataset Quality & Verification Queue** tab.
- Once 50 authentic, verified projects are approved across both `FEASIBLE` and `NOT_FEASIBLE` categories, the admin unlocks model retraining via `POST /api/ml/train`.
- Active models automatically supersede the advisory rule-based engine, delivering production Random Forest and Gradient Boosting inference.

