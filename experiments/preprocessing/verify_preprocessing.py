"""Verify Step 2 preprocessing outputs, split disjointness, zero leakage, and train-only fitting."""
from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd


def verify_all() -> None:
    experiments_dir = Path(__file__).resolve().parent.parent
    artifacts = experiments_dir / "preprocessing" / "artifacts"

    # 1. Verify Mendeley
    m_dir = artifacts / "mendeley"
    m_spec = json.loads((m_dir / "feature_spec.json").read_text(encoding="utf-8"))
    m_cfg = json.loads((m_dir / "preprocessing_config.json").read_text(encoding="utf-8"))
    m_split = json.loads((m_dir / "split_indices.json").read_text(encoding="utf-8"))
    m_prep = joblib.load(m_dir / "preprocessor.joblib")
    m_data = np.load(m_dir / "mendeley_train_test_transformed.npz", allow_pickle=True)

    leakage_cols = {
        "schedule_delay_days",
        "actual_duration_days",
        "budget_overrun_pct",
        "actual_budget_uah",
        "deliverable_completion_pct",
        "quality_score_1_5",
    }
    assert set(m_spec["excluded_leakage_columns"]) == leakage_cols
    assert not any(col in m_spec["selected_raw_features"] for col in leakage_cols)
    assert not any(any(lc in fname for lc in leakage_cols) for fname in m_spec["transformed_feature_names"])
    assert len(set(m_split["train_indices"]).intersection(set(m_split["test_indices"]))) == 0
    assert m_split["train_rows"] + m_split["test_rows"] == 5000
    assert m_data["X_train"].shape == (4000, m_spec["transformed_feature_count"])
    assert m_data["X_test"].shape == (1000, m_spec["transformed_feature_count"])
    assert len(m_data["sample_weights_train"]) == 4000
    assert np.isfinite(m_data["X_train"]).all() and np.isfinite(m_data["X_test"]).all()
    assert m_prep is not None

    # Confirm StandardScaler fitted on X_train only (train scaled cols mean ~0; test col means generally != 0)
    feat_names = list(m_data["feature_names"])
    num_indices = [i for i, n in enumerate(feat_names) if n.startswith("numeric__")]
    train_means = np.abs(m_data["X_train"][:, num_indices].mean(axis=0))
    test_means = np.abs(m_data["X_test"][:, num_indices].mean(axis=0))
    assert np.all(train_means < 1e-9), "Numeric train features should have zero mean after train-only StandardScaler"
    assert np.any(test_means > 1e-4), "Test features should not be centered independently"

    # 2. Verify SETAP T1, T2, T6
    expected_counts = {"T1": (64, 51, 13), "T2": (74, 59, 15), "T6": (74, 59, 15)}
    for interval, (n_tot, n_tr, n_te) in expected_counts.items():
        s_dir = artifacts / "setap" / interval
        s_spec = json.loads((s_dir / "feature_spec.json").read_text(encoding="utf-8"))
        s_split = json.loads((s_dir / "split_indices.json").read_text(encoding="utf-8"))
        s_pipe = joblib.load(s_dir / "preprocessor.joblib")
        s_data = np.load(s_dir / f"setapProcess{interval}_train_test_transformed.npz", allow_pickle=True)
        cleaned = pd.read_csv(s_dir / f"setapProcess{interval}_cleaned.csv")

        for gcol in ("femaleTeamMembersPercent", "teamLeadGender"):
            assert gcol not in s_spec["selected_features"]
            assert gcol not in cleaned.columns

        assert len(set(s_split["train_indices"]).intersection(set(s_split["test_indices"]))) == 0
        assert len(cleaned) == n_tot
        assert s_data["X_train"].shape == (n_tr, s_spec["selected_feature_count"])
        assert s_data["X_test"].shape == (n_te, s_spec["selected_feature_count"])
        assert np.isfinite(s_data["X_train"]).all() and np.isfinite(s_data["X_test"]).all()
        assert np.all(np.abs(s_data["X_train"].mean(axis=0)) < 1e-9)
        assert s_pipe is not None

    # 3. Verify Product Dataset status is BLOCKED
    p_status = json.loads((artifacts / "product_dataset_status.json").read_text(encoding="utf-8"))
    assert p_status["status"] == "BLOCKED"
    assert len(p_status["product_files_found"]) == 0
    assert len(p_status["product_columns_found_in_process_csvs"]) == 0

    print("ALL STEP 2 PREPROCESSING VERIFICATION CHECKS PASSED.")


if __name__ == "__main__":
    verify_all()

