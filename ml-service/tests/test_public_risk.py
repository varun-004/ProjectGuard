from pathlib import Path
from fastapi.testclient import TestClient

from app.main import app, registry, public_risk_service
from app.public_risk import PublicRiskService, REQUIRED_LABEL
from app.model_trainer import check_dataset_readiness
import pandas as pd


def test_public_risk_returns_honest_unavailable_when_artifact_missing(tmp_path, monkeypatch):
    missing_service = PublicRiskService(models_dir=str(tmp_path))
    monkeypatch.setattr("app.main.public_risk_service", missing_service)

    client = TestClient(app)
    status_res = client.get("/public-risk/status")
    assert status_res.status_code == 200
    status_body = status_res.json()
    assert status_body["model_available"] is False
    assert status_body["status"] == "MODEL_UNAVAILABLE"
    assert status_body["label"] == REQUIRED_LABEL

    pred_res = client.post(
        "/public-risk/predict",
        json={
            "complexity": "MEDIUM",
            "team_size": 3,
            "planned_duration_months": 3.0,
            "planned_effort_hours": 180.0,
        },
    )
    assert pred_res.status_code == 404
    pred_detail = pred_res.json()["detail"]
    assert pred_detail["status"] == "MODEL_UNAVAILABLE"
    assert pred_detail["label"] == REQUIRED_LABEL


def test_public_risk_trained_artifact_prediction_and_isolation():
    status = public_risk_service.get_status()
    assert status["model_available"] is True
    assert status["status"] == "AVAILABLE"
    assert status["label"] == REQUIRED_LABEL
    assert status["production_gate_isolated"] is True
    assert "test_accuracy" in status
    assert "majority_baseline_accuracy" in status
    assert "confusion_matrix" in status
    assert "per_class_recall" in status
    assert set(status["features_used"]) == {
        "complexity",
        "project_type",
        "team_size",
        "team_avg_experience_years",
        "planned_duration_months",
        "planned_effort_hours",
    }

    client = TestClient(app)
    res = client.post(
        "/public-risk/predict",
        json={
            "complexity": "MEDIUM",
            "project_type": "Industrial IoT",
            "team_size": 3,
            "planned_duration_months": 3.0,
            "planned_effort_hours": 180.0,
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "SUCCESS"
    assert body["label"] == REQUIRED_LABEL
    assert body["risk_level"] in {"low", "medium", "high"}
    assert set(body["probabilities"].keys()) == {"low", "medium", "high"}
    assert abs(sum(body["probabilities"].values()) - 1.0) < 0.02
    assert any("outside Mendeley enterprise training range" in w for w in body["out_of_distribution_warnings"])
    assert body["production_gate_isolated"] is True

    # Missing required inputs must return 422 INSUFFICIENT_INPUT cleanly (never invented defaults)
    bad_res = client.post(
        "/public-risk/predict",
        json={"complexity": "MEDIUM", "team_size": 3},
    )
    assert bad_res.status_code == 422
    assert bad_res.json()["detail"]["status"] == "INSUFFICIENT_INPUT"

    # Production gate & production ModelRegistry must remain completely untouched
    models_dir = Path(registry.models_dir)
    if models_dir.exists():
        assert len(list(models_dir.glob("v_*"))) == 0
    readiness = check_dataset_readiness(pd.DataFrame())
    assert readiness["required_records"] == 50
    assert readiness["is_ready"] is False
