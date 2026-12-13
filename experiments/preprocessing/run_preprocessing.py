"""Run Step 2 preprocessing end-to-end strictly inside E:\\ProjectGuard\\experiments."""
from __future__ import annotations

import json
from pathlib import Path

from check_product_dataset import check_product_grade_dataset
from preprocess_mendeley import run_mendeley_preprocessing
from preprocess_setap import run_setap_preprocessing


def main() -> None:
    experiments_dir = Path(__file__).resolve().parent.parent

    mendeley_summary = run_mendeley_preprocessing(experiments_dir)
    setap_summary = run_setap_preprocessing(experiments_dir)
    product_status = check_product_grade_dataset(experiments_dir)

    combined = {
        "mendeley": mendeley_summary,
        "setap": setap_summary,
        "product_dataset": product_status,
    }
    out_path = experiments_dir / "preprocessing" / "artifacts" / "preprocessing_run_summary.json"
    out_path.write_text(json.dumps(combined, indent=2), encoding="utf-8")

    print("=== MENDELEY PREPROCESSING SUMMARY ===")
    print(json.dumps({
        "original_shape": mendeley_summary["original_shape"],
        "selected_raw_feature_count": mendeley_summary["selected_raw_feature_count"],
        "excluded_leakage_count": mendeley_summary["excluded_leakage_count"],
        "transformed_feature_count": mendeley_summary["transformed_feature_count"],
        "train_distribution": mendeley_summary["target_distribution_train"],
        "test_distribution": mendeley_summary["target_distribution_test"],
        "train_class_weights_balanced": mendeley_summary["train_class_weights_balanced"],
    }, indent=2))

    print("\n=== UCI SETAP EARLY-STAGE PREPROCESSING SUMMARY ===")
    for interval, cfg in setap_summary["processed_experiments"].items():
        print(f"--- {interval} ({cfg['experiment_role']}) ---")
        print(json.dumps({
            "original_shape": cfg["original_shape"],
            "cleaned_shape": cfg["cleaned_shape"],
            "transformed_feature_count": cfg["transformed_feature_count"],
            "train_distribution": cfg["target_distribution_train"],
            "test_distribution": cfg["target_distribution_test"],
            "train_class_weights_balanced": cfg["train_class_weights_balanced"],
        }, indent=2))

    print("\n=== PRODUCT GRADE DATASET STATUS ===")
    print(json.dumps(product_status, indent=2))


if __name__ == "__main__":
    main()

