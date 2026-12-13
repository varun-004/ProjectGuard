"""
ProjectGuard Phase 10 Model Tests
Tests for training pipeline, readiness gate, registry, and prediction.
All synthetic fixtures here are ephemeral in-memory test data, NEVER written to MySQL.
"""
import pytest
import numpy as np
import pandas as pd
from fastapi.testclient import TestClient

from app.model_trainer import (
    check_dataset_readiness,
    train_random_forest,
    train_gradient_boosting,
    evaluate_model,
    compare_models,
    select_best_model,
    run_training_pipeline,
    MIN_TRAINING_RECORDS,
)
from app.model_registry import ModelRegistry
from app.model_predictor import ModelPredictor
from app.main import app


@pytest.fixture
def sample_small_df():
    """Dataset with only 5 records (below the 50 threshold)."""
    return pd.DataFrame([
        {
            "student_skill_level": 3.0,
            "skill_gap": 4.0,
            "project_complexity": "MEDIUM",
            "team_size": 2,
            "available_hours_per_week": 20.0,
            "technology_familiarity": 3.0,
            "number_of_requirements": 5,
            "number_of_features": 4,
            "previous_experience": 1.0,
            "estimated_effort": 150.0,
            "actual_outcome": "FEASIBLE"
        }
        for _ in range(5)
    ])


@pytest.fixture
def sample_synthetic_60_df():
    """Synthetic balanced dataset with 60 authentic-format records for testing."""
    records = []
    np.random.seed(42)
    for i in range(60):
        is_feasible = (i % 2 == 0)
        records.append({
            "student_profile_id": (i // 3) + 1,
            "student_skill_level": float(np.clip(3.2 if is_feasible else 1.8 + np.random.normal(0, 0.3), 1.0, 4.0)),
            "skill_gap": float(np.clip(3.0 if is_feasible else 12.0 + np.random.normal(0, 1.0), 0.0, 25.0)),
            "project_complexity": "EASY" if is_feasible else ("HARD" if i % 4 == 1 else "MEDIUM"),
            "team_size": 3 if is_feasible else 1,
            "available_hours_per_week": float(np.clip(25.0 if is_feasible else 10.0 + np.random.normal(0, 2.0), 1.0, 80.0)),
            "technology_familiarity": float(np.clip(3.5 if is_feasible else 1.5 + np.random.normal(0, 0.2), 1.0, 4.0)),
            "number_of_requirements": int(np.clip(4 if is_feasible else 8, 1, 30)),
            "number_of_features": int(np.clip(3 if is_feasible else 6, 1, 20)),
            "previous_experience": float(np.clip(1.5 if is_feasible else 0.0, 0.0, 10.0)),
            "estimated_effort": float(np.clip(120.0 if is_feasible else 280.0, 10.0, 1000.0)),
            "actual_outcome": "FEASIBLE" if is_feasible else "NOT_FEASIBLE"
        })
    return pd.DataFrame(records)


def test_readiness_blocks_insufficient_records(sample_small_df):
    readiness = check_dataset_readiness(sample_small_df)
    assert readiness["is_ready"] is False
    assert readiness["total_records"] == 5
    assert readiness["required_records"] == MIN_TRAINING_RECORDS
    assert readiness["records_needed"] == 45
    assert any("Insufficient records" in r for r in readiness["blocked_reasons"])


def test_readiness_blocks_missing_class():
    # 60 records, all FEASIBLE (missing NOT_FEASIBLE)
    df = pd.DataFrame([
        {
            "student_skill_level": 3.0,
            "skill_gap": 2.0,
            "project_complexity": "EASY",
            "team_size": 2,
            "available_hours_per_week": 20.0,
            "technology_familiarity": 3.0,
            "number_of_requirements": 3,
            "number_of_features": 3,
            "previous_experience": 1.0,
            "estimated_effort": 100.0,
            "actual_outcome": "FEASIBLE"
        }
        for _ in range(60)
    ])
    readiness = check_dataset_readiness(df)
    assert readiness["is_ready"] is False
    assert any("NOT_FEASIBLE" in r for r in readiness["blocked_reasons"])


def test_readiness_passes_with_60_records(sample_synthetic_60_df):
    readiness = check_dataset_readiness(sample_synthetic_60_df)
    assert readiness["is_ready"] is True
    assert readiness["total_records"] == 60
    assert readiness["records_needed"] == 0
    assert len(readiness["blocked_reasons"]) == 0


def test_training_pipeline_and_comparison(sample_synthetic_60_df):
    result = run_training_pipeline(sample_synthetic_60_df)
    assert result["status"] == "TRAINING_COMPLETE"
    assert "RandomForest" in result["models"]
    assert "GradientBoosting" in result["models"]
    assert result["best_model"] in ["RandomForest", "GradientBoosting"]

    comparison = result["comparison"]
    for m in ["RandomForest", "GradientBoosting"]:
        assert "accuracy" in comparison[m]
        assert "f1_weighted" in comparison[m]
        assert "precision_weighted" in comparison[m]
        assert "recall_weighted" in comparison[m]
        assert "confusion_matrix" in comparison[m]
        assert "feature_importance" in comparison[m]


def test_model_registry_lifecycle(tmp_path, sample_synthetic_60_df):
    reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    status = reg.get_model_status()
    assert status["model_available"] is False
    assert status["active_version"] is None

    # Train a model
    result = run_training_pipeline(sample_synthetic_60_df)
    best_clf = result["models"][result["best_model"]]
    meta = {
        "algorithm": result["best_model"],
        "metrics": result["comparison"][result["best_model"]],
        "training_timestamp": "2026-11-11T12:00:00Z"
    }

    v1 = reg.save_model(best_clf, meta, activate=True)
    assert v1 == "v1"
    assert reg.get_active_version() == "v1"
    assert reg.list_versions() == ["v1"]

    # Verify model status
    status2 = reg.get_model_status()
    assert status2["model_available"] is True
    assert status2["active_version"] == "v1"
    assert status2["algorithm"] == result["best_model"]

    # Save a second version
    v2 = reg.save_model(best_clf, meta, activate=False)
    assert v2 == "v2"
    assert reg.get_active_version() == "v1"  # still v1 because activate=False
    assert reg.list_versions() == ["v1", "v2"]

    # Activate v2
    reg.activate_version("v2")
    assert reg.get_active_version() == "v2"


def test_model_predictor_validation_and_inference(tmp_path, sample_synthetic_60_df):
    reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    pred = ModelPredictor(registry=reg)

    # 1. No model available yet
    valid_features = {
        "student_skill_level": 3.0,
        "skill_gap": 4.0,
        "project_complexity": "MEDIUM",
        "team_size": 2,
        "available_hours_per_week": 20.0,
        "technology_familiarity": 3.0,
        "number_of_requirements": 4,
        "number_of_features": 3,
        "previous_experience": 1.0,
        "estimated_effort": 120.0
    }
    no_model_res = pred.predict(valid_features)
    assert no_model_res["status"] == "NO_MODEL"

    # 2. Validation error on invalid range
    invalid_features = valid_features.copy()
    invalid_features["student_skill_level"] = 10.0  # max is 4.0
    val_res = pred.predict(invalid_features)
    assert val_res["status"] == "VALIDATION_ERROR"
    assert len(val_res["errors"]) > 0

    # 3. Train and save model
    result = run_training_pipeline(sample_synthetic_60_df)
    reg.save_model(
        result["models"][result["best_model"]],
        {"algorithm": result["best_model"], "metrics": result["comparison"][result["best_model"]]},
        activate=True
    )

    # 4. Successful prediction
    pred_res = pred.predict(valid_features)
    assert pred_res["status"] == "SUCCESS"
    assert pred_res["prediction"] in ["FEASIBLE", "NOT_FEASIBLE"]
    assert 0.0 <= pred_res["probability"] <= 1.0
    assert pred_res["model_version"] == "v1"
    assert "disclaimer" in pred_res
    assert isinstance(pred_res["risk_factors"], list)


def test_fastapi_endpoints(sample_synthetic_60_df, tmp_path, monkeypatch):
    test_models_dir = str(tmp_path / "models")
    test_reg = ModelRegistry(models_dir=test_models_dir)
    test_pred = ModelPredictor(registry=test_reg)
    import app.main as main_mod
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", test_pred)

    client = TestClient(app)

    # Health check
    res = client.get("/health")
    assert res.status_code == 200

    # Model status endpoint
    res = client.get("/model/status")
    assert res.status_code == 200
    data = res.json()
    assert "model_available" in data

    # Train with empty records -> blocked (and must NOT read disk CSV)
    res = client.post("/model/train", json={"records": []})
    assert res.status_code == 200
    blocked_data = res.json()
    assert blocked_data["status"] == "TRAINING_BLOCKED"
    assert blocked_data["available_records"] == 0
    assert blocked_data["required_records"] == 50

    # Train with 60 records -> complete
    records = sample_synthetic_60_df.to_dict(orient="records")
    res = client.post("/model/train", json={"records": records})
    assert res.status_code == 200
    trained_data = res.json()
    assert trained_data["status"] == "TRAINING_COMPLETE"
    assert "best_model" in trained_data
    assert "active_version" in trained_data

    # Predict via API
    pred_payload = {
        "student_skill_level": 3.5,
        "skill_gap": 2.0,
        "project_complexity": "EASY",
        "team_size": 3,
        "available_hours_per_week": 25.0,
        "technology_familiarity": 3.8,
        "number_of_requirements": 3,
        "number_of_features": 3,
        "previous_experience": 2.0,
        "estimated_effort": 100.0
    }
    res = client.post("/model/predict", json=pred_payload)
    assert res.status_code == 200
    pdata = res.json()
    assert pdata["status"] == "SUCCESS"
    assert pdata["prediction"] in ["FEASIBLE", "NOT_FEASIBLE"]
    assert pdata["probability"] is not None


def test_fastapi_train_accepts_camel_case_java_dto_records(sample_synthetic_60_df, tmp_path, monkeypatch):
    """Verify /model/train parses camelCase MlDatasetRecordDto payloads without dropping fields to None."""
    test_reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    test_pred = ModelPredictor(registry=test_reg)
    import app.main as main_mod
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", test_pred)

    camel_records = []
    for idx, row in enumerate(sample_synthetic_60_df.to_dict(orient="records")):
        camel_records.append({
            "studentProfileId": (idx % 12) + 1,
            "projectId": 500 + idx,
            "studentSkillLevel": row["student_skill_level"],
            "skillGap": row["skill_gap"],
            "projectComplexity": row["project_complexity"],
            "teamSize": row["team_size"],
            "availableHoursPerWeek": row["available_hours_per_week"],
            "technologyFamiliarity": row["technology_familiarity"],
            "numberOfRequirements": row["number_of_requirements"],
            "numberOfFeatures": row["number_of_features"],
            "previousExperience": row["previous_experience"],
            "estimatedEffort": row["estimated_effort"],
            "actualOutcome": row["actual_outcome"],
        })

    client = TestClient(app)
    res = client.post("/model/train", json={"records": camel_records, "testSize": 0.20})
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "TRAINING_COMPLETE"
    assert body["train_size"] + body["test_size"] == 60


def test_empty_records_list_never_falls_back_to_csv(sample_synthetic_60_df, tmp_path, monkeypatch):
    """Explicitly passing records=[] (empty DB dataset) must never train from stale disk CSV."""
    from app.dataset_manager import DatasetManager
    import app.main as main_mod

    temp_data_dir = str(tmp_path / "data")
    temp_mgr = DatasetManager(data_dir=temp_data_dir)
    temp_mgr.export_dataset_csv(sample_synthetic_60_df, "projectguard_ml_dataset.csv")

    test_reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    test_pred = ModelPredictor(registry=test_reg)
    monkeypatch.setattr(main_mod, "manager", temp_mgr)
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", test_pred)

    client = TestClient(app)
    res = client.post("/model/train", json={"records": []})
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "TRAINING_BLOCKED"
    assert body["available_records"] == 0
    assert test_reg.get_active_version() is None


def test_training_pipeline_uses_group_aware_split_and_blocks_single_student(sample_synthetic_60_df):
    """run_training_pipeline uses StratifiedGroupKFold when student_profile_id exists and blocks 1-student leakage."""
    grouped_df = sample_synthetic_60_df.copy()
    grouped_df["student_profile_id"] = [((i // 2) % 10) + 1 for i in range(len(grouped_df))]

    res = run_training_pipeline(grouped_df)
    assert res["status"] == "TRAINING_COMPLETE"
    assert res["splitting_strategy"] == "StratifiedGroupKFold leak-free student-grouped split"
    assert res["train_size"] + res["test_size"] == 60

    single_student_df = sample_synthetic_60_df.copy()
    single_student_df["student_profile_id"] = 99
    blocked = run_training_pipeline(single_student_df)
    assert blocked["status"] == "TRAINING_BLOCKED"
    assert "at least 2 distinct student groups" in blocked["readiness"]["message"]


def test_evaluate_model_single_class_confusion_matrix_and_macro_metrics(sample_synthetic_60_df):
    """Confusion matrix must always be 2x2 and per-class/macro metrics populated even if a class is missing in y_test."""
    from app.dataset_preprocessor import get_feature_matrix

    X, y = get_feature_matrix(sample_synthetic_60_df)
    rf = train_random_forest(X, y)
    # Single-class slice (only FEASIBLE = 1)
    single_mask = y == 1
    metrics = evaluate_model(rf, X[single_mask], y[single_mask], "RandomForest")

    assert len(metrics["confusion_matrix"]) == 2
    assert len(metrics["confusion_matrix"][0]) == 2
    assert len(metrics["confusion_matrix"][1]) == 2
    assert metrics["roc_auc"] is None
    assert "f1_macro" in metrics
    assert "feasible_f1" in metrics
    assert "not_feasible_f1" in metrics
    assert "FEASIBLE" in metrics["per_class_report"]
    assert "NOT_FEASIBLE" in metrics["per_class_report"]


def test_predict_proba_single_class_estimator_and_select_best_model_prefers_macro_f1(tmp_path):
    """Predictor must resolve class index 1 via classes_ and select_best_model must favor macro F1 + accuracy tiebreak."""
    from sklearn.dummy import DummyClassifier

    # Dummy estimator trained only on class 0 (NOT_FEASIBLE): predict_proba has 1 column = [1.0]
    X_dummy = pd.DataFrame([[3.0, 4.0, 1, 2, 20.0, 3.0, 4, 3, 1.0, 120.0]], columns=[
        "student_skill_level", "skill_gap", "project_complexity_encoded", "team_size",
        "available_hours_per_week", "technology_familiarity", "number_of_requirements",
        "number_of_features", "previous_experience", "estimated_effort"
    ])
    dummy = DummyClassifier(strategy="most_frequent")
    dummy.fit(X_dummy, pd.Series([0]))

    reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    reg.save_model(dummy, {"algorithm": "Dummy"}, activate=True)
    pred = ModelPredictor(registry=reg)

    res = pred.predict({
        "student_skill_level": 3.0, "skill_gap": 4.0, "project_complexity": "MEDIUM",
        "team_size": 2, "available_hours_per_week": 20.0, "technology_familiarity": 3.0,
        "number_of_requirements": 4, "number_of_features": 3, "previous_experience": 1.0,
        "estimated_effort": 120.0
    })
    assert res["status"] == "SUCCESS"
    assert res["prediction"] == "NOT_FEASIBLE"
    assert res["probability"] == 0.0

    # select_best_model: majority collapse vs balanced model, plus accuracy tiebreak
    chosen = select_best_model({
        "CollapsedModel": {"f1_macro": 0.45, "f1_weighted": 0.78, "roc_auc": 0.60, "accuracy": 0.85},
        "BalancedModel": {"f1_macro": 0.76, "f1_weighted": 0.76, "roc_auc": 0.82, "accuracy": 0.78},
    })
    assert chosen == "BalancedModel"

    tied = select_best_model({
        "ModelA": {"f1_macro": 0.80, "f1_weighted": 0.80, "roc_auc": 0.85, "accuracy": 0.81},
        "ModelB": {"f1_macro": 0.80, "f1_weighted": 0.80, "roc_auc": 0.85, "accuracy": 0.84},
    })
    assert tied == "ModelB"


def test_dataset_fingerprint_is_deterministic_and_persisted_in_registry(sample_synthetic_60_df, tmp_path, monkeypatch):
    """Dataset fingerprint must be order-invariant, sensitive to label changes, and returned via /model/status."""
    from app.model_trainer import compute_dataset_fingerprint
    import app.main as main_mod

    fp1 = compute_dataset_fingerprint(sample_synthetic_60_df)
    shuffled = sample_synthetic_60_df.sample(frac=1.0, random_state=7).reset_index(drop=True)
    fp2 = compute_dataset_fingerprint(shuffled)
    assert len(fp1) == 64
    assert fp1 == fp2

    mutated = sample_synthetic_60_df.copy()
    mutated.loc[0, "actual_outcome"] = "NOT_FEASIBLE" if mutated.loc[0, "actual_outcome"] == "FEASIBLE" else "FEASIBLE"
    assert compute_dataset_fingerprint(mutated) != fp1

    test_reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    test_pred = ModelPredictor(registry=test_reg)
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", test_pred)

    client = TestClient(app)
    res = client.post("/model/train", json={"records": sample_synthetic_60_df.to_dict(orient="records")})
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "TRAINING_COMPLETE"
    assert body["dataset_fingerprint"] == fp1
    assert body["quality_gate_passed"] is True

    status_body = client.get("/model/status").json()
    assert status_body["dataset_fingerprint"] == fp1


def test_quality_gate_blocks_activation_of_uninformative_noise_model(tmp_path, monkeypatch):
    """If labels have no signal and candidate fails quality floor, /model/train must NOT activate any model."""
    import app.main as main_mod

    rng = np.random.RandomState(123)
    noise_records = []
    for i in range(60):
        # Identical/purely random features with flipped/unlearnable target pattern on constant cluster
        noise_records.append({
            "student_profile_id": (i % 10) + 1,
            "student_skill_level": 2.5,
            "skill_gap": 5.0,
            "project_complexity": "MEDIUM",
            "team_size": 2,
            "available_hours_per_week": 20.0,
            "technology_familiarity": 2.5,
            "number_of_requirements": 4,
            "number_of_features": 3,
            "previous_experience": 1.0,
            "estimated_effort": 150.0,
            "actual_outcome": "FEASIBLE" if rng.rand() > 0.3 else "NOT_FEASIBLE",
        })

    # Ensure both classes appear in multiple groups cleanly (force groups 1,2,3 mixed)
    for g_idx in range(10):
        noise_records[g_idx * 2]["actual_outcome"] = "FEASIBLE"
        noise_records[g_idx * 2 + 1]["actual_outcome"] = "NOT_FEASIBLE"

    test_reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    test_pred = ModelPredictor(registry=test_reg)
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", test_pred)

    client = TestClient(app)
    res = client.post("/model/train", json={"records": noise_records})
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "TRAINING_QUALITY_REJECTED"
    assert body["quality_gate_passed"] is False
    assert body["active_version"] is None
    assert test_reg.get_active_version() is None
    assert test_reg.list_versions() == []


def test_training_pipeline_refuses_missing_or_partial_student_profile_id(sample_synthetic_60_df):
    """5.3: Training must refuse missing/null student_profile_id instead of silently falling back to leaky row split."""
    no_group_df = sample_synthetic_60_df.drop(columns=["student_profile_id"], errors="ignore")
    blocked_missing = run_training_pipeline(no_group_df)
    assert blocked_missing["status"] == "TRAINING_BLOCKED"
    assert "student_profile_id" in blocked_missing["readiness"]["message"]

    partial_group_df = no_group_df.copy()
    partial_group_df["student_profile_id"] = [((i // 2) % 10) + 1 if i >= 4 else None for i in range(len(partial_group_df))]
    blocked_partial = run_training_pipeline(partial_group_df)
    assert blocked_partial["status"] == "TRAINING_BLOCKED"
    assert "student_profile_id" in blocked_partial["readiness"]["message"]


def test_grouped_cv_never_falls_back_to_ungrouped_stratified_kfold(sample_synthetic_60_df):
    """5.3: _compute_train_cv_summary must never fall back to ungrouped StratifiedKFold when grouped CV is infeasible."""
    from app.dataset_preprocessor import get_feature_matrix
    from app.model_trainer import _compute_train_cv_summary

    X, y = get_feature_matrix(sample_synthetic_60_df)
    # 2 pure groups only (all FEASIBLE in group A, all NOT_FEASIBLE in group B):
    # no group fold can put both classes in both train and val without leaking a student!
    pure_groups = pd.Series(["student_A" if int(v) == 1 else "student_B" for v in y])
    cv = _compute_train_cv_summary("RandomForest", X, y, groups_train=pure_groups)
    assert cv["cv_folds"] == 0
    assert cv["cv_f1_macro_mean"] is None
    assert cv["cv_strategy"] == "grouped_cv_unavailable"


def test_training_pipeline_reports_disjoint_student_groups_and_grouped_cv(sample_synthetic_60_df):
    """5.3: Grouped training splits must keep every student on one side and report StratifiedGroupKFold CV."""
    grouped_df = sample_synthetic_60_df.copy()
    grouped_df["student_profile_id"] = [((i // 3) % 12) + 1 for i in range(len(grouped_df))]
    res = run_training_pipeline(grouped_df)

    assert res["status"] == "TRAINING_COMPLETE"
    assert set(res["train_student_ids"]).isdisjoint(set(res["test_student_ids"]))
    assert res["comparison"]["RandomForest"]["cv_strategy"] == "StratifiedGroupKFold"
    assert res["comparison"]["RandomForest"]["cv_folds"] >= 2
    assert res["comparison"]["GradientBoosting"]["cv_strategy"] == "StratifiedGroupKFold"
    assert res["comparison"]["GradientBoosting"]["cv_folds"] >= 2


def test_confusion_matrix_shape_for_single_class_and_two_class_predictions(sample_synthetic_60_df):
    """5.6: Predictions collapsing to one class on a two-class test set must still yield a 2x2 matrix with explicit labels and zero_division=0."""
    from app.dataset_preprocessor import get_feature_matrix
    from app.model_trainer import compare_models

    class ConstantEstimator:
        def __init__(self, constant_label: int):
            self.constant_label = constant_label
            self.classes_ = np.array([0, 1])

        def predict(self, X_in):
            return np.full(len(X_in), self.constant_label)

        def predict_proba(self, X_in):
            proba = np.zeros((len(X_in), 2))
            proba[:, self.constant_label] = 1.0
            return proba

    X, y = get_feature_matrix(sample_synthetic_60_df)
    all_feasible_metrics = evaluate_model(ConstantEstimator(1), X, y, "ConstantFeasible", require_both_classes=True)
    assert np.array(all_feasible_metrics["confusion_matrix"]).shape == (2, 2)
    assert all_feasible_metrics["confusion_matrix"][0][0] == 0
    assert all_feasible_metrics["confusion_matrix"][1][0] == 0
    assert all_feasible_metrics["not_feasible_precision"] == 0.0
    assert all_feasible_metrics["not_feasible_recall"] == 0.0

    all_not_feasible_metrics = evaluate_model(ConstantEstimator(0), X, y, "ConstantNotFeasible", require_both_classes=True)
    assert np.array(all_not_feasible_metrics["confusion_matrix"]).shape == (2, 2)
    assert all_not_feasible_metrics["confusion_matrix"][0][1] == 0
    assert all_not_feasible_metrics["confusion_matrix"][1][1] == 0
    assert all_not_feasible_metrics["feasible_precision"] == 0.0
    assert all_not_feasible_metrics["feasible_recall"] == 0.0

    rf = train_random_forest(X, y)
    two_class_comp = compare_models({"RandomForest": rf}, X, y)
    cm = two_class_comp["RandomForest"]["confusion_matrix"]
    assert np.array(cm).shape == (2, 2)
    assert sum(sum(row) for row in cm) == len(y)


def test_refuses_to_train_or_evaluate_when_split_lacks_both_classes(sample_synthetic_60_df):
    """5.6: Trainers, compare_models, and require_both_classes evaluation must refuse single-class splits clearly."""
    from app.dataset_preprocessor import get_feature_matrix
    from app.model_trainer import compare_models, train_gradient_boosting

    X, y = get_feature_matrix(sample_synthetic_60_df)
    only_feasible_mask = y == 1
    X_single = X[only_feasible_mask]
    y_single = y[only_feasible_mask]

    with pytest.raises(ValueError, match="both"):
        train_random_forest(X_single, y_single)

    with pytest.raises(ValueError, match="both"):
        train_gradient_boosting(X_single, y_single)

    rf = train_random_forest(X, y)
    with pytest.raises(ValueError, match="both"):
        evaluate_model(rf, X_single, y_single, "RandomForest", require_both_classes=True)

    with pytest.raises(ValueError, match="both"):
        compare_models({"RandomForest": rf}, X_single, y_single)

    # Pipeline must block if all minority-class rows sit in 1 student group (no split can keep both classes in train & test)
    blocked_df = sample_synthetic_60_df.copy()
    blocked_df["student_profile_id"] = [
        1 if row == "NOT_FEASIBLE" else (idx % 10) + 2
        for idx, row in enumerate(blocked_df["actual_outcome"])
    ]
    blocked = run_training_pipeline(blocked_df)
    assert blocked["status"] == "TRAINING_BLOCKED"
    assert "both" in blocked["readiness"]["message"].lower()


def test_50_record_gate_blocks_unvalidated_incomplete_and_single_class_via_endpoint(tmp_path, monkeypatch, sample_synthetic_60_df):
    """5.8: Python readiness & /model/train block >=50 records when outcomes are PENDING_OUTCOME, incomplete, or single-class."""
    import app.main as main_mod
    from app.model_registry import ModelRegistry
    from app.model_predictor import ModelPredictor

    test_reg = ModelRegistry(models_dir=str(tmp_path / "models"))
    monkeypatch.setattr(main_mod, "registry", test_reg)
    monkeypatch.setattr(main_mod, "predictor", ModelPredictor(registry=test_reg))
    client = TestClient(app)

    # Case 1: 60 rows where all rows are FEASIBLE (single class) -> blocked
    single_class = sample_synthetic_60_df.copy()
    single_class["actual_outcome"] = "FEASIBLE"
    res_single = client.post("/model/train", json={"records": single_class.to_dict(orient="records")})
    assert res_single.status_code == 200
    assert res_single.json()["status"] == "TRAINING_BLOCKED"

    # Case 2: 35 FEASIBLE + 25 PENDING_OUTCOME -> blocked
    pending_rows = sample_synthetic_60_df.copy()
    pending_rows.loc[pending_rows["actual_outcome"] == "NOT_FEASIBLE", "actual_outcome"] = "PENDING_OUTCOME"
    res_pending = client.post("/model/train", json={"records": pending_rows.to_dict(orient="records")})
    assert res_pending.status_code == 200
    assert res_pending.json()["status"] == "TRAINING_BLOCKED"

    # Case 3: 30 valid FEASIBLE + 30 incomplete NOT_FEASIBLE (missing estimated_effort) -> blocked
    incomplete_rows = sample_synthetic_60_df.copy()
    incomplete_rows.loc[incomplete_rows["actual_outcome"] == "NOT_FEASIBLE", "estimated_effort"] = None
    incomplete_records = incomplete_rows.astype(object).where(incomplete_rows.notna(), None).to_dict(orient="records")
    res_incomplete = client.post("/model/train", json={"records": incomplete_records})
    assert res_incomplete.status_code == 200
    assert res_incomplete.json()["status"] == "TRAINING_BLOCKED"
    assert test_reg.get_active_version() is None
