"""Verify all Step 3 experimental models reload and infer cleanly without touching production registry."""
from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np


def verify_models() -> None:
    repo_root = Path(__file__).resolve().parent.parent.parent
    experiments_dir = repo_root / "experiments"
    models_root = experiments_dir / "models"
    prep_root = experiments_dir / "preprocessing" / "artifacts"

    # Confirm production ml-service/models/ stays completely untouched/empty
    prod_models_dir = repo_root / "ml-service" / "models"
    if prod_models_dir.exists():
        prod_files = [p for p in prod_models_dir.iterdir() if p.is_file()]
        assert len(prod_files) == 0, f"Production ml-service/models must stay empty, found: {prod_files}"

    # Verify Mendeley saved models reload and predict cleanly (using sample from X_train only)
    m_res = json.loads((models_root / "mendeley" / "training_results.json").read_text(encoding="utf-8"))
    m_X = np.load(prep_root / "mendeley" / "mendeley_train_test_transformed.npz", allow_pickle=True)["X_train"][:3]
    assert len(m_res["saved_models"]) == 3
    for name, path_str in m_res["saved_models"].items():
        p = Path(path_str)
        assert p.exists(), f"Missing model file: {p}"
        clf = joblib.load(p)
        preds = clf.predict(m_X)
        proba = clf.predict_proba(m_X)
        assert len(preds) == 3
        assert proba.shape == (3, 3)

    # Verify SETAP saved models reload and predict cleanly (using sample from X_train only)
    for interval in ("T1", "T2", "T6"):
        s_res = json.loads((models_root / "setap" / interval / "training_results.json").read_text(encoding="utf-8"))
        s_X = np.load(
            prep_root / "setap" / interval / f"setapProcess{interval}_train_test_transformed.npz",
            allow_pickle=True,
        )["X_train"][:3]
        assert len(s_res["saved_models"]) == 3
        for name, path_str in s_res["saved_models"].items():
            p = Path(path_str)
            assert p.exists(), f"Missing model file: {p}"
            clf = joblib.load(p)
            preds = clf.predict(s_X)
            proba = clf.predict_proba(s_X)
            assert len(preds) == 3
            assert proba.shape == (3, 2)

    print("ALL 12 EXPERIMENTAL MODELS LOADED AND INFERRED CLEANLY. PRODUCTION REGISTRY UNTOUCHED (0 MODELS).")


if __name__ == "__main__":
    verify_models()

