"""
Reproducible training script for ProjectGuard's auxiliary Public-Data Risk Model.

Trains EXCLUSIVELY on authentic Mendeley IT Project Risk records using ONLY the
features that overlap with ProjectGuard without inventing values:
  - complexity (Project.complexityLevel)
  - project_type (Project.domain -> mapped keyword or 'other')
  - team_size (StudentProfile.teamSize)
  - team_avg_experience_years (StudentSkill / StudentProfile previousExperience, nullable)
  - planned_duration_months (Project.estimatedWeeks / 4.33)
  - planned_effort_hours (ProjectEffortEstimation.totalEstimatedHours)

Excludes all 6 outcome-time leakage columns:
  schedule_delay_days, actual_duration_days, budget_overrun_pct,
  actual_budget_uah, deliverable_completion_pct, quality_score_1_5

Outputs to ml-service/public_risk_models/ (completely isolated from production ml-service/models/).
"""

import argparse
import hashlib
import json
import os
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, Any, List

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.dummy import DummyClassifier
from sklearn.ensemble import RandomForestClassifier, GradientBoostingClassifier
from sklearn.impute import SimpleImputer
from sklearn.metrics import accuracy_score, confusion_matrix, f1_score, precision_score, recall_score
from sklearn.model_selection import StratifiedKFold, train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, OrdinalEncoder, StandardScaler
from sklearn.utils.class_weight import compute_sample_weight

RANDOM_STATE = 42
RISK_LABELS = ["low", "medium", "high"]
LEAKAGE_COLUMNS = [
    "schedule_delay_days",
    "actual_duration_days",
    "budget_overrun_pct",
    "actual_budget_uah",
    "deliverable_completion_pct",
    "quality_score_1_5",
]
OVERLAPPING_FEATURES = [
    "complexity",
    "project_type",
    "team_size",
    "team_avg_experience_years",
    "planned_duration_months",
    "planned_effort_hours",
]
NUMERIC_FEATURES = [
    "team_size",
    "team_avg_experience_years",
    "planned_duration_months",
    "planned_effort_hours",
]
TARGET_COLUMN = "target_project_risk_class"
REQUIRED_LABEL = "Estimated from public IT-project data. Not a ProjectGuard-verified model."


def default_dataset_path() -> Path:
    repo_root = Path(__file__).resolve().parents[2]
    return repo_root / "experiments" / "Risk of IT project failure" / "it_project_dataset_risk.csv"


def default_output_dir() -> Path:
    return Path(__file__).resolve().parents[1] / "public_risk_models"


def build_preprocessor() -> ColumnTransformer:
    return ColumnTransformer(
        transformers=[
            (
                "ord",
                Pipeline([
                    ("imputer", SimpleImputer(strategy="most_frequent")),
                    (
                        "encoder",
                        OrdinalEncoder(
                            categories=[["low", "medium", "high", "very_high"]],
                            handle_unknown="use_encoded_value",
                            unknown_value=-1,
                        ),
                    ),
                ]),
                ["complexity"],
            ),
            (
                "cat",
                Pipeline([
                    ("imputer", SimpleImputer(strategy="constant", fill_value="other")),
                    ("encoder", OneHotEncoder(handle_unknown="ignore")),
                ]),
                ["project_type"],
            ),
            (
                "num",
                Pipeline([
                    ("imputer", SimpleImputer(strategy="median")),
                    ("scaler", StandardScaler()),
                ]),
                NUMERIC_FEATURES,
            ),
        ]
    )


def evaluate_predictions(y_true: pd.Series, y_pred: np.ndarray) -> Dict[str, Any]:
    acc = float(accuracy_score(y_true, y_pred))
    macro_f1 = float(f1_score(y_true, y_pred, labels=RISK_LABELS, average="macro", zero_division=0))
    weighted_f1 = float(f1_score(y_true, y_pred, labels=RISK_LABELS, average="weighted", zero_division=0))
    per_rec = recall_score(y_true, y_pred, labels=RISK_LABELS, average=None, zero_division=0)
    per_prec = precision_score(y_true, y_pred, labels=RISK_LABELS, average=None, zero_division=0)
    per_f1 = f1_score(y_true, y_pred, labels=RISK_LABELS, average=None, zero_division=0)
    cm = confusion_matrix(y_true, y_pred, labels=RISK_LABELS)
    return {
        "accuracy": round(acc, 4),
        "macro_f1": round(macro_f1, 4),
        "weighted_f1": round(weighted_f1, 4),
        "per_class_recall": {lbl: round(float(val), 4) for lbl, val in zip(RISK_LABELS, per_rec)},
        "per_class_precision": {lbl: round(float(val), 4) for lbl, val in zip(RISK_LABELS, per_prec)},
        "per_class_f1": {lbl: round(float(val), 4) for lbl, val in zip(RISK_LABELS, per_f1)},
        "confusion_matrix_labels": RISK_LABELS,
        "confusion_matrix": cm.tolist(),
    }


def train_and_save(
    dataset_path: Path | None = None,
    output_dir: Path | None = None,
) -> Dict[str, Any]:
    csv_path = Path(dataset_path) if dataset_path else default_dataset_path()
    out_dir = Path(output_dir) if output_dir else default_output_dir()
    if not csv_path.exists():
        raise FileNotFoundError(f"Mendeley dataset CSV not found at {csv_path}")

    df = pd.read_csv(csv_path, sep=";", decimal=",", encoding="utf-8-sig")

    # Drop explicit outcome-time leakage columns upfront before any split/fit
    df = df.drop(columns=[c for c in LEAKAGE_COLUMNS if c in df.columns])

    missing_cols = [c for c in OVERLAPPING_FEATURES + [TARGET_COLUMN] if c not in df.columns]
    if missing_cols:
        raise ValueError(f"Missing expected columns in public dataset: {missing_cols}")

    X = df[OVERLAPPING_FEATURES].copy()
    y = df[TARGET_COLUMN].astype(str).str.strip().str.lower()

    full_dist = {lbl: int((y == lbl).sum()) for lbl in RISK_LABELS}
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.20, random_state=RANDOM_STATE, stratify=y
    )

    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=RANDOM_STATE)
    candidates = {
        "MajorityBaseline": {
            "factory": lambda: DummyClassifier(strategy="most_frequent"),
            "use_sample_weight": False,
            "is_baseline": True,
        },
        "RandomForestBalanced": {
            "factory": lambda: RandomForestClassifier(
                n_estimators=200,
                max_depth=10,
                min_samples_leaf=5,
                class_weight="balanced",
                random_state=RANDOM_STATE,
            ),
            "use_sample_weight": False,
            "is_baseline": False,
        },
        "GradientBoostingBalanced": {
            "factory": lambda: GradientBoostingClassifier(
                n_estimators=120,
                learning_rate=0.05,
                max_depth=3,
                min_samples_leaf=5,
                subsample=0.8,
                random_state=RANDOM_STATE,
            ),
            "use_sample_weight": True,
            "is_baseline": False,
        },
    }

    cv_summary: Dict[str, Any] = {}
    for name, spec in candidates.items():
        fold_accs: List[float] = []
        fold_f1s: List[float] = []
        for tr_idx, va_idx in cv.split(X_train, y_train):
            X_f_tr, y_f_tr = X_train.iloc[tr_idx], y_train.iloc[tr_idx]
            X_f_va, y_f_va = X_train.iloc[va_idx], y_train.iloc[va_idx]
            pipe = Pipeline([("preprocessor", build_preprocessor()), ("classifier", spec["factory"]())])
            if spec["use_sample_weight"]:
                sw = compute_sample_weight("balanced", y_f_tr)
                pipe.fit(X_f_tr, y_f_tr, classifier__sample_weight=sw)
            else:
                pipe.fit(X_f_tr, y_f_tr)
            y_f_pred = pipe.predict(X_f_va)
            fold_accs.append(float(accuracy_score(y_f_va, y_f_pred)))
            fold_f1s.append(float(f1_score(y_f_va, y_f_pred, labels=RISK_LABELS, average="macro", zero_division=0)))
        cv_summary[name] = {
            "cv_accuracy_mean": round(float(np.mean(fold_accs)), 4),
            "cv_accuracy_std": round(float(np.std(fold_accs)), 4),
            "cv_macro_f1_mean": round(float(np.mean(fold_f1s)), 4),
            "cv_macro_f1_std": round(float(np.std(fold_f1s)), 4),
        }

    # Select best non-baseline model by train CV Macro F1
    non_baseline = [k for k, v in candidates.items() if not v["is_baseline"]]
    selected_name = max(non_baseline, key=lambda k: cv_summary[k]["cv_macro_f1_mean"])

    # Fit baseline and selected model on full training split, evaluate ONCE on untouched test split
    test_evaluations: Dict[str, Any] = {}
    trained_pipelines: Dict[str, Pipeline] = {}
    for name in ["MajorityBaseline", "RandomForestBalanced", "GradientBoostingBalanced"]:
        spec = candidates[name]
        pipe = Pipeline([("preprocessor", build_preprocessor()), ("classifier", spec["factory"]())])
        if spec["use_sample_weight"]:
            sw = compute_sample_weight("balanced", y_train)
            pipe.fit(X_train, y_train, classifier__sample_weight=sw)
        else:
            pipe.fit(X_train, y_train)
        trained_pipelines[name] = pipe
        y_test_pred = pipe.predict(X_test)
        test_evaluations[name] = evaluate_predictions(y_test, y_test_pred)

    selected_pipeline = trained_pipelines[selected_name]
    selected_eval = test_evaluations[selected_name]
    majority_eval = test_evaluations["MajorityBaseline"]
    beats_majority_acc = bool(selected_eval["accuracy"] > majority_eval["accuracy"])

    # Compute honest enterprise training bounds from X_train only (for OOD warning disclosure)
    feature_ranges: Dict[str, Dict[str, float]] = {}
    for col in NUMERIC_FEATURES:
        feature_ranges[col] = {
            "train_min": round(float(X_train[col].min()), 2),
            "train_max": round(float(X_train[col].max()), 2),
            "train_median": round(float(X_train[col].median()), 2),
        }

    dataset_bytes = csv_path.read_bytes()
    dataset_sha256 = hashlib.sha256(dataset_bytes).hexdigest()[:16]

    metrics_payload: Dict[str, Any] = {
        "model_name": "PublicDataEnterpriseITRiskModel",
        "selected_algorithm": selected_name,
        "random_state": RANDOM_STATE,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "label": REQUIRED_LABEL,
        "dataset_source": "Mendeley IT Project Risk Dataset (experiments/Risk of IT project failure/it_project_dataset_risk.csv)",
        "dataset_sha256_prefix": dataset_sha256,
        "dataset_rows_total": int(len(df)),
        "train_rows": int(len(X_train)),
        "test_rows": int(len(X_test)),
        "grouping_note": "Mendeley CSV contains no group/student/organization identifier; split with reproducible 80/20 StratifiedKFold/train_test_split (random_state=42). UCI SETAP T1-T11 CSVs also omit teamNumber/semesterId and lack pre-start skill/scope inputs so SETAP is not mixed.",
        "class_distribution": full_dist,
        "features_used": OVERLAPPING_FEATURES,
        "excluded_leakage_columns": LEAKAGE_COLUMNS,
        "feature_ranges": feature_ranges,
        "test_accuracy": selected_eval["accuracy"],
        "majority_baseline_accuracy": majority_eval["accuracy"],
        "beats_majority_baseline_accuracy": beats_majority_acc,
        "macro_f1": selected_eval["macro_f1"],
        "weighted_f1": selected_eval["weighted_f1"],
        "per_class_recall": selected_eval["per_class_recall"],
        "per_class_precision": selected_eval["per_class_precision"],
        "per_class_f1": selected_eval["per_class_f1"],
        "confusion_matrix_labels": RISK_LABELS,
        "confusion_matrix": selected_eval["confusion_matrix"],
        "cv_comparison": cv_summary,
        "test_comparison": test_evaluations,
        "limitations": [
            f"Test accuracy ({selected_eval['accuracy']:.1%}) does {'not ' if not beats_majority_acc else ''}exceed the majority-class baseline ({majority_eval['accuracy']:.1%}) because enterprise risk metadata is heavily imbalanced (69.2% low, 27.7% medium, 3.0% high) once post-outcome leakage columns are removed.",
            f"Minority 'high' risk recall is limited ({selected_eval['per_class_recall']['high']:.1%}); severe risk may be under-detected or cause false alarms.",
            "Distribution mismatch: Mendeley captures large enterprise IT budgets/durations (planned_effort_hours 1,230-100,000 hrs), whereas ProjectGuard student projects are much smaller.",
            "17 enterprise Mendeley columns (budgets in UAH, vendor count, governance maturity) and UCI SETAP's 81 in-semester log columns do not exist pre-start in ProjectGuard and were excluded rather than invented.",
        ],
        "license_notes": {
            "mendeley": "Unverified local dataset license (no bundled LICENSE/README in download directory). Kept strictly local and non-redistributed for exploratory benchmarking only.",
            "uci_setap": "UCI SETAP archive carries CC BY-NC 4.0 (non-commercial research with attribution; team IDs absent; excluded from pre-start risk predictor).",
        },
        "production_gate_isolated": True,
    }

    out_dir.mkdir(parents=True, exist_ok=True)
    model_path = out_dir / "public_risk_model.joblib"
    metrics_path = out_dir / "public_risk_metrics.json"

    joblib.dump(selected_pipeline, model_path)
    metrics_path.write_text(json.dumps(metrics_payload, indent=2), encoding="utf-8")

    return {
        "model_path": str(model_path),
        "metrics_path": str(metrics_path),
        "metrics": metrics_payload,
    }


def main():
    parser = argparse.ArgumentParser(description="Train ProjectGuard isolated Public-Data IT Risk benchmark model.")
    parser.add_argument("--dataset", type=str, default=None, help="Path to Mendeley IT project risk CSV.")
    parser.add_argument("--output-dir", type=str, default=None, help="Output directory for model and metrics JSON.")
    args = parser.parse_args()
    res = train_and_save(dataset_path=args.dataset, output_dir=args.output_dir)
    m = res["metrics"]
    print(f"Saved model: {res['model_path']}")
    print(f"Saved metrics: {res['metrics_path']}")
    print(
        f"Selected={m['selected_algorithm']} | test_accuracy={m['test_accuracy']} "
        f"| majority_baseline={m['majority_baseline_accuracy']} "
        f"| beats_majority={m['beats_majority_baseline_accuracy']} "
        f"| macro_f1={m['macro_f1']} | per_class_recall={m['per_class_recall']}"
    )


if __name__ == "__main__":
    main()

