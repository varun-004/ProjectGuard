"""Step 3B: Experimental model training & RepeatedStratifiedKFold CV on UCI SETAP (T1 primary; T2, T6 separate).

PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA.
Never concatenates T1..T11; excludes gender attributes; never touches X_test/y_test during Step 3.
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
from sklearn.model_selection import RepeatedStratifiedKFold
from sklearn.utils.class_weight import compute_sample_weight

CLASS_LABELS = [0, 1]
CLASS_NAMES = ["F", "A"]
GENDER_COLUMNS = {"femaleTeamMembersPercent", "teamLeadGender"}
JUSTIFIED_INTERVALS = ["T1", "T2", "T6"]


def build_setap_models(random_state: int = 42) -> Dict[str, Tuple[Any, Dict[str, Any], bool]]:
    """Return conservative small-sample estimators, hyperparameters, and sample_weight flag."""
    return {
        "MajorityBaseline": (
            DummyClassifier(strategy="most_frequent"),
            {"strategy": "most_frequent"},
            False,
        ),
        "RandomForest": (
            RandomForestClassifier(
                n_estimators=100,
                max_depth=4,
                min_samples_split=4,
                min_samples_leaf=3,
                max_features="sqrt",
                class_weight="balanced",
                random_state=random_state,
                n_jobs=1,
            ),
            {
                "n_estimators": 100,
                "max_depth": 4,
                "min_samples_split": 4,
                "min_samples_leaf": 3,
                "max_features": "sqrt",
                "class_weight": "balanced",
                "random_state": random_state,
            },
            False,
        ),
        "GradientBoosting": (
            GradientBoostingClassifier(
                n_estimators=60,
                learning_rate=0.05,
                max_depth=2,
                min_samples_leaf=3,
                subsample=0.8,
                random_state=random_state,
            ),
            {
                "n_estimators": 60,
                "learning_rate": 0.05,
                "max_depth": 2,
                "min_samples_leaf": 3,
                "subsample": 0.8,
                "sample_weight": "balanced_per_fold",
                "random_state": random_state,
            },
            True,
        ),
    }


def _evaluate_repeated_cv(
    estimator: Any,
    X_train: np.ndarray,
    y_train: np.ndarray,
    use_sample_weight: bool,
    cv: RepeatedStratifiedKFold,
    n_splits: int = 5,
) -> Dict[str, Any]:
    fold_acc: List[float] = []
    fold_bal_acc: List[float] = []
    fold_f1_macro: List[float] = []
    fold_f1_weighted: List[float] = []
    fold_f_recall: List[float] = []
    first_repeat_true: List[int] = []
    first_repeat_pred: List[int] = []

    for fold_idx, (tr_idx, va_idx) in enumerate(cv.split(X_train, y_train)):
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
        fold_f_recall.append(float(rep["F"]["recall"]))

        if fold_idx < n_splits:
            first_repeat_true.extend(y_va.tolist())
            first_repeat_pred.extend(preds.tolist())

    first_repeat_cm = confusion_matrix(first_repeat_true, first_repeat_pred, labels=CLASS_LABELS).tolist()
    first_repeat_rep = classification_report(
        first_repeat_true, first_repeat_pred, labels=CLASS_LABELS, target_names=CLASS_NAMES, output_dict=True, zero_division=0
    )

    return {
        "total_cv_evaluations": len(fold_acc),
        "accuracy_mean": round(float(np.mean(fold_acc)), 4),
        "accuracy_std": round(float(np.std(fold_acc)), 4),
        "balanced_accuracy_mean": round(float(np.mean(fold_bal_acc)), 4),
        "balanced_accuracy_std": round(float(np.std(fold_bal_acc)), 4),
        "f1_macro_mean": round(float(np.mean(fold_f1_macro)), 4),
        "f1_macro_std": round(float(np.std(fold_f1_macro)), 4),
        "f1_weighted_mean": round(float(np.mean(fold_f1_weighted)), 4),
        "minority_F_recall_mean": round(float(np.mean(fold_f_recall)), 4),
        "first_repeat_confusion_matrix": first_repeat_cm,
        "first_repeat_per_class_report": first_repeat_rep,
    }


def run_setap_training(experiments_dir: Path, random_state: int = 42) -> Dict[str, Any]:
    """Train isolated SETAP models on T1 (primary), T2, and T6 train splits only."""
    log_dir = experiments_dir / "training" / "logs"
    log_dir.mkdir(parents=True, exist_ok=True)

    logger = logging.getLogger("train_setap")
    logger.setLevel(logging.INFO)
    logger.handlers.clear()
    fh = logging.FileHandler(log_dir / "setap_training.log", mode="w", encoding="utf-8")
    fh.setFormatter(logging.Formatter("%(asctime)s [%(levelname)s] %(message)s"))
    logger.addHandler(fh)

    logger.info("PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA")

    all_results: Dict[str, Any] = {}

    for interval in JUSTIFIED_INTERVALS:
        prep_dir = experiments_dir / "preprocessing" / "artifacts" / "setap" / interval
        npz_path = prep_dir / f"setapProcess{interval}_train_test_transformed.npz"
        spec = json.loads((prep_dir / "feature_spec.json").read_text(encoding="utf-8"))
        cfg = json.loads((prep_dir / "preprocessing_config.json").read_text(encoding="utf-8"))

        data = np.load(npz_path, allow_pickle=True)
        # Deliberately load ONLY train arrays; X_test/y_test never accessed in Step 3.
        X_train = data["X_train"]
        y_train = data["y_train"]
        feature_names = list(data["feature_names"])

        leaked_gender = GENDER_COLUMNS.intersection(set(feature_names))
        if leaked_gender:
            raise ValueError(f"{interval}: forbidden gender features present: {leaked_gender}")

        models_dir = experiments_dir / "models" / "setap" / interval
        models_dir.mkdir(parents=True, exist_ok=True)

        cv = RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=random_state)
        candidates = build_setap_models(random_state=random_state)

        logger.info("=== %s (%s) | X_train=%s ===", interval, cfg["experiment_role"], X_train.shape)
        interval_models: Dict[str, Any] = {}
        saved_paths: Dict[str, str] = {}
        filenames = {
            "MajorityBaseline": f"setap_{interval.lower()}_process_majority_baseline.joblib",
            "RandomForest": f"setap_{interval.lower()}_process_random_forest.joblib",
            "GradientBoosting": f"setap_{interval.lower()}_process_gradient_boosting.joblib",
        }

        for name, (estimator, params, use_sw) in candidates.items():
            metrics = _evaluate_repeated_cv(estimator, X_train, y_train, use_sw, cv, n_splits=5)
            interval_models[name] = {"params": params, "cv_metrics": metrics}
            logger.info(
                "%s | %s CV (5x10): acc=%.4f+-%.4f bal_acc=%.4f f1_macro=%.4f+-%.4f F_recall=%.4f",
                interval,
                name,
                metrics["accuracy_mean"],
                metrics["accuracy_std"],
                metrics["balanced_accuracy_mean"],
                metrics["f1_macro_mean"],
                metrics["f1_macro_std"],
                metrics["minority_F_recall_mean"],
            )

            final_clf = clone(estimator)
            if use_sw:
                sw_full = compute_sample_weight(class_weight="balanced", y=y_train)
                final_clf.fit(X_train, y_train, sample_weight=sw_full)
            else:
                final_clf.fit(X_train, y_train)

            out_file = models_dir / filenames[name]
            joblib.dump(final_clf, out_file)
            saved_paths[name] = str(out_file)

        best_model = max(
            interval_models.keys(),
            key=lambda k: (
                interval_models[k]["cv_metrics"]["f1_macro_mean"],
                interval_models[k]["cv_metrics"]["balanced_accuracy_mean"],
                interval_models[k]["cv_metrics"]["accuracy_mean"],
            ),
        )

        interval_summary = {
            "banner": "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA",
            "interval": interval,
            "experiment_role": cfg["experiment_role"],
            "justification": cfg["justification"],
            "target": spec["normalized_target_column"],
            "class_labels": CLASS_NAMES,
            "train_shape": list(X_train.shape),
            "test_set_untouched": True,
            "cv_strategy": "RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)",
            "selection_criterion": "f1_macro_mean (tiebreak: balanced_accuracy_mean, accuracy_mean) on train CV only",
            "selected_best_cv_model": best_model,
            "limitations": cfg["limitations"],
            "saved_models": saved_paths,
            "models": interval_models,
        }
        (models_dir / "training_results.json").write_text(json.dumps(interval_summary, indent=2), encoding="utf-8")
        all_results[interval] = interval_summary

    overall_path = experiments_dir / "models" / "setap" / "setap_training_results.json"
    overall_path.write_text(json.dumps(all_results, indent=2), encoding="utf-8")
    return all_results

