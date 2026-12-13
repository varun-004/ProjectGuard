"""Verify whether the UCI SETAP Product Grade dataset exists (never derive from Process grade)."""
from __future__ import annotations

import json
from pathlib import Path
from typing import Any, Dict

import pandas as pd


def check_product_grade_dataset(experiments_dir: Path) -> Dict[str, Any]:
    """Check experiments/ for any SETAP Product CSVs or productLetterGrade columns."""
    out_dir = experiments_dir / "preprocessing" / "artifacts"
    out_dir.mkdir(parents=True, exist_ok=True)

    setap_dir = experiments_dir / "SETAP PROCESS DATA CORRECT AS FIE2016"
    product_files = sorted(
        str(p) for p in setap_dir.rglob("*")
        if p.is_file() and "product" in p.name.lower()
    ) if setap_dir.exists() else []

    product_cols_found = []
    if setap_dir.exists():
        for csv_path in sorted(setap_dir.glob("*.csv")):
            df_head = pd.read_csv(csv_path, skiprows=1, nrows=1)
            for col in df_head.columns:
                if "product" in col.lower():
                    product_cols_found.append({"file": csv_path.name, "column": col})

    status = "AVAILABLE" if (product_files or product_cols_found) else "BLOCKED"
    result = {
        "dataset": "UCI SETAP SE Product Grade Dataset",
        "status": status,
        "product_files_found": product_files,
        "product_columns_found_in_process_csvs": product_cols_found,
        "reason": (
            "Neither setapProductT1..T11.csv nor productLetterGrade columns exist in the downloaded files. "
            "Per README.txt, SE Process and SE Product are distinct evaluations and must NOT be derived from one another."
            if status == "BLOCKED"
            else "Product grade files/columns located."
        ),
    }
    (out_dir / "product_dataset_status.json").write_text(json.dumps(result, indent=2), encoding="utf-8")
    return result
