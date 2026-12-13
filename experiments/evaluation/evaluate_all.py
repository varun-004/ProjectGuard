"""Step 4: Evaluate saved Step 3 experimental models on untouched Step 2 held-out test splits.

PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA.
"""
from __future__ import annotations

import csv
import json
from pathlib import Path
from typing import Any, Dict, List

import joblib
import numpy as np
from sklearn.metrics import (
    accuracy_score,
    balanced_accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
    roc_auc_score,
)


def _eval_split(
    clf: Any,
    X_test: np.ndarray,
    y_test: np.ndarray,
    labels: List[int],
    target_names: List[str],
    feature_names: List[str],
) -> Dict[str, Any]:
    y_pred = clf.predict(X_test)

    acc = float(accuracy_score(y_test, y_pred))
    bal_acc = float(balanced_accuracy_score(y_test, y_pred))
    prec_macro = float(precision_score(y_test, y_pred, labels=labels, average="macro", zero_division=0))
    rec_macro = float(recall_score(y_test, y_pred, labels=labels, average="macro", zero_division=0))
    f1_macro = float(f1_score(y_test, y_pred, labels=labels, average="macro", zero_division=0))
    prec_weighted = float(precision_score(y_test, y_pred, labels=labels, average="weighted", zero_division=0))
    rec_weighted = float(recall_score(y_test, y_pred, labels=labels, average="weighted", zero_division=0))
    f1_weighted = float(f1_score(y_test, y_pred, labels=labels, average="weighted", zero_division=0))

    rep = classification_report(
        y_test,
        y_pred,
        labels=labels,
        target_names=target_names,
        output_dict=True,
        zero_division=0,
    )
    cm = confusion_matrix(y_test, y_pred, labels=labels).tolist()

    roc_auc_macro_ovr = None
    if hasattr(clf, "predict_proba") and len(set(y_test.tolist())) >= 2:
        try:
            probs = clf.predict_proba(X_test)
            if len(labels) == 2:
                roc_auc_macro_ovr = round(float(roc_auc_score(y_test, probs[:, 1])), 4)
            else:
                roc_auc_macro_ovr = round(
                    float(roc_auc_score(y_test, probs, labels=labels, multi_class="ovr", average="macro")),
                    4,
                )
        except Exception:
            roc_auc_macro_ovr = None

    top_features: List[Dict[str, Any]] = []
    if hasattr(clf, "feature_importances_"):
        imps = clf.feature_importances_
        pairs = sorted(zip(feature_names, imps), key=lambda x: float(x[1]), reverse=True)[:10]
        top_features = [{"feature": str(f), "importance": round(float(v), 5)} for f, v in pairs]

    return {
        "test_size": int(len(y_test)),
        "accuracy": round(acc, 4),
        "balanced_accuracy": round(bal_acc, 4),
        "precision_macro": round(prec_macro, 4),
        "recall_macro": round(rec_macro, 4),
        "f1_macro": round(f1_macro, 4),
        "precision_weighted": round(prec_weighted, 4),
        "recall_weighted": round(rec_weighted, 4),
        "f1_weighted": round(f1_weighted, 4),
        "roc_auc": roc_auc_macro_ovr,
        "confusion_matrix": cm,
        "per_class": {
            cls_name: {
                "precision": round(float(rep[cls_name]["precision"]), 4),
                "recall": round(float(rep[cls_name]["recall"]), 4),
                "f1_score": round(float(rep[cls_name]["f1-score"]), 4),
                "support": int(rep[cls_name]["support"]),
            }
            for cls_name in target_names
        },
        "top_10_features": top_features,
    }


def run_evaluation(experiments_dir: Path) -> Dict[str, Any]:
    eval_dir = experiments_dir / "evaluation"
    eval_dir.mkdir(parents=True, exist_ok=True)

    prep_root = experiments_dir / "preprocessing" / "artifacts"
    models_root = experiments_dir / "models"

    # A. Mendeley evaluation
    m_prep = np.load(prep_root / "mendeley" / "mendeley_train_test_transformed.npz", allow_pickle=True)
    m_X_test = m_prep["X_test"]
    m_y_test = m_prep["y_test"]
    m_feat_names = [str(x) for x in m_prep["feature_names"]]
    m_train_res = json.loads((models_root / "mendeley" / "training_results.json").read_text(encoding="utf-8"))

    mendeley_eval: Dict[str, Any] = {
        "dataset": "Mendeley IT Project Risk Dataset",
        "target": "target_project_risk_class",
        "class_labels": ["low", "medium", "high"],
        "selected_best_cv_model": m_train_res["selected_best_cv_model"],
        "models": {},
    }

    csv_rows: List[Dict[str, Any]] = []
    for name, path_str in m_train_res["saved_models"].items():
        clf = joblib.load(path_str)
        test_metrics = _eval_split(clf, m_X_test, m_y_test, [0, 1, 2], ["low", "medium", "high"], m_feat_names)
        cv_m = m_train_res["models"][name]["cv_metrics"]
        mendeley_eval["models"][name] = {
            "cv_summary": {
                "accuracy_mean": cv_m["accuracy_mean"],
                "accuracy_std": cv_m["accuracy_std"],
                "balanced_accuracy_mean": cv_m["balanced_accuracy_mean"],
                "f1_macro_mean": cv_m["f1_macro_mean"],
                "f1_macro_std": cv_m["f1_macro_std"],
                "f1_weighted_mean": cv_m["f1_weighted_mean"],
                "high_risk_recall_mean": cv_m["high_risk_recall_mean"],
            },
            "test_metrics": test_metrics,
        }
        csv_rows.append({
            "dataset": "Mendeley",
            "interval": "ALL_BASELINE",
            "model": name,
            "cv_acc_mean": cv_m["accuracy_mean"],
            "cv_f1_macro_mean": cv_m["f1_macro_mean"],
            "test_n": test_metrics["test_size"],
            "test_accuracy": test_metrics["accuracy"],
            "test_balanced_accuracy": test_metrics["balanced_accuracy"],
            "test_precision_macro": test_metrics["precision_macro"],
            "test_recall_macro": test_metrics["recall_macro"],
            "test_f1_macro": test_metrics["f1_macro"],
            "test_f1_weighted": test_metrics["f1_weighted"],
            "test_roc_auc": test_metrics["roc_auc"],
            "minority_class": "high",
            "minority_recall": test_metrics["per_class"]["high"]["recall"],
            "minority_f1": test_metrics["per_class"]["high"]["f1_score"],
        })

    # B. UCI SETAP evaluations (T1 primary; T2 and T6 separate)
    setap_eval: Dict[str, Any] = {}
    for interval in ("T1", "T2", "T6"):
        s_prep = np.load(
            prep_root / "setap" / interval / f"setapProcess{interval}_train_test_transformed.npz",
            allow_pickle=True,
        )
        s_X_test = s_prep["X_test"]
        s_y_test = s_prep["y_test"]
        s_feat_names = [str(x) for x in s_prep["feature_names"]]
        s_train_res = json.loads((models_root / "setap" / interval / "training_results.json").read_text(encoding="utf-8"))

        int_eval: Dict[str, Any] = {
            "interval": interval,
            "experiment_role": s_train_res["experiment_role"],
            "target": s_train_res["target"],
            "class_labels": ["F", "A"],
            "selected_best_cv_model": s_train_res["selected_best_cv_model"],
            "limitations": s_train_res["limitations"],
            "models": {},
        }

        for name, path_str in s_train_res["saved_models"].items():
            clf = joblib.load(path_str)
            test_metrics = _eval_split(clf, s_X_test, s_y_test, [0, 1], ["F", "A"], s_feat_names)
            cv_m = s_train_res["models"][name]["cv_metrics"]
            int_eval["models"][name] = {
                "cv_summary": {
                    "accuracy_mean": cv_m["accuracy_mean"],
                    "accuracy_std": cv_m["accuracy_std"],
                    "balanced_accuracy_mean": cv_m["balanced_accuracy_mean"],
                    "f1_macro_mean": cv_m["f1_macro_mean"],
                    "f1_macro_std": cv_m["f1_macro_std"],
                    "f1_weighted_mean": cv_m["f1_weighted_mean"],
                    "minority_F_recall_mean": cv_m["minority_F_recall_mean"],
                },
                "test_metrics": test_metrics,
            }
            csv_rows.append({
                "dataset": "UCI_SETAP",
                "interval": interval,
                "model": name,
                "cv_acc_mean": cv_m["accuracy_mean"],
                "cv_f1_macro_mean": cv_m["f1_macro_mean"],
                "test_n": test_metrics["test_size"],
                "test_accuracy": test_metrics["accuracy"],
                "test_balanced_accuracy": test_metrics["balanced_accuracy"],
                "test_precision_macro": test_metrics["precision_macro"],
                "test_recall_macro": test_metrics["recall_macro"],
                "test_f1_macro": test_metrics["f1_macro"],
                "test_f1_weighted": test_metrics["f1_weighted"],
                "test_roc_auc": test_metrics["roc_auc"],
                "minority_class": "F",
                "minority_recall": test_metrics["per_class"]["F"]["recall"],
                "minority_f1": test_metrics["per_class"]["F"]["f1_score"],
            })

        setap_eval[interval] = int_eval

    # Product dataset status carried forward honestly
    product_status = json.loads((prep_root / "product_dataset_status.json").read_text(encoding="utf-8"))

    output = {
        "banner": "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA",
        "mendeley": mendeley_eval,
        "setap": setap_eval,
        "product_dataset": product_status,
    }
    (eval_dir / "evaluation_results.json").write_text(json.dumps(output, indent=2), encoding="utf-8")

    csv_path = eval_dir / "comparison_tables.csv"
    with csv_path.open("w", newline="", encoding="utf-8") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(csv_rows[0].keys()))
        writer.writeheader()
        writer.writerows(csv_rows)

    print("PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA")
    print("\n=== MENDELEY TEST EVALUATION (n=1,000) ===")
    for name, info in mendeley_eval["models"].items():
        tm = info["test_metrics"]
        print(
            f"  {name:18s} | acc={tm['accuracy']:.4f} | f1_macro={tm['f1_macro']:.4f} | f1_w={tm['f1_weighted']:.4f} "
            f"| high(P={tm['per_class']['high']['precision']:.4f}, R={tm['per_class']['high']['recall']:.4f}, F1={tm['per_class']['high']['f1_score']:.4f}) "
            f"| cm={tm['confusion_matrix']}"
        )

    print("\n=== UCI SETAP TEST EVALUATION (SEPARATE INTERVALS) ===")
    for interval, sinfo in setap_eval.items():
        print(f"--- {interval} (n_test={next(iter(sinfo['models'].values()))['test_metrics']['test_size']}) ---")
        for name, info in sinfo["models"].items():
            tm = info["test_metrics"]
            print(
                f"  {name:18s} | acc={tm['accuracy']:.4f} | f1_macro={tm['f1_macro']:.4f} "
                f"| F(P={tm['per_class']['F']['precision']:.4f}, R={tm['per_class']['F']['recall']:.4f}, F1={tm['per_class']['F']['f1_score']:.4f}) "
                f"| cm={tm['confusion_matrix']}"
            )

    return output


if __name__ == "__main__":
    run_evaluation(Path(__file__).resolve().parent.parent)

