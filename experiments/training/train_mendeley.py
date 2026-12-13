"""Step 3A: Experimental model training & Stratified CV on Mendeley IT Project Risk (train split only).

PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA.
Held-out test data (X_test, y_test) is never loaded or touched during Step 3.
"""
from __future__ import annotations

import json
import logging
from pathlib import Path
from typing import Any, Dict, List, Tuple

import joblib
import numpy as np
from sklearn.base import clone
from sklearn.dummy import DummyClassifier
from sklearn.ensemble import GradientBoostingClassifier, RandomForestClassifier
from sklearn.metrics import (
    accuracy_score,
    balanced_accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
)
from sklearn.model_selection import StratifiedKFold
from sklearn.utils.class_weight import compute_sample_weight

CLASS_LABELS = [0, 1, 2]
CLASS_NAMES = ["low", "medium", "high"]


def build_mendeley_models(random_state: int = 42) -> Dict[str, Tuple[Any, Dict[str, Any], bool]]:
    """Return candidate estimators, recorded hyperparameters, and whether sample_weight is needed on fit."""
    models: Dict[str, Tuple[Any, Dict[str, Any], bool]] = {
        "MajorityBaseline": (
            DummyClassifier(strategy="most_frequent"),
            {"strategy": "most_frequent"},
            False,
        ),
        "RandomForest": (
            RandomForestClassifier(
                n_estimators=200,
                max_depth=12,
                min_samples_split=5,
                min_samples_leaf=3,
                max_features="sqrt",
                class_weight="balanced",
                random_state=random_state,
                n_jobs=1,
            ),
            {
                "n_estimators": 200,
                "max_depth": 12,
                "min_samples_split": 5,
                "min_samples_leaf": 3,
                "max_features": "sqrt",
                "class_weight": "balanced",
                "random_state": random_state,
            },
            False,
        ),
        "GradientBoosting": (
            GradientBoostingClassifier(
                n_estimators=120,
                learning_rate=0.05,
                max_depth=3,
                min_samples_leaf=5,
                subsample=0.8,
                random_state=random_state,
            ),
            {
                "n_estimators": 120,
                "learning_rate": 0.05,
                "max_depth": 3,
                "min_samples_leaf": 5,
                "subsample": 0.8,
                "sample_weight": "balanced_per_fold",
                "random_state": random_state,
            },
            True,
        ),
    }
    return models


def _evaluate_cv_folds(
    estimator: Any,
    X_train: np.ndarray,
    y_train: np.ndarray,
    use_sample_weight: bool,
    cv: StratifiedKFold,
) -> Dict[str, Any]:
    fold_acc: List[float] = []
    fold_bal_acc: List[float] = []
    fold_f1_macro: List[float] = []
    fold_f1_weighted: List[float] = []
    fold_high_recall: List[float] = []
    oof_true: List[int] = []
    oof_pred: List[int] = []

    for tr_idx, va_idx in cv.split(X_train, y_train):
        X_tr, X_va = X_train[tr_idx], X_train[va_idx]
        y_tr, y_va = y_train[tr_idx], y_train[va_idx]

        clf = clone(estimator)
        if use_sample_weight:
            sw = compute_sample_weight(class_weight="balanced", y=y_tr)
            clf.fit(X_tr, y_tr, sample_weight=sw)
        else:
            clf.fit(X_tr, y_tr)

        preds = clf.predict(X_va)
        fold_acc.append(float(accuracy_score(y_va, preds)))
        fold_bal_acc.append(float(balanced_accuracy_score(y_va, preds)))
        fold_f1_macro.append(float(f1_score(y_va, preds, labels=CLASS_LABELS, average="macro", zero_division=0)))
        fold_f1_weighted.append(float(f1_score(y_va, preds, labels=CLASS_LABELS, average="weighted", zero_division=0)))

        rep = classification_report(
            y_va, preds, labels=CLASS_LABELS, target_names=CLASS_NAMES, output_dict=True, zero_division=0
        )
        fold_high_recall.append(float(rep["high"]["recall"]))

        oof_true.extend(y_va.tolist())
        oof_pred.extend(preds.tolist())

    oof_rep = classification_report(
        oof_true, oof_pred, labels=CLASS_LABELS, target_names=CLASS_NAMES, output_dict=True, zero_division=0
    )
    oof_cm = confusion_matrix(oof_true, oof_pred, labels=CLASS_LABELS).tolist()

    return {
        "cv_folds": cv.get_n_splits(),
        "accuracy_mean": round(float(np.mean(fold_acc)), 4),
        "accuracy_std": round(float(np.std(fold_acc)), 4),
        "balanced_accuracy_mean": round(float(np.mean(fold_bal_acc)), 4),
        "balanced_accuracy_std": round(float(np.std(fold_bal_acc)), 4),
        "f1_macro_mean": round(float(np.mean(fold_f1_macro)), 4),
        "f1_macro_std": round(float(np.std(fold_f1_macro)), 4),
        "f1_weighted_mean": round(float(np.mean(fold_f1_weighted)), 4),
        "high_risk_recall_mean": round(float(np.mean(fold_high_recall)), 4),
        "high_risk_f1_oof": round(float(oof_rep["high"]["f1-score"]), 4),
        "oof_per_class_report": oof_rep,
        "oof_confusion_matrix": oof_cm,
    }


def run_mendeley_training(experiments_dir: Path, random_state: int = 42) -> Dict[str, Any]:
    """Train Mendeley models strictly on Step 2 train data and save into experiments/models/mendeley/."""
    prep_dir = experiments_dir / "preprocessing" / "artifacts" / "mendeley"
    npz_path = prep_dir / "mendeley_train_test_transformed.npz"
    spec_path = prep_dir / "feature_spec.json"

    data = np.load(npz_path, allow_pickle=True)
    spec = json.loads(spec_path.read_text(encoding="utf-8"))

    # Deliberately load ONLY train arrays; never read X_test or y_test in Step 3.
    X_train = data["X_train"]
    y_train = data["y_train"]
    feature_names = list(data["feature_names"])

    leakage_cols = set(spec["excluded_leakage_columns"])
    for fname in feature_names:
        for lc in leakage_cols:
            if lc in fname:
                raise ValueError(f"Leakage column '{lc}' detected in Mendeley feature '{fname}'")

    models_dir = experiments_dir / "models" / "mendeley"
    models_dir.mkdir(parents=True, exist_ok=True)
    log_dir = experiments_dir / "training" / "logs"
    log_dir.mkdir(parents=True, exist_ok=True)

    logger = logging.getLogger("train_mendeley")
    logger.setLevel(logging.INFO)
    logger.handlers.clear()
    fh = logging.FileHandler(log_dir / "mendeley_training.log", mode="w", encoding="utf-8")
    fh.setFormatter(logging.Formatter("%(asctime)s [%(levelname)s] %(message)s"))
    logger.addHandler(fh)

    logger.info("PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA")
    logger.info("Loaded X_train shape=%s, y_train shape=%s, features=%d", X_train.shape, y_train.shape, len(feature_names))

    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=random_state)
    candidates = build_mendeley_models(random_state=random_state)

    cv_results: Dict[str, Any] = {}
    saved_models: Dict[str, str] = {}
    model_filenames = {
        "MajorityBaseline": "mendeley_risk_majority_baseline.joblib",
        "RandomForest": "mendeley_risk_random_forest.joblib",
        "GradientBoosting": "mendeley_risk_gradient_boosting.joblib",
    }

    for name, (estimator, params, use_sw) in candidates.items():
        logger.info("Running 5-fold Stratified CV on train split for %s (params=%s)", name, params)
        metrics = _evaluate_cv_folds(estimator, X_train, y_train, use_sw, cv)
        cv_results[name] = {"params": params, "cv_metrics": metrics}
        logger.info(
            "%s CV: acc=%.4f bal_acc=%.4f f1_macro=%.4f f1_weighted=%.4f high_recall=%.4f high_f1_oof=%.4f",
            name,
            metrics["accuracy_mean"],
            metrics["balanced_accuracy_mean"],
            metrics["f1_macro_mean"],
            metrics["f1_weighted_mean"],
            metrics["high_risk_recall_mean"],
            metrics["high_risk_f1_oof"],
        )

        # Refit on full train split (test set never touched) and persist inside experiments/models/mendeley/
        final_clf = clone(estimator)
        if use_sw:
            full_sw = compute_sample_weight(class_weight="balanced", y=y_train)
            final_clf.fit(X_train, y_train, sample_weight=full_sw)
        else:
            final_clf.fit(X_train, y_train)

        out_file = models_dir / model_filenames[name]
        joblib.dump(final_clf, out_file)
        saved_models[name] = str(out_file)
        logger.info("Saved experimental model %s -> %s", name, out_file)

    best_by_macro_f1 = max(
        cv_results.keys(),
        key=lambda k: (
            cv_results[k]["cv_metrics"]["f1_macro_mean"],
            cv_results[k]["cv_metrics"]["balanced_accuracy_mean"],
            cv_results[k]["cv_metrics"]["accuracy_mean"],
        ),
    )

    summary = {
        "banner": "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA",
        "dataset": "Mendeley IT Project Risk Dataset",
        "target": spec["target_column"],
        "class_labels": CLASS_NAMES,
        "train_shape": list(X_train.shape),
        "test_set_untouched": True,
        "cv_strategy": "StratifiedKFold(n_splits=5, shuffle=True, random_state=42)",
        "selection_criterion": "f1_macro_mean (tiebreak: balanced_accuracy_mean, accuracy_mean) on train CV only",
        "selected_best_cv_model": best_by_macro_f1,
        "saved_models": saved_models,
        "models": cv_results,
    }
    (models_dir / "training_results.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    logger.info("Best model by train CV f1_macro: %s", best_by_macro_f1)
    return summary

