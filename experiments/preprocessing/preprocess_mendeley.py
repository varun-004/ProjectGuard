"""Preprocess Mendeley IT Project Risk dataset without outcome-time leakage."""
from __future__ import annotations

import hashlib
import json
from pathlib import Path
from typing import Any, Dict, List

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.impute import SimpleImputer
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, OrdinalEncoder, StandardScaler
from sklearn.utils.class_weight import compute_class_weight, compute_sample_weight

TARGET_COLUMN = "target_project_risk_class"
TARGET_MAPPING = {"low": 0, "medium": 1, "high": 2}

# Explicitly marked "Result; do not include at the beginning" in Data_Dictionary.
LEAKAGE_OUTCOME_COLUMNS: List[str] = [
    "schedule_delay_days",
    "actual_duration_days",
    "budget_overrun_pct",
    "actual_budget_uah",
    "deliverable_completion_pct",
    "quality_score_1_5",
]

NOMINAL_FEATURES: List[str] = ["project_type", "industry", "methodology"]
ORDINAL_FEATURES: List[str] = ["complexity", "priority"]
ORDINAL_CATEGORIES: List[List[str]] = [
    ["low", "medium", "high", "very_high"],
    ["low", "medium", "high", "critical"],
]
BINARY_FEATURES: List[str] = ["legacy_integration_required"]
NUMERIC_FEATURES: List[str] = [
    "team_size",
    "team_avg_experience_years",
    "planned_budget_uah",
    "planned_duration_months",
    "planned_effort_hours",
    "resource_utilization_pct",
    "requirements_volatility_pct",
    "dependency_count",
    "vendor_count",
    "risk_register_count",
    "risk_mitigation_maturity_1_5",
    "stakeholder_engagement_1_5",
    "expected_change_requests",
    "expected_team_turnover_pct",
    "data_quality_maturity_1_5",
    "security_requirements_level_1_5",
    "governance_maturity_1_5",
]

EXPECTED_COLUMNS: List[str] = (
    NOMINAL_FEATURES
    + ORDINAL_FEATURES
    + ["team_size", "team_avg_experience_years", "planned_budget_uah", "planned_duration_months", "planned_effort_hours"]
    + ["resource_utilization_pct", "requirements_volatility_pct", "dependency_count", "vendor_count", "risk_register_count"]
    + ["risk_mitigation_maturity_1_5", "stakeholder_engagement_1_5", "expected_change_requests", "expected_team_turnover_pct"]
    + BINARY_FEATURES
    + ["data_quality_maturity_1_5", "security_requirements_level_1_5", "governance_maturity_1_5"]
    + LEAKAGE_OUTCOME_COLUMNS
    + [TARGET_COLUMN]
)


def _sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def run_mendeley_preprocessing(
    experiments_dir: Path,
    test_size: float = 0.20,
    random_state: int = 42,
) -> Dict[str, Any]:
    """Load, validate, remove outcome leakage, split, and prepare Mendeley features."""
    src_csv = experiments_dir / "Risk of IT project failure" / "it_project_dataset_risk.csv"
    if not src_csv.exists():
        raise FileNotFoundError(f"Mendeley CSV not found: {src_csv}")

    out_dir = experiments_dir / "preprocessing" / "artifacts" / "mendeley"
    out_dir.mkdir(parents=True, exist_ok=True)

    df = pd.read_csv(src_csv, sep=";", decimal=",", encoding="utf-8-sig")

    if set(df.columns) != set(EXPECTED_COLUMNS) or len(df.columns) != len(EXPECTED_COLUMNS):
        raise ValueError(f"Unexpected Mendeley columns. Expected {EXPECTED_COLUMNS}, got {list(df.columns)}")

    selected_features = NOMINAL_FEATURES + ORDINAL_FEATURES + BINARY_FEATURES + NUMERIC_FEATURES
    missing_summary = {col: int(cnt) for col, cnt in df.isna().sum().items() if cnt > 0}
    total_missing = int(df.isna().sum().sum())
    exact_dups = int(df.duplicated().sum())
    feature_dups = int(df[selected_features].duplicated().sum())

    # Strip outcome-time leakage columns BEFORE any feature statistics or splitting.
    X = df[selected_features].copy()
    y_raw = df[TARGET_COLUMN].astype(str).str.strip().str.lower()
    unknown_targets = sorted(set(y_raw.unique()) - set(TARGET_MAPPING.keys()))
    if unknown_targets:
        raise ValueError(f"Unexpected target labels: {unknown_targets}")
    y = y_raw.map(TARGET_MAPPING).astype(int)

    indices = np.arange(len(df))
    X_train, X_test, y_train, y_test, idx_train, idx_test = train_test_split(
        X,
        y,
        indices,
        test_size=test_size,
        stratify=y,
        random_state=random_state,
    )

    nominal_pipe = Pipeline([
        ("imputer", SimpleImputer(strategy="most_frequent")),
        ("onehot", OneHotEncoder(handle_unknown="ignore", sparse_output=False)),
    ])
    ordinal_pipe = Pipeline([
        ("imputer", SimpleImputer(strategy="most_frequent")),
        ("ordinal", OrdinalEncoder(categories=ORDINAL_CATEGORIES, handle_unknown="use_encoded_value", unknown_value=-1)),
    ])
    binary_pipe = Pipeline([
        ("imputer", SimpleImputer(strategy="most_frequent")),
    ])
    numeric_pipe = Pipeline([
        ("imputer", SimpleImputer(strategy="median")),
        ("scaler", StandardScaler()),
    ])

    preprocessor = ColumnTransformer(
        transformers=[
            ("nominal", nominal_pipe, NOMINAL_FEATURES),
            ("ordinal", ordinal_pipe, ORDINAL_FEATURES),
            ("binary", binary_pipe, BINARY_FEATURES),
            ("numeric", numeric_pipe, NUMERIC_FEATURES),
        ],
        remainder="drop",
        verbose_feature_names_out=True,
    )

    # Fit strictly on X_train only to prevent test-distribution leakage.
    X_train_t = preprocessor.fit_transform(X_train)
    X_test_t = preprocessor.transform(X_test)
    feature_names_out = list(preprocessor.get_feature_names_out())

    # Imbalance handling without record creation: balanced class/sample weights on y_train ONLY.
    class_ids = np.array([0, 1, 2])
    balanced_weights = compute_class_weight(class_weight="balanced", classes=class_ids, y=y_train.to_numpy())
    inv_map = {v: k for k, v in TARGET_MAPPING.items()}
    class_weight_dict = {inv_map[int(cid)]: round(float(w), 6) for cid, w in zip(class_ids, balanced_weights)}
    sample_weights_train = compute_sample_weight(class_weight="balanced", y=y_train.to_numpy())

    joblib.dump(preprocessor, out_dir / "preprocessor.joblib")
    np.savez_compressed(
        out_dir / "mendeley_train_test_transformed.npz",
        X_train=X_train_t,
        X_test=X_test_t,
        y_train=y_train.to_numpy(),
        y_test=y_test.to_numpy(),
        sample_weights_train=sample_weights_train,
        feature_names=np.array(feature_names_out, dtype=object),
    )

    split_info = {
        "source_file": str(src_csv),
        "source_sha256": _sha256_file(src_csv),
        "total_rows": int(len(df)),
        "train_rows": int(len(idx_train)),
        "test_rows": int(len(idx_test)),
        "test_size": test_size,
        "random_state": random_state,
        "stratified": True,
        "train_indices": idx_train.tolist(),
        "test_indices": idx_test.tolist(),
    }
    (out_dir / "split_indices.json").write_text(json.dumps(split_info, indent=2), encoding="utf-8")

    feature_spec = {
        "target_column": TARGET_COLUMN,
        "target_mapping": TARGET_MAPPING,
        "selected_raw_features": selected_features,
        "nominal_features": NOMINAL_FEATURES,
        "ordinal_features": ORDINAL_FEATURES,
        "ordinal_categories": dict(zip(ORDINAL_FEATURES, ORDINAL_CATEGORIES)),
        "binary_features": BINARY_FEATURES,
        "numeric_features": NUMERIC_FEATURES,
        "excluded_leakage_columns": LEAKAGE_OUTCOME_COLUMNS,
        "transformed_feature_count": len(feature_names_out),
        "transformed_feature_names": feature_names_out,
    }
    (out_dir / "feature_spec.json").write_text(json.dumps(feature_spec, indent=2), encoding="utf-8")

    def _dist(series: pd.Series) -> Dict[str, Any]:
        counts = series.value_counts().to_dict()
        total = len(series)
        return {
            inv_map[int(k)]: {"count": int(v), "pct": round(float(v) / total * 100.0, 2)}
            for k, v in sorted(counts.items())
        }

    config_summary = {
        "dataset": "Mendeley IT Project Risk Dataset",
        "license_notice": (
            "Local licensing unverified in repository (no LICENSE/README in download). "
            "Artifacts stored for local non-redistributed experiments only; original CSV untouched."
        ),
        "original_shape": [int(df.shape[0]), int(df.shape[1])],
        "selected_raw_feature_count": len(selected_features),
        "excluded_leakage_count": len(LEAKAGE_OUTCOME_COLUMNS),
        "transformed_feature_count": len(feature_names_out),
        "missing_values_total": total_missing,
        "missing_values_by_column": missing_summary,
        "exact_duplicate_rows": exact_dups,
        "feature_duplicate_rows": feature_dups,
        "dtypes_raw": {col: str(df[col].dtype) for col in df.columns},
        "target_distribution_full": _dist(y),
        "target_distribution_train": _dist(y_train),
        "target_distribution_test": _dist(y_test),
        "imbalance_strategy": "No synthetic oversampling/fabrication; computed balanced class/sample weights on y_train only.",
        "train_class_weights_balanced": class_weight_dict,
        "cv_strategy_for_training": "StratifiedKFold(n_splits=5, shuffle=True, random_state=42) on train only",
        "leakage_prevention": [
            "Excluded 6 post-outcome columns flagged 'Result; do not include at the beginning' in Data_Dictionary.",
            "Fitted SimpleImputer, OneHotEncoder, OrdinalEncoder, and StandardScaler strictly on X_train.",
            "Computed balanced class/sample weights strictly on y_train.",
        ],
    }
    (out_dir / "preprocessing_config.json").write_text(json.dumps(config_summary, indent=2), encoding="utf-8")
    return config_summary

