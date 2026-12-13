"""Preprocess UCI SETAP Process early-stage interval datasets (T1 primary; T2 and T6 separate)."""
from __future__ import annotations

import hashlib
import json
from pathlib import Path
from typing import Any, Dict, List

import joblib
import numpy as np
import pandas as pd
from sklearn.feature_selection import VarianceThreshold
from sklearn.impute import SimpleImputer
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.utils.class_weight import compute_class_weight, compute_sample_weight

ATTRIBUTION_TEXT = (
    "San Francisco State University SETAP Project (v0.7) by Dragutin Petkovic and "
    "Marc Sosnick-Perez et al. (NSF grant NSF-TUES1140172, FIE 2016), "
    "licensed under Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0). "
    "Prepared strictly for non-commercial academic research with attribution; team gender features removed."
)

# Protected/demographic attributes excluded before preprocessing.
EXCLUDED_GENDER_COLUMNS: List[str] = [
    "femaleTeamMembersPercent",
    "teamLeadGender",
]

TARGET_MAPPING = {"F": 0, "A": 1}

EARLY_STAGE_INTERVALS: Dict[str, str] = {
    "T1": "Primary early-stage baseline (Milestone 1: high-level requirements & specs, prior to coding peak).",
    "T2": "Separate early-stage experiment (Milestone 2: detailed requirements & specs, pre-prototype).",
    "T6": "Separate cumulative early-stage experiment (Milestones M1-M2 inclusive combined design phase).",
}


def _sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _audit_all_intervals(setap_dir: Path) -> List[Dict[str, Any]]:
    """Inspect all T1..T11 CSV files read-only using README rules (skiprows=1) without concatenating them."""
    inventory: List[Dict[str, Any]] = []
    for idx in range(1, 12):
        fn = f"setapProcessT{idx}.csv"
        csv_path = setap_dir / fn
        if not csv_path.exists():
            raise FileNotFoundError(f"Expected SETAP file missing: {csv_path}")
        df = pd.read_csv(csv_path, skiprows=1, na_values=["NULL", "null", "?", ""])
        raw_target_col = df.columns[-1]
        tgt = df[raw_target_col].astype(str).str.strip().str.upper()
        vc = tgt.value_counts().to_dict()
        inventory.append({
            "interval": f"T{idx}",
            "file": fn,
            "rows": int(len(df)),
            "columns": int(len(df.columns)),
            "raw_target_header": repr(raw_target_col),
            "missing_cells": int(df.isna().sum().sum()),
            "within_file_exact_duplicates": int(df.duplicated().sum()),
            "within_file_feature_duplicates": int(df.drop(columns=[raw_target_col]).duplicated().sum()),
            "class_counts": {"A": int(vc.get("A", 0)), "F": int(vc.get("F", 0))},
        })
    return inventory


def run_setap_preprocessing(
    experiments_dir: Path,
    test_size: float = 0.20,
    random_state: int = 42,
) -> Dict[str, Any]:
    """Run independent preprocessing experiments for T1 (primary), T2, and T6 (never concatenated)."""
    setap_dir = experiments_dir / "SETAP PROCESS DATA CORRECT AS FIE2016"
    readme_path = setap_dir / "README.txt"
    if not readme_path.exists():
        raise FileNotFoundError(f"SETAP README.txt not found: {readme_path}")

    readme_text = readme_path.read_text(encoding="utf-8", errors="replace")
    interval_audit = _audit_all_intervals(setap_dir)

    base_out = experiments_dir / "preprocessing" / "artifacts" / "setap"
    base_out.mkdir(parents=True, exist_ok=True)
    (base_out / "ATTRIBUTION_CC_BY_NC_4.0.txt").write_text(ATTRIBUTION_TEXT + "\n", encoding="utf-8")

    interval_results: Dict[str, Any] = {}

    for interval, justification in EARLY_STAGE_INTERVALS.items():
        src_csv = setap_dir / f"setapProcess{interval}.csv"
        df = pd.read_csv(src_csv, skiprows=1, na_values=["NULL", "null", "?", ""])
        raw_target_col = df.columns[-1]

        missing_gender = [c for c in EXCLUDED_GENDER_COLUMNS if c not in df.columns]
        if missing_gender:
            raise ValueError(f"{interval}: missing expected gender columns {missing_gender}")

        candidate_features = [c for c in df.columns[:-1] if c not in EXCLUDED_GENDER_COLUMNS]
        non_numeric = [c for c in candidate_features if not pd.api.types.is_numeric_dtype(df[c])]
        if non_numeric:
            raise ValueError(f"{interval}: unexpected non-numeric predictor columns: {non_numeric}")

        y_raw = df[raw_target_col].astype(str).str.strip().str.upper()
        unknown_labels = sorted(set(y_raw.unique()) - set(TARGET_MAPPING.keys()))
        if unknown_labels:
            raise ValueError(f"{interval}: unexpected target labels: {unknown_labels}")
        y = y_raw.map(TARGET_MAPPING).astype(int)

        X = df[candidate_features].copy()

        # Verify zero missing/duplicates within the single interval file
        total_missing = int(df.isna().sum().sum())
        exact_dups = int(df.duplicated().sum())
        feature_dups = int(X.duplicated().sum())

        indices = np.arange(len(df))
        X_train, X_test, y_train, y_test, idx_train, idx_test = train_test_split(
            X,
            y,
            indices,
            test_size=test_size,
            stratify=y,
            random_state=random_state,
        )

        # Fit imputer -> zero-variance removal -> standard scaler STRICTLY on X_train
        prep_pipe = Pipeline([
            ("imputer", SimpleImputer(strategy="median")),
            ("var_thresh", VarianceThreshold(threshold=0.0)),
            ("scaler", StandardScaler()),
        ])

        X_train_t = prep_pipe.fit_transform(X_train)
        X_test_t = prep_pipe.transform(X_test)
        support_mask = prep_pipe.named_steps["var_thresh"].get_support()
        kept_features = [col for col, keep in zip(candidate_features, support_mask) if keep]
        dropped_constant_features = [col for col, keep in zip(candidate_features, support_mask) if not keep]

        class_ids = np.array([0, 1])
        balanced_weights = compute_class_weight(class_weight="balanced", classes=class_ids, y=y_train.to_numpy())
        inv_map = {v: k for k, v in TARGET_MAPPING.items()}
        class_weight_dict = {inv_map[int(cid)]: round(float(w), 6) for cid, w in zip(class_ids, balanced_weights)}
        sample_weights_train = compute_sample_weight(class_weight="balanced", y=y_train.to_numpy())

        out_dir = base_out / interval
        out_dir.mkdir(parents=True, exist_ok=True)

        # Save cleaned interval dataset permitted under CC BY-NC 4.0 (gender excluded, normalized target header)
        cleaned_df = X.copy()
        cleaned_df["SE_Process_grade"] = y_raw
        cleaned_df.to_csv(out_dir / f"setapProcess{interval}_cleaned.csv", index=False)

        joblib.dump(prep_pipe, out_dir / "preprocessor.joblib")
        np.savez_compressed(
            out_dir / f"setapProcess{interval}_train_test_transformed.npz",
            X_train=X_train_t,
            X_test=X_test_t,
            y_train=y_train.to_numpy(),
            y_test=y_test.to_numpy(),
            sample_weights_train=sample_weights_train,
            feature_names=np.array(kept_features, dtype=object),
        )

        split_info = {
            "interval": interval,
            "source_file": str(src_csv),
            "source_sha256": _sha256_file(src_csv),
            "total_rows": int(len(df)),
            "train_rows": int(len(idx_train)),
            "test_rows": int(len(idx_test)),
            "test_size": test_size,
            "random_state": random_state,
            "stratified": True,
            "recommended_cv_for_small_n": "RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)",
            "train_indices": idx_train.tolist(),
            "test_indices": idx_test.tolist(),
        }
        (out_dir / "split_indices.json").write_text(json.dumps(split_info, indent=2), encoding="utf-8")

        feature_spec = {
            "interval": interval,
            "raw_target_column": raw_target_col,
            "normalized_target_column": "SE_Process_grade",
            "target_mapping": TARGET_MAPPING,
            "excluded_gender_columns": EXCLUDED_GENDER_COLUMNS,
            "candidate_feature_count": len(candidate_features),
            "dropped_zero_variance_features_train": dropped_constant_features,
            "selected_features": kept_features,
            "selected_feature_count": len(kept_features),
        }
        (out_dir / "feature_spec.json").write_text(json.dumps(feature_spec, indent=2), encoding="utf-8")

        def _dist(series: pd.Series) -> Dict[str, Any]:
            counts = series.value_counts().to_dict()
            total = len(series)
            return {
                inv_map[int(k)]: {"count": int(v), "pct": round(float(v) / total * 100.0, 2)}
                for k, v in sorted(counts.items())
            }

        cfg = {
            "interval": interval,
            "experiment_role": "primary_early_stage" if interval == "T1" else "separate_early_stage_experiment",
            "justification": justification,
            "original_shape": [int(df.shape[0]), int(df.shape[1])],
            "cleaned_shape": [int(cleaned_df.shape[0]), int(cleaned_df.shape[1])],
            "transformed_feature_count": len(kept_features),
            "missing_values_total": total_missing,
            "within_file_exact_duplicates": exact_dups,
            "within_file_feature_duplicates": feature_dups,
            "target_distribution_full": _dist(y),
            "target_distribution_train": _dist(y_train),
            "target_distribution_test": _dist(y_test),
            "imbalance_strategy": "No synthetic oversampling; balanced class/sample weights computed on y_train only.",
            "train_class_weights_balanced": class_weight_dict,
            "limitations": [
                f"Small sample size (n={len(df)}): holdout test split has only {len(idx_test)} rows; pair with RepeatedStratifiedKFold CV during modeling.",
                "Team/semester identifiers (teamNumber, year, semesterId) are absent from downloaded CSVs; cross-interval team-level validation cannot be verified.",
                "15 of 74 SFSU teams are global teams whose features capture only the SFSU student portion (per README.txt).",
            ],
        }
        (out_dir / "preprocessing_config.json").write_text(json.dumps(cfg, indent=2), encoding="utf-8")
        interval_results[interval] = cfg

    summary = {
        "dataset": "UCI SETAP Process Dataset (CC BY-NC 4.0)",
        "readme_verified_license": "CC BY-NC 4.0" if "by-nc/4.0" in readme_text.lower() else "Unknown",
        "excluded_intervals_from_primary_baseline": {
            "T3": "Milestone 3 (prototype implementation — post-planning execution)",
            "T4": "Milestone 4 (beta release — late execution)",
            "T5": "Milestone 5 (final delivery — end-of-semester evaluation time)",
            "T7_T8_T9_T10_T11": "Cumulative intervals extending into prototype/beta/final delivery (M3-M5)",
        },
        "all_11_interval_audit": interval_audit,
        "processed_experiments": interval_results,
    }
    (base_out / "setap_preprocessing_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    return summary

