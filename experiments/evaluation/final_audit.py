"""Step 6: Final Reproducibility, Integrity & Production Isolation Audit.

PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA.
"""
from __future__ import annotations

import json
import subprocess
import sys
from pathlib import Path

PYTHON = sys.executable


def _run(script: Path) -> str:
    res = subprocess.run([PYTHON, str(script)], capture_output=True, text=True, check=True)
    return res.stdout


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent.parent
    exp_dir = repo_root / "experiments"

    eval_json_path = exp_dir / "evaluation" / "evaluation_results.json"
    baseline_eval = json.loads(eval_json_path.read_text(encoding="utf-8"))

    # A. Re-run Steps 2, 3, and 4 sequentially following experiments/README.md
    _run(exp_dir / "preprocessing" / "run_preprocessing.py")
    verify_prep_out = _run(exp_dir / "preprocessing" / "verify_preprocessing.py").strip()
    _run(exp_dir / "training" / "run_training.py")
    verify_models_out = _run(exp_dir / "training" / "verify_models.py").strip()
    _run(exp_dir / "evaluation" / "evaluate_all.py")
    _run(exp_dir / "evaluation" / "plot_charts.py")

    reproduced_eval = json.loads(eval_json_path.read_text(encoding="utf-8"))
    exact_match = baseline_eval == reproduced_eval
    assert exact_match, "Reproduced evaluation_results.json differs from initial measured results!"

    # E. Production Isolation Checks
    git_stat = subprocess.run(
        ["git", "status", "--short"],
        cwd=str(repo_root),
        capture_output=True,
        text=True,
        check=True,
    ).stdout.splitlines()

    non_exp_changes = [
        line for line in git_stat
        if not (line.endswith("docs/public-dataset-inspection.md") or " experiments/" in line or line.endswith(" experiments"))
    ]
    assert len(non_exp_changes) == 0, f"Unexpected non-experiment modifications found: {non_exp_changes}"

    prod_models = [p for p in (repo_root / "ml-service" / "models").iterdir() if p.is_file()] if (repo_root / "ml-service" / "models").exists() else []
    assert len(prod_models) == 0, f"Production ml-service/models must stay empty: {prod_models}"

    trainer_text = (repo_root / "ml-service" / "app" / "model_trainer.py").read_text(encoding="utf-8")
    assert "MIN_TRAINING_RECORDS: int = 50" in trainer_text, "50-record production quality gate must remain unchanged"

    charts = sorted(p.name for p in (exp_dir / "evaluation" / "charts").glob("*.svg"))
    assert len(charts) == 7

    audit_summary = {
        "banner": "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA",
        "reproducibility_exact_match": exact_match,
        "verify_preprocessing": verify_prep_out,
        "verify_models": verify_models_out,
        "charts_verified": charts,
        "git_status_lines": git_stat,
        "non_experiment_changes": non_exp_changes,
        "production_models_count": len(prod_models),
        "production_gate_intact": True,
        "product_dataset_status": reproduced_eval["product_dataset"]["status"],
    }
    (exp_dir / "evaluation" / "final_audit_summary.json").write_text(json.dumps(audit_summary, indent=2), encoding="utf-8")
    print(json.dumps(audit_summary, indent=2))


if __name__ == "__main__":
    main()

