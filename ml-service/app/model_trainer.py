"""
ProjectGuard ML Model Trainer (Phase 10)

Implements and compares two binary classifiers:
  - Model A: Random Forest Classifier
  - Model B: Gradient Boosting Classifier

Target: FEASIBLE (1) / NOT_FEASIBLE (0)

Training gate: Minimum 50 authentic verified records with both classes present.
This is a development threshold, not a statistical guarantee.
"""
import hashlib
import json
from typing import Dict, Any, List, Optional, Tuple
import numpy as np
import pandas as pd

from app.dataset_preprocessor import get_feature_matrix
from app.dataset_validator import ALL_COLUMNS

# ── Training gate constants ────────────────────────────────────────────────────
MIN_TRAINING_RECORDS: int = 50
MIN_CLASS_COUNT: int = 5        # minimum examples per class
RANDOM_STATE: int = 42

FEATURE_ORDER: List[str] = [
    "student_skill_level",
    "skill_gap",
    "project_complexity_encoded",
    "team_size",
    "available_hours_per_week",
    "technology_familiarity",
    "number_of_requirements",
    "number_of_features",
    "previous_experience",
    "estimated_effort",
]


# ── Dataset readiness ──────────────────────────────────────────────────────────

def check_dataset_readiness(df: pd.DataFrame) -> Dict[str, Any]:
    """
    Returns a readiness report before training.

    Returns is_ready=True only when:
      - Total authentic record count ≥ MIN_TRAINING_RECORDS
      - Both target classes are present with at least MIN_CLASS_COUNT examples
    """
    total = len(df)
    blocked_reasons: List[str] = []

    if total < MIN_TRAINING_RECORDS:
        blocked_reasons.append(
            f"Insufficient records: {total} available, {MIN_TRAINING_RECORDS} required."
        )

    # Class distribution
    class_distribution: Dict[str, int] = {}
    if "actual_outcome" in df.columns:
        counts = df["actual_outcome"].value_counts().to_dict()
        class_distribution = {str(k): int(v) for k, v in counts.items()}

        for cls in ["FEASIBLE", "NOT_FEASIBLE"]:
            count = class_distribution.get(cls, 0)
            if count < MIN_CLASS_COUNT:
                blocked_reasons.append(
                    f"Class '{cls}' has only {count} examples; need at least {MIN_CLASS_COUNT}."
                )
    else:
        blocked_reasons.append("Target column 'actual_outcome' is missing from dataset.")

    is_ready = len(blocked_reasons) == 0

    return {
        "is_ready": is_ready,
        "total_records": total,
        "required_records": MIN_TRAINING_RECORDS,
        "records_needed": max(0, MIN_TRAINING_RECORDS - total),
        "class_distribution": class_distribution,
        "min_class_count_required": MIN_CLASS_COUNT,
        "blocked_reasons": blocked_reasons,
        "message": (
            "Dataset is ready for training."
            if is_ready
            else f"Training blocked: {'; '.join(blocked_reasons)}"
        ),
    }


# ── Model training ─────────────────────────────────────────────────────────────

def compute_dataset_fingerprint(df: pd.DataFrame) -> str:
    """
    Computes a deterministic, row-order-invariant SHA-256 fingerprint over
    the canonical training features, outcome labels, and non-null identifier columns.
    """
    feature_and_target_cols = [c for c in ALL_COLUMNS if c in df.columns]
    id_cols = [c for c in ["student_profile_id", "project_id"] if c in df.columns]
    if not feature_and_target_cols:
        feature_and_target_cols = sorted(df.columns.tolist())

    canonical_rows: List[str] = []
    for _, row in df[id_cols + feature_and_target_cols].iterrows():
        item: Dict[str, Any] = {}
        for col in id_cols:
            val = row[col]
            if pd.notna(val):
                item[col] = int(val) if isinstance(val, (int, np.integer)) else str(val).strip().upper()
        for col in feature_and_target_cols:
            val = row[col]
            if pd.isna(val):
                item[col] = None
            elif isinstance(val, (float, np.floating)):
                item[col] = round(float(val), 4)
            elif isinstance(val, (int, np.integer)):
                item[col] = int(val)
            else:
                item[col] = str(val).strip().upper()
        canonical_rows.append(json.dumps(item, sort_keys=True, separators=(",", ":")))

    canonical_rows.sort()
    payload = "\n".join(canonical_rows)
    return hashlib.sha256(payload.encode("utf-8")).hexdigest()


def check_model_quality_gate(
    metrics: Dict[str, Any],
    y_test: pd.Series,
) -> Tuple[bool, List[str]]:
    """
    Enforces a minimum evaluation quality floor before allowing automatic activation:
      - Non-zero recall on both outcome classes (prevents majority-class collapse)
      - Macro F1 >= 0.55
      - Accuracy strictly above the majority-class baseline on y_test
    """
    reasons: List[str] = []
    if len(y_test) == 0:
        return False, ["Empty test set."]

    counts = pd.Series(y_test).value_counts()
    majority_baseline = float(counts.max()) / float(len(y_test))
    accuracy = float(metrics.get("accuracy", 0.0))
    f1_macro = float(metrics.get("f1_macro", 0.0))
    feasible_recall = float(metrics.get("feasible_recall", 0.0))
    not_feasible_recall = float(metrics.get("not_feasible_recall", 0.0))

    if len(counts) == 2 and (feasible_recall <= 0.0 or not_feasible_recall <= 0.0):
        reasons.append(
            f"Degenerate class recall (FEASIBLE={feasible_recall:.3f}, NOT_FEASIBLE={not_feasible_recall:.3f}); model collapsed toward one class."
        )
    if f1_macro < 0.55:
        reasons.append(f"Macro F1 ({f1_macro:.3f}) is below minimum quality threshold (0.550).")
    if majority_baseline < 1.0 and accuracy <= majority_baseline:
        reasons.append(
            f"Test accuracy ({accuracy:.3f}) failed to beat majority-class baseline ({majority_baseline:.3f})."
        )

    return len(reasons) == 0, reasons


def _compute_train_cv_summary(
    model_name: str,
    X_train: pd.DataFrame,
    y_train: pd.Series,
    groups_train: Optional[pd.Series] = None,
    params: Optional[Dict[str, Any]] = None,
) -> Dict[str, Any]:
    """Computes cross-validation F1-macro and accuracy on X_train without touching X_test."""
    from sklearn.model_selection import StratifiedGroupKFold, StratifiedKFold  # type: ignore
    from sklearn.metrics import accuracy_score, f1_score  # type: ignore

    counts = y_train.value_counts()
    min_cls = int(counts.min()) if not counts.empty else 0
    if len(counts) < 2 or min_cls < 2:
        return {"cv_folds": 0, "cv_f1_macro_mean": None, "cv_accuracy_mean": None}

    n_splits = min(5, min_cls)
    cv_strategy = "StratifiedKFold"
    splits = None
    if groups_train is not None:
        if groups_train.isna().any() or not groups_train.notna().any():
            return {
                "cv_folds": 0,
                "cv_f1_macro_mean": None,
                "cv_accuracy_mean": None,
                "cv_strategy": "grouped_cv_unavailable",
            }
        safe_groups = groups_train.astype(str)
        n_groups = int(safe_groups.nunique())
        g_splits = min(n_splits, n_groups)
        if g_splits >= 2:
            splitter = StratifiedGroupKFold(n_splits=g_splits, shuffle=True, random_state=RANDOM_STATE)
            splits = [
                (tr, va) for tr, va in splitter.split(X_train, y_train, safe_groups)
                if len(np.unique(y_train.iloc[tr])) == 2 and len(np.unique(y_train.iloc[va])) == 2
            ]
        if not splits:
            # Never fall back to ungrouped StratifiedKFold when student groups exist (prevents student leakage)
            return {
                "cv_folds": 0,
                "cv_f1_macro_mean": None,
                "cv_accuracy_mean": None,
                "cv_strategy": "grouped_cv_unavailable",
            }
        cv_strategy = "StratifiedGroupKFold"
    else:
        splitter = StratifiedKFold(n_splits=n_splits, shuffle=True, random_state=RANDOM_STATE)
        splits = list(splitter.split(X_train, y_train))

    f1_scores: List[float] = []
    acc_scores: List[float] = []
    for tr_idx, va_idx in splits:
        X_tr, y_tr = X_train.iloc[tr_idx], y_train.iloc[tr_idx]
        X_va, y_va = X_train.iloc[va_idx], y_train.iloc[va_idx]
        if model_name == "RandomForest":
            est = train_random_forest(X_tr, y_tr, params)
        else:
            est = train_gradient_boosting(X_tr, y_tr, params)
        preds = est.predict(X_va)
        f1_scores.append(float(f1_score(y_va, preds, labels=[0, 1], average="macro", zero_division=0)))
        acc_scores.append(float(accuracy_score(y_va, preds)))

    if not f1_scores:
        return {
            "cv_folds": 0,
            "cv_f1_macro_mean": None,
            "cv_accuracy_mean": None,
            "cv_strategy": "grouped_cv_unavailable" if groups_train is not None else cv_strategy,
        }

    return {
        "cv_folds": len(f1_scores),
        "cv_f1_macro_mean": round(float(np.mean(f1_scores)), 4),
        "cv_accuracy_mean": round(float(np.mean(acc_scores)), 4),
        "cv_strategy": cv_strategy,
    }


def train_random_forest(
    X_train: pd.DataFrame,
    y_train: pd.Series,
    params: Optional[Dict[str, Any]] = None,
) -> Any:
    """
    Trains a regularized Random Forest Classifier suitable for small sample sizes.
    class_weight='balanced' compensates for unequal class frequencies.
    """
    from sklearn.ensemble import RandomForestClassifier  # type: ignore

    if len(set(pd.Series(y_train).dropna())) < 2:
        raise ValueError("Cannot train classifier: training split must include both outcome classes (NOT_FEASIBLE=0 and FEASIBLE=1).")

    defaults: Dict[str, Any] = {
        "n_estimators": 100,
        "max_depth": 5,
        "min_samples_split": 5,
        "min_samples_leaf": 3,
        "max_features": "sqrt",
        "class_weight": "balanced",
        "random_state": RANDOM_STATE,
        "n_jobs": 1,
    }
    if params:
        defaults.update(params)

    clf = RandomForestClassifier(**defaults)
    clf.fit(X_train, y_train)
    return clf


def train_gradient_boosting(
    X_train: pd.DataFrame,
    y_train: pd.Series,
    params: Optional[Dict[str, Any]] = None,
) -> Any:
    """
    Trains a regularized Gradient Boosting Classifier.

    Uses shallow trees, conservative shrinkage, subsample < 1, and balanced sample weights
    to limit small-sample overfitting and minority-class neglect.
    """
    from sklearn.ensemble import GradientBoostingClassifier  # type: ignore
    from sklearn.utils.class_weight import compute_sample_weight  # type: ignore

    if len(set(pd.Series(y_train).dropna())) < 2:
        raise ValueError("Cannot train classifier: training split must include both outcome classes (NOT_FEASIBLE=0 and FEASIBLE=1).")

    defaults: Dict[str, Any] = {
        "n_estimators": 60,
        "learning_rate": 0.05,
        "max_depth": 2,
        "min_samples_leaf": 3,
        "subsample": 0.8,
        "random_state": RANDOM_STATE,
    }
    if params:
        defaults.update(params)

    clf = GradientBoostingClassifier(**defaults)
    sample_weights = compute_sample_weight(class_weight="balanced", y=y_train)
    clf.fit(X_train, y_train, sample_weight=sample_weights)
    return clf


# ── Model evaluation ───────────────────────────────────────────────────────────

def evaluate_model(
    clf: Any,
    X_test: pd.DataFrame,
    y_test: pd.Series,
    model_name: str,
    require_both_classes: bool = False,
) -> Dict[str, Any]:
    """
    Evaluates a fitted classifier on the held-out test set.

    Guarantees a 2x2 confusion matrix ordered [0=NOT_FEASIBLE, 1=FEASIBLE]
    even when a test slice or predictions collapse to one class, plus macro
    and per-class metrics. When require_both_classes=True, refuses single-class y_test.
    """
    from sklearn.metrics import (  # type: ignore
        accuracy_score,
        precision_score,
        recall_score,
        f1_score,
        confusion_matrix,
        classification_report,
        roc_auc_score,
    )

    unique_test_classes = set(pd.Series(y_test).dropna().unique())
    if require_both_classes and len(unique_test_classes) < 2:
        raise ValueError("Cannot evaluate model: test split lacks both outcome classes (requires both NOT_FEASIBLE=0 and FEASIBLE=1).")

    y_pred = clf.predict(X_test)
    y_pred_proba = None
    roc_auc = None

    # ROC-AUC requires probability estimates, positive class 1 in clf.classes_, and both classes in test set
    classes = list(getattr(clf, "classes_", []))
    if hasattr(clf, "predict_proba") and len(unique_test_classes) == 2 and 1 in classes:
        try:
            pos_idx = classes.index(1)
            y_pred_proba = clf.predict_proba(X_test)[:, pos_idx]
            roc_auc = float(roc_auc_score(y_test, y_pred_proba))
        except Exception:
            roc_auc = None

    cm = confusion_matrix(y_test, y_pred, labels=[0, 1]).tolist()
    report = classification_report(
        y_test,
        y_pred,
        labels=[0, 1],
        target_names=["NOT_FEASIBLE", "FEASIBLE"],
        output_dict=True,
        zero_division=0,
    )

    nf_rep = report.get("NOT_FEASIBLE", {})
    f_rep = report.get("FEASIBLE", {})

    metrics: Dict[str, Any] = {
        "model_name": model_name,
        "accuracy": float(accuracy_score(y_test, y_pred)),
        "precision_weighted": float(
            precision_score(y_test, y_pred, average="weighted", zero_division=0)
        ),
        "recall_weighted": float(
            recall_score(y_test, y_pred, average="weighted", zero_division=0)
        ),
        "f1_weighted": float(
            f1_score(y_test, y_pred, average="weighted", zero_division=0)
        ),
        "precision_macro": float(
            precision_score(y_test, y_pred, labels=[0, 1], average="macro", zero_division=0)
        ),
        "recall_macro": float(
            recall_score(y_test, y_pred, labels=[0, 1], average="macro", zero_division=0)
        ),
        "f1_macro": float(
            f1_score(y_test, y_pred, labels=[0, 1], average="macro", zero_division=0)
        ),
        "not_feasible_precision": float(nf_rep.get("precision", 0.0)),
        "not_feasible_recall": float(nf_rep.get("recall", 0.0)),
        "not_feasible_f1": float(nf_rep.get("f1-score", 0.0)),
        "feasible_precision": float(f_rep.get("precision", 0.0)),
        "feasible_recall": float(f_rep.get("recall", 0.0)),
        "feasible_f1": float(f_rep.get("f1-score", 0.0)),
        "roc_auc": roc_auc,
        "confusion_matrix": cm,
        "per_class_report": report,
        "test_set_size": len(y_test),
        "class_distribution_test": {
            str(k): int(v) for k, v in zip(*np.unique(y_test, return_counts=True))
        },
        "actual_labels": y_test.tolist(),
        "predicted_labels": y_pred.tolist(),
    }

    # Feature importance (RF and GB both support this)
    if hasattr(clf, "feature_importances_"):
        importances = clf.feature_importances_
        metrics["feature_importance"] = {
            feat: float(imp)
            for feat, imp in zip(FEATURE_ORDER, importances)
        }

    return metrics


def compare_models(
    models: Dict[str, Any],
    X_test: pd.DataFrame,
    y_test: pd.Series,
    require_both_classes: bool = True,
) -> Dict[str, Any]:
    """
    Evaluates all models and returns a comparison dictionary.
    Refuses evaluation if the split lacks both classes unless require_both_classes=False.
    """
    evaluations: Dict[str, Any] = {}
    for name, clf in models.items():
        evaluations[name] = evaluate_model(clf, X_test, y_test, name, require_both_classes=require_both_classes)
    return evaluations


def select_best_model(comparison: Dict[str, Any]) -> str:
    """
    Selects the best model prioritizing macro F1-score (protecting minority-class recall),
    then weighted F1-score, then ROC-AUC, then accuracy.
    Does NOT select solely on accuracy.
    """
    best_name = ""
    best_key = (-1.0, -1.0, -1.0, -1.0)

    for name, metrics in comparison.items():
        f1_macro = float(metrics.get("f1_macro", metrics.get("f1_weighted", 0.0)))
        f1_weighted = float(metrics.get("f1_weighted", 0.0))
        auc_raw = metrics.get("roc_auc")
        auc = float(auc_raw) if auc_raw is not None else -1.0
        acc = float(metrics.get("accuracy", 0.0))
        key = (f1_macro, f1_weighted, auc, acc)
        if key > best_key:
            best_key = key
            best_name = name

    return best_name


# ── Full training pipeline ─────────────────────────────────────────────────────

def run_training_pipeline(
    df: pd.DataFrame,
    rf_params: Optional[Dict[str, Any]] = None,
    gb_params: Optional[Dict[str, Any]] = None,
    test_size: float = 0.20,
) -> Dict[str, Any]:
    """
    End-to-end training pipeline:
      1. Readiness gate
      2. Feature encoding
      3. Train/test split
      4. Train RF + GBM
      5. Evaluate and compare
      6. Return results (models + metrics); persistence is handled by ModelRegistry
    """
    from app.dataset_splitter import stratified_group_train_test_indices

    readiness = check_dataset_readiness(df)
    if not readiness["is_ready"]:
        return {
            "status": "TRAINING_BLOCKED",
            "readiness": readiness,
            "models": {},
            "comparison": {},
            "best_model": None,
        }

    X, y = get_feature_matrix(df)

    # Drop rows where X or y has NaN (should not happen after validation but safety check)
    valid_mask = X.notna().all(axis=1) & y.notna()
    df_valid = df.loc[valid_mask].reset_index(drop=True)
    X = X[valid_mask].reset_index(drop=True)
    y = y[valid_mask].reset_index(drop=True)

    if len(X) < MIN_TRAINING_RECORDS:
        reason = f"After removing NaN rows, only {len(X)} valid records remain."
        readiness["is_ready"] = False
        readiness["blocked_reasons"].append(reason)
        readiness["message"] = f"Training blocked: {'; '.join(readiness['blocked_reasons'])}"
        return {
            "status": "TRAINING_BLOCKED",
            "readiness": readiness,
            "models": {},
            "comparison": {},
            "best_model": None,
        }

    if "student_profile_id" not in df_valid.columns or df_valid["student_profile_id"].isna().any():
        reason = "Training blocked: student_profile_id is required on all records for leak-free student-grouped splitting (no leaky row split fallback allowed)."
        readiness["is_ready"] = False
        readiness["blocked_reasons"].append(reason)
        readiness["message"] = f"Training blocked: {'; '.join(readiness['blocked_reasons'])}"
        return {
            "status": "TRAINING_BLOCKED",
            "readiness": readiness,
            "models": {},
            "comparison": {},
            "best_model": None,
        }

    train_idx, test_idx, split_strategy = stratified_group_train_test_indices(
        y,
        df_valid["student_profile_id"],
        test_size=test_size,
        random_state=RANDOM_STATE,
    )
    if train_idx is None or test_idx is None:
        readiness["is_ready"] = False
        readiness["blocked_reasons"].append(split_strategy)
        readiness["message"] = f"Training blocked: {'; '.join(readiness['blocked_reasons'])}"
        return {
            "status": "TRAINING_BLOCKED",
            "readiness": readiness,
            "models": {},
            "comparison": {},
            "best_model": None,
        }

    X_train, X_test = X.iloc[train_idx], X.iloc[test_idx]
    y_train, y_test = y.iloc[train_idx], y.iloc[test_idx]
    groups_train = df_valid.iloc[train_idx]["student_profile_id"]
    groups_test = df_valid.iloc[test_idx]["student_profile_id"]
    train_student_ids = groups_train.unique().tolist()
    test_student_ids = groups_test.unique().tolist()

    if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
        reason = (
            "Training blocked: grouped train/test split lacks both outcome classes "
            f"(train_classes={len(np.unique(y_train))}, test_classes={len(np.unique(y_test))})."
        )
        readiness["is_ready"] = False
        readiness["blocked_reasons"].append(reason)
        readiness["message"] = f"Training blocked: {'; '.join(readiness['blocked_reasons'])}"
        return {
            "status": "TRAINING_BLOCKED",
            "readiness": readiness,
            "models": {},
            "comparison": {},
            "best_model": None,
        }

    dataset_fingerprint = compute_dataset_fingerprint(df_valid)

    rf_model = train_random_forest(X_train, y_train, rf_params)
    gb_model = train_gradient_boosting(X_train, y_train, gb_params)

    models = {
        "RandomForest": rf_model,
        "GradientBoosting": gb_model,
    }

    comparison = compare_models(models, X_test, y_test)
    comparison["RandomForest"].update(
        _compute_train_cv_summary("RandomForest", X_train, y_train, groups_train, rf_params)
    )
    comparison["GradientBoosting"].update(
        _compute_train_cv_summary("GradientBoosting", X_train, y_train, groups_train, gb_params)
    )

    best_name = select_best_model(comparison)
    quality_passed, quality_reasons = check_model_quality_gate(comparison[best_name], y_test)

    return {
        "status": "TRAINING_COMPLETE" if quality_passed else "TRAINING_QUALITY_REJECTED",
        "readiness": readiness,
        "models": models,          # fitted sklearn estimators (not serialized here)
        "comparison": comparison,
        "best_model": best_name,
        "quality_gate_passed": quality_passed,
        "quality_gate_reasons": quality_reasons,
        "dataset_fingerprint": dataset_fingerprint,
        "splitting_strategy": split_strategy,
        "train_student_ids": train_student_ids,
        "test_student_ids": test_student_ids,
        "train_size": len(X_train),
        "test_size": len(X_test),
    }

