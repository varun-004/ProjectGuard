"""Orchestrate Step 3 experimental training strictly inside E:\\ProjectGuard\\experiments."""
from __future__ import annotations

import json
from pathlib import Path

from train_mendeley import run_mendeley_training
from train_setap import run_setap_training


def main() -> None:
    experiments_dir = Path(__file__).resolve().parent.parent

    mendeley_res = run_mendeley_training(experiments_dir, random_state=42)
    setap_res = run_setap_training(experiments_dir, random_state=42)

    combined = {
        "banner": "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA",
        "mendeley": mendeley_res,
        "setap": setap_res,
    }
    summary_path = experiments_dir / "models" / "training_summary.json"
    summary_path.write_text(json.dumps(combined, indent=2), encoding="utf-8")

    print("PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA\n")
    print("=== MENDELEY 5-FOLD STRATIFIED CV (TRAIN SPLIT ONLY) ===")
    for name, info in mendeley_res["models"].items():
        m = info["cv_metrics"]
        print(
            f"  {name:18s} | acc={m['accuracy_mean']:.4f} | bal_acc={m['balanced_accuracy_mean']:.4f} | "
            f"f1_macro={m['f1_macro_mean']:.4f} | f1_w={m['f1_weighted_mean']:.4f} | high_recall={m['high_risk_recall_mean']:.4f}"
        )
    print("  Best train CV model:", mendeley_res["selected_best_cv_model"])

    print("\n=== UCI SETAP REPEATED 5x10 STRATIFIED CV (TRAIN SPLITS ONLY, SEPARATE INTERVALS) ===")
    for interval, sres in setap_res.items():
        print(f"--- {interval} ({sres['experiment_role']}) ---")
        for name, info in sres["models"].items():
            m = info["cv_metrics"]
            print(
                f"  {name:18s} | acc={m['accuracy_mean']:.4f}+-{m['accuracy_std']:.4f} | bal_acc={m['balanced_accuracy_mean']:.4f} | "
                f"f1_macro={m['f1_macro_mean']:.4f}+-{m['f1_macro_std']:.4f} | F_recall={m['minority_F_recall_mean']:.4f}"
            )
        print("  Best train CV model:", sres["selected_best_cv_model"])


if __name__ == "__main__":
    main()

