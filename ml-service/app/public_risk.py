"""
Isolated Public-Data Risk Benchmark Predictor (Phase 2).

Completely separate from ProjectGuard's production ModelRegistry (`ml-service/models/`),
verified-outcome gate (>= 50 records), and feasibility classifier.
"""

import json
import os
from pathlib import Path
from typing import Any, Dict, List, Optional

import joblib
import pandas as pd

REQUIRED_LABEL = "Estimated from public IT-project data. Not a ProjectGuard-verified model."
COMPLEXITY_MAP = {
    "BEGINNER": "low",
    "EASY": "low",
    "LOW": "low",
    "INTERMEDIATE": "medium",
    "MEDIUM": "medium",
    "ADVANCED": "high",
    "HARD": "high",
    "HIGH": "high",
    "VERY_HIGH": "very_high",
}
MENDELEY_PROJECT_TYPES = ("software", "cybersecurity", "data", "ERP", "cloud", "mobile", "infrastructure")
MODEL_FILENAME = "public_risk_model.joblib"
METRICS_FILENAME = "public_risk_metrics.json"


def map_domain_to_project_type(raw_domain: Optional[str]) -> str:
    if not raw_domain or not str(raw_domain).strip():
        return "other"
    lower = str(raw_domain).strip().lower()
    if lower in {t.lower() for t in MENDELEY_PROJECT_TYPES}:
        for t in MENDELEY_PROJECT_TYPES:
            if t.lower() == lower:
                return t
    if "cyber" in lower or "security" in lower:
        return "cybersecurity"
    if "mobile" in lower or "android" in lower or "ios" in lower:
        return "mobile"
    if "cloud" in lower or "devops" in lower:
        return "cloud"
    if "data" in lower or "machine learning" in lower or "ai" in lower or "analytics" in lower:
        return "data"
    if "erp" in lower or "enterprise" in lower:
        return "ERP"
    if "iot" in lower or "embedded" in lower or "network" in lower or "hardware" in lower:
        return "infrastructure"
    if "web" in lower or "software" in lower or "app" in lower or "system" in lower:
        return "software"
    return "other"


class PublicRiskService:
    """Serves auxiliary public-data IT risk estimates without touching production ML state."""

    def __init__(self, models_dir: Optional[str] = None):
        default_dir = Path(__file__).resolve().parents[1] / "public_risk_models"
        resolved = models_dir or os.environ.get("PROJECTGUARD_PUBLIC_RISK_DIR") or str(default_dir)
        self.models_dir = Path(resolved)

    def _model_path(self) -> Path:
        return self.models_dir / MODEL_FILENAME

    def _metrics_path(self) -> Path:
        return self.models_dir / METRICS_FILENAME

    def _load_metrics(self) -> Optional[Dict[str, Any]]:
        path = self._metrics_path()
        if not path.exists():
            return None
        try:
            return json.loads(path.read_text(encoding="utf-8"))
        except Exception:
            return None

    def get_status(self) -> Dict[str, Any]:
        model_path = self._model_path()
        metrics = self._load_metrics()
        if not model_path.exists() or metrics is None:
            return {
                "model_available": False,
                "status": "MODEL_UNAVAILABLE",
                "label": REQUIRED_LABEL,
                "message": "Public-data risk model is unavailable (trained artifact not found).",
                "production_gate_isolated": True,
            }

        return {
            "model_available": True,
            "status": "AVAILABLE",
            "label": REQUIRED_LABEL,
            "algorithm": metrics.get("selected_algorithm"),
            "trained_at": metrics.get("trained_at"),
            "dataset_source": metrics.get("dataset_source"),
            "dataset_rows_total": metrics.get("dataset_rows_total"),
            "features_used": metrics.get("features_used", []),
            "excluded_leakage_columns": metrics.get("excluded_leakage_columns", []),
            "test_accuracy": metrics.get("test_accuracy"),
            "majority_baseline_accuracy": metrics.get("majority_baseline_accuracy"),
            "beats_majority_baseline_accuracy": metrics.get("beats_majority_baseline_accuracy"),
            "macro_f1": metrics.get("macro_f1"),
            "per_class_recall": metrics.get("per_class_recall", {}),
            "confusion_matrix_labels": metrics.get("confusion_matrix_labels", []),
            "confusion_matrix": metrics.get("confusion_matrix", []),
            "class_distribution": metrics.get("class_distribution", {}),
            "feature_ranges": metrics.get("feature_ranges", {}),
            "limitations": metrics.get("limitations", []),
            "license_notes": metrics.get("license_notes", {}),
            "production_gate_isolated": True,
        }

    def predict(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        model_path = self._model_path()
        metrics = self._load_metrics()
        if not model_path.exists() or metrics is None:
            return {
                "status": "MODEL_UNAVAILABLE",
                "model_available": False,
                "label": REQUIRED_LABEL,
                "message": "Public-data risk model is unavailable (trained artifact not found).",
                "production_gate_isolated": True,
            }

        missing: List[str] = []
        raw_comp = payload.get("complexity")
        mapped_comp = COMPLEXITY_MAP.get(str(raw_comp).strip().upper()) if raw_comp is not None else None
        if mapped_comp is None:
            missing.append("complexity")

        team_size = payload.get("team_size")
        if team_size is None or float(team_size) < 1:
            missing.append("team_size")

        duration_months = payload.get("planned_duration_months")
        if duration_months is None or float(duration_months) <= 0:
            missing.append("planned_duration_months")

        effort_hours = payload.get("planned_effort_hours")
        if effort_hours is None or float(effort_hours) <= 0:
            missing.append("planned_effort_hours")

        if missing:
            return {
                "status": "INSUFFICIENT_INPUT",
                "model_available": True,
                "label": REQUIRED_LABEL,
                "missing_features": missing,
                "message": "Cannot estimate public-data risk without required overlapping fields: " + ", ".join(missing),
                "production_gate_isolated": True,
            }

        exp_years = payload.get("team_avg_experience_years")
        mapped_project_type = map_domain_to_project_type(payload.get("project_type"))

        row = {
            "complexity": mapped_comp,
            "project_type": mapped_project_type,
            "team_size": int(team_size),
            "team_avg_experience_years": float(exp_years) if exp_years is not None else None,
            "planned_duration_months": round(float(duration_months), 2),
            "planned_effort_hours": round(float(effort_hours), 2),
        }

        ood_warnings: List[str] = []
        ranges = metrics.get("feature_ranges", {})
        for col in ("team_size", "team_avg_experience_years", "planned_duration_months", "planned_effort_hours"):
            val = row.get(col)
            if val is None or col not in ranges:
                continue
            r = ranges[col]
            if val < r["train_min"] or val > r["train_max"]:
                ood_warnings.append(
                    f"{col}={val} lies outside Mendeley enterprise training range [{r['train_min']}, {r['train_max']}]"
                )
        if exp_years is None:
            ood_warnings.append("team_avg_experience_years was not provided and was handled via training median imputation.")

        pipeline = joblib.load(model_path)
        X_in = pd.DataFrame([row])
        pred_label = str(pipeline.predict(X_in)[0])
        proba_arr = pipeline.predict_proba(X_in)[0]
        classes = [str(c) for c in pipeline.classes_]
        probabilities = {cls: round(float(p), 4) for cls, p in zip(classes, proba_arr)}

        return {
            "status": "SUCCESS",
            "model_available": True,
            "risk_level": pred_label,
            "probability": probabilities.get(pred_label, round(float(max(proba_arr)), 4)),
            "probabilities": probabilities,
            "label": REQUIRED_LABEL,
            "features_used": row,
            "out_of_distribution_warnings": ood_warnings,
            "model_metrics": {
                "algorithm": metrics.get("selected_algorithm"),
                "test_accuracy": metrics.get("test_accuracy"),
                "majority_baseline_accuracy": metrics.get("majority_baseline_accuracy"),
                "beats_majority_baseline_accuracy": metrics.get("beats_majority_baseline_accuracy"),
                "macro_f1": metrics.get("macro_f1"),
                "per_class_recall": metrics.get("per_class_recall", {}),
                "confusion_matrix_labels": metrics.get("confusion_matrix_labels", []),
                "confusion_matrix": metrics.get("confusion_matrix", []),
                "class_distribution": metrics.get("class_distribution", {}),
            },
            "limitations": metrics.get("limitations", []),
            "license_notes": metrics.get("license_notes", {}),
            "production_gate_isolated": True,
        }

