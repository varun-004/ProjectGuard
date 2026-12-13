"""Step 4D: Generate crisp SVG evaluation and distribution charts from real measured outputs.

PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA.
Uses pure SVG generation so zero extra plotting dependencies are required.
"""
from __future__ import annotations

import html
import json
from pathlib import Path
from typing import Any, Dict, List, Tuple

BANNER = "PUBLIC DATA EXPERIMENT — NOT PROJECTGUARD STUDENT OUTCOME DATA"


def _esc(text: str) -> str:
    return html.escape(str(text), quote=True)


def _svg_wrapper(width: int, height: int, title: str, body: str) -> str:
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" role="img" aria-label="{_esc(title)}">
  <rect width="{width}" height="{height}" fill="#FFFFFF" rx="12" />
  <rect x="1" y="1" width="{width - 2}" height="{height - 2}" fill="none" stroke="#E2E8F0" stroke-width="1.5" rx="11" />
  <text x="28" y="34" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="18" font-weight="700" fill="#0F172A">{_esc(title)}</text>
  <rect x="28" y="44" width="{width - 56}" height="24" rx="6" fill="#FEF3C7" stroke="#FDE68A" />
  <text x="40" y="60" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11" font-weight="700" fill="#92400E">{_esc(BANNER)}</text>
{body}
</svg>
"""


def _bar_chart_group(
    x0: float,
    y0: float,
    w: float,
    h: float,
    categories: List[str],
    series: List[Tuple[str, str, List[float]]],
    y_max: float = 1.0,
    value_fmt: str = "{:.2f}",
    title: str = "",
) -> str:
    parts: List[str] = []
    if title:
        parts.append(
            f'  <text x="{x0:.1f}" y="{y0 - 14:.1f}" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="14" font-weight="700" fill="#1E293B">{_esc(title)}</text>'
        )

    # Grid lines
    for i in range(6):
        val = y_max * i / 5.0
        yy = y0 + h - (h * i / 5.0)
        parts.append(f'  <line x1="{x0:.1f}" y1="{yy:.1f}" x2="{x0 + w:.1f}" y2="{yy:.1f}" stroke="#E2E8F0" stroke-width="1" />')
        parts.append(
            f'  <text x="{x0 - 8:.1f}" y="{yy + 4:.1f}" text-anchor="end" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11" fill="#64748B">{value_fmt.format(val)}</text>'
        )

    parts.append(f'  <line x1="{x0:.1f}" y1="{y0 + h:.1f}" x2="{x0 + w:.1f}" y2="{y0 + h:.1f}" stroke="#94A3B8" stroke-width="1.5" />')

    n_cats = len(categories)
    n_ser = len(series)
    slot_w = w / n_cats
    group_w = slot_w * 0.72
    bar_w = group_w / max(1, n_ser)

    for c_idx, cat in enumerate(categories):
        gx = x0 + c_idx * slot_w + (slot_w - group_w) / 2.0
        for s_idx, (sname, color, vals) in enumerate(series):
            val = float(vals[c_idx])
            bh = 0.0 if y_max <= 0 else (val / y_max) * h
            bx = gx + s_idx * bar_w + 1.5
            bw = max(4.0, bar_w - 3.0)
            by = y0 + h - bh
            parts.append(f'  <rect x="{bx:.1f}" y="{by:.1f}" width="{bw:.1f}" height="{bh:.1f}" rx="3" fill="{color}" />')
            parts.append(
                f'  <text x="{bx + bw / 2.0:.1f}" y="{by - 4:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="10" font-weight="600" fill="#334155">{value_fmt.format(val)}</text>'
            )
        parts.append(
            f'  <text x="{x0 + (c_idx + 0.5) * slot_w:.1f}" y="{y0 + h + 18:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11.5" font-weight="600" fill="#1E293B">{_esc(cat)}</text>'
        )

    # Legend
    lx = x0
    ly = y0 + h + 38
    for sname, color, _ in series:
        parts.append(f'  <rect x="{lx:.1f}" y="{ly:.1f}" width="12" height="12" rx="2" fill="{color}" />')
        parts.append(
            f'  <text x="{lx + 17:.1f}" y="{ly + 10:.1f}" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11" fill="#334155">{_esc(sname)}</text>'
        )
        lx += 18 + len(sname) * 6.8 + 14

    return "\n".join(parts)


def _cm_panel(
    x0: float,
    y0: float,
    cell: int,
    matrix: List[List[int]],
    labels: List[str],
    title: str,
) -> str:
    n = len(labels)
    total = max(1, sum(sum(r) for r in matrix))
    max_val = max(1, max(v for r in matrix for v in r))
    parts = [
        f'  <text x="{x0 + (n * cell) / 2.0:.1f}" y="{y0 - 22:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="13" font-weight="700" fill="#0F172A">{_esc(title)}</text>',
        f'  <text x="{x0 + (n * cell) / 2.0:.1f}" y="{y0 - 6:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="10.5" fill="#64748B">Predicted Label</text>',
    ]
    for r in range(n):
        cy = y0 + r * cell
        parts.append(
            f'  <text x="{x0 - 8:.1f}" y="{cy + cell / 2.0 + 4:.1f}" text-anchor="end" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11" font-weight="600" fill="#334155">{_esc(labels[r])}</text>'
        )
        for c in range(n):
            val = int(matrix[r][c])
            ratio = val / max_val
            # Indigo tint scaling
            alpha = 0.08 + 0.77 * ratio
            bg = f"rgba(79, 70, 229, {alpha:.2f})"
            fg = "#FFFFFF" if alpha > 0.48 else "#0F172A"
            cx = x0 + c * cell
            parts.append(f'  <rect x="{cx:.1f}" y="{cy:.1f}" width="{cell}" height="{cell}" fill="{bg}" stroke="#CBD5E1" stroke-width="1" />')
            parts.append(
                f'  <text x="{cx + cell / 2.0:.1f}" y="{cy + cell / 2.0 - 1:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="13" font-weight="700" fill="{fg}">{val}</text>'
            )
            parts.append(
                f'  <text x="{cx + cell / 2.0:.1f}" y="{cy + cell / 2.0 + 14:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="9.5" fill="{fg}">({val / total * 100:.1f}%)</text>'
            )
    for c in range(n):
        cx = x0 + c * cell
        parts.append(
            f'  <text x="{cx + cell / 2.0:.1f}" y="{y0 + n * cell + 16:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="11" font-weight="600" fill="#334155">{_esc(labels[c])}</text>'
        )
    parts.append(
        f'  <text x="{x0 - 38:.1f}" y="{y0 + (n * cell) / 2.0:.1f}" text-anchor="middle" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="10.5" fill="#64748B" transform="rotate(-90 {x0 - 38:.1f} {y0 + (n * cell) / 2.0:.1f})">Actual Label</text>'
    )
    return "\n".join(parts)


def generate_all_charts(experiments_dir: Path) -> List[str]:
    eval_dir = experiments_dir / "evaluation"
    charts_dir = eval_dir / "charts"
    charts_dir.mkdir(parents=True, exist_ok=True)

    eval_data = json.loads((eval_dir / "evaluation_results.json").read_text(encoding="utf-8"))
    prep_summary = json.loads(
        (experiments_dir / "preprocessing" / "artifacts" / "preprocessing_run_summary.json").read_text(encoding="utf-8")
    )

    generated: List[str] = []

    # 1. Dataset Target Distributions
    m_dist = prep_summary["mendeley"]["target_distribution_full"]
    s_exps = prep_summary["setap"]["processed_experiments"]
    body1 = "\n".join([
        _bar_chart_group(
            x0=70, y0=120, w=340, h=200,
            categories=["low", "medium", "high"],
            series=[("Share (%)", "#4F46E5", [m_dist["low"]["pct"], m_dist["medium"]["pct"], m_dist["high"]["pct"]])],
            y_max=100.0, value_fmt="{:.1f}%", title="Mendeley IT Risk (n = 5,000)",
        ),
        _bar_chart_group(
            x0=500, y0=120, w=360, h=200,
            categories=["T1 (n=64)", "T2 (n=74)", "T6 (n=74)"],
            series=[
                ("Grade A (%)", "#10B981", [s_exps["T1"]["target_distribution_full"]["A"]["pct"], s_exps["T2"]["target_distribution_full"]["A"]["pct"], s_exps["T6"]["target_distribution_full"]["A"]["pct"]]),
                ("Grade F (%)", "#EF4444", [s_exps["T1"]["target_distribution_full"]["F"]["pct"], s_exps["T2"]["target_distribution_full"]["F"]["pct"], s_exps["T6"]["target_distribution_full"]["F"]["pct"]]),
            ],
            y_max=100.0, value_fmt="{:.1f}%", title="UCI SETAP Process Grade (Separate Intervals)",
        ),
    ])
    p1 = charts_dir / "dataset_target_distributions.svg"
    p1.write_text(_svg_wrapper(900, 410, "Dataset Target Class Distributions (Full Pre-Split Counts)", body1), encoding="utf-8")
    generated.append(str(p1))

    # 2. Mendeley Model Comparison (CV vs Held-out Test)
    m_models = eval_data["mendeley"]["models"]
    m_names = ["MajorityBaseline", "RandomForest", "GradientBoosting"]
    body2 = "\n".join([
        _bar_chart_group(
            x0=70, y0=120, w=370, h=220,
            categories=["Majority", "RandomForest", "GradBoost"],
            series=[
                ("CV Accuracy", "#94A3B8", [m_models[n]["cv_summary"]["accuracy_mean"] for n in m_names]),
                ("Test Accuracy", "#4F46E5", [m_models[n]["test_metrics"]["accuracy"] for n in m_names]),
                ("CV Macro F1", "#F59E0B", [m_models[n]["cv_summary"]["f1_macro_mean"] for n in m_names]),
                ("Test Macro F1", "#0EA5E9", [m_models[n]["test_metrics"]["f1_macro"] for n in m_names]),
            ],
            y_max=1.0, value_fmt="{:.2f}", title="Overall Metrics: 5-Fold Train CV vs Held-Out Test (n=1,000)",
        ),
        _bar_chart_group(
            x0=520, y0=120, w=340, h=220,
            categories=["Majority", "RandomForest", "GradBoost"],
            series=[
                ("CV high Recall", "#F97316", [m_models[n]["cv_summary"]["high_risk_recall_mean"] for n in m_names]),
                ("Test high Recall", "#DC2626", [m_models[n]["test_metrics"]["per_class"]["high"]["recall"] for n in m_names]),
                ("Test high F1", "#7C3AED", [m_models[n]["test_metrics"]["per_class"]["high"]["f1_score"] for n in m_names]),
            ],
            y_max=1.0, value_fmt="{:.2f}", title="Minority HIGH-Risk Class Performance (n_test = 30)",
        ),
    ])
    p2 = charts_dir / "mendeley_model_comparison.svg"
    p2.write_text(_svg_wrapper(900, 430, "Mendeley IT Risk — Model Performance Comparison (CV vs Held-Out Test)", body2), encoding="utf-8")
    generated.append(str(p2))

    # 3. Mendeley Per-Class Performance
    body3 = _bar_chart_group(
        x0=75, y0=120, w=780, h=230,
        categories=["Majority: low", "Majority: med", "Majority: high", "RF: low", "RF: med", "RF: high", "GB: low", "GB: med", "GB: high"],
        series=[
            ("Precision", "#6366F1", [m_models[m]["test_metrics"]["per_class"][c]["precision"] for m in m_names for c in ("low", "medium", "high")]),
            ("Recall", "#10B981", [m_models[m]["test_metrics"]["per_class"][c]["recall"] for m in m_names for c in ("low", "medium", "high")]),
            ("F1-score", "#F59E0B", [m_models[m]["test_metrics"]["per_class"][c]["f1_score"] for m in m_names for c in ("low", "medium", "high")]),
        ],
        y_max=1.0, value_fmt="{:.2f}", title="Per-Class Test Precision, Recall & F1 (Mendeley n_test = 1,000)",
    )
    p3 = charts_dir / "mendeley_per_class_metrics.svg"
    p3.write_text(_svg_wrapper(900, 430, "Mendeley IT Risk — Per-Class Test Performance", body3), encoding="utf-8")
    generated.append(str(p3))

    # 4. Mendeley Confusion Matrices
    body4 = "\n".join([
        _cm_panel(65, 130, 68, m_models["MajorityBaseline"]["test_metrics"]["confusion_matrix"], ["low", "med", "high"], "MajorityBaseline (Acc 0.693)"),
        _cm_panel(365, 130, 68, m_models["RandomForest"]["test_metrics"]["confusion_matrix"], ["low", "med", "high"], "RandomForest (Acc 0.696)"),
        _cm_panel(665, 130, 68, m_models["GradientBoosting"]["test_metrics"]["confusion_matrix"], ["low", "med", "high"], "GradientBoosting (Macro F1 0.440)"),
    ])
    p4 = charts_dir / "mendeley_confusion_matrices.svg"
    p4.write_text(_svg_wrapper(920, 390, "Mendeley IT Risk — Held-Out Test Confusion Matrices (n_test = 1,000)", body4), encoding="utf-8")
    generated.append(str(p4))

    # 5. UCI SETAP Model Comparison Across Separate Intervals (T1, T2, T6)
    s_data = eval_data["setap"]
    s_cats = ["T1: Maj", "T1: RF", "T1: GB", "T2: Maj", "T2: RF", "T2: GB", "T6: Maj", "T6: RF", "T6: GB"]
    body5 = "\n".join([
        _bar_chart_group(
            x0=75, y0=120, w=790, h=220,
            categories=s_cats,
            series=[
                ("CV Macro F1 (5x10)", "#94A3B8", [s_data[i]["models"][m]["cv_summary"]["f1_macro_mean"] for i in ("T1", "T2", "T6") for m in m_names]),
                ("Test Macro F1", "#4F46E5", [s_data[i]["models"][m]["test_metrics"]["f1_macro"] for i in ("T1", "T2", "T6") for m in m_names]),
                ("Test Accuracy", "#0EA5E9", [s_data[i]["models"][m]["test_metrics"]["accuracy"] for i in ("T1", "T2", "T6") for m in m_names]),
                ("Test Minority F Recall", "#EF4444", [s_data[i]["models"][m]["test_metrics"]["per_class"]["F"]["recall"] for i in ("T1", "T2", "T6") for m in m_names]),
            ],
            y_max=1.0, value_fmt="{:.2f}", title="Separate Experiments: T1 (n_test=13), T2 (n_test=15), T6 (n_test=15)",
        ),
    ])
    p5 = charts_dir / "setap_model_comparison.svg"
    p5.write_text(_svg_wrapper(910, 425, "UCI SETAP Process Grade — CV vs Held-Out Test Across T1, T2, T6", body5), encoding="utf-8")
    generated.append(str(p5))

    # 6. UCI SETAP Confusion Matrices Grid (3 intervals x 3 models)
    cm_panels: List[str] = []
    y_offsets = {"T1": 125, "T2": 325, "T6": 525}
    x_offsets = {"MajorityBaseline": 95, "RandomForest": 385, "GradientBoosting": 675}
    for interval in ("T1", "T2", "T6"):
        y0 = y_offsets[interval]
        cm_panels.append(
            f'  <text x="24" y="{y0 + 75}" font-family="Inter, Segoe UI, Arial, sans-serif" font-size="15" font-weight="800" fill="#4F46E5">{interval}</text>'
        )
        for m in m_names:
            tm = s_data[interval]["models"][m]["test_metrics"]
            cm_panels.append(
                _cm_panel(
                    x_offsets[m], y0, 72,
                    tm["confusion_matrix"],
                    ["F", "A"],
                    f"{interval} {m} (F1={tm['f1_macro']:.2f})",
                )
            )
    p6 = charts_dir / "setap_confusion_matrices.svg"
    p6.write_text(_svg_wrapper(910, 720, "UCI SETAP Process Grade — Held-Out Test Confusion Matrices (T1, T2, T6)", "\n".join(cm_panels)), encoding="utf-8")
    generated.append(str(p6))

    # 7. Top Feature Importances (Best CV Models: Mendeley GB & SETAP T1 RF)
    m_top = m_models["GradientBoosting"]["test_metrics"]["top_10_features"][:8]
    t1_top = s_data["T1"]["models"]["RandomForest"]["test_metrics"]["top_10_features"][:8]
    body7 = "\n".join([
        _bar_chart_group(
            x0=70, y0=120, w=380, h=200,
            categories=[x["feature"].replace("numeric__", "").replace("nominal__", "").replace("ordinal__", "")[:12] for x in m_top],
            series=[("Importance", "#4F46E5", [x["importance"] for x in m_top])],
            y_max=max(0.25, max(x["importance"] for x in m_top) * 1.15),
            value_fmt="{:.3f}",
            title="Mendeley GradientBoosting Top 8 Features",
        ),
        _bar_chart_group(
            x0=520, y0=120, w=380, h=200,
            categories=[x["feature"][:12] for x in t1_top],
            series=[("Importance", "#0EA5E9", [x["importance"] for x in t1_top])],
            y_max=max(0.10, max(x["importance"] for x in t1_top) * 1.15),
            value_fmt="{:.3f}",
            title="UCI SETAP T1 RandomForest Top 8 Features",
        ),
    ])
    p7 = charts_dir / "top_feature_importances.svg"
    p7.write_text(_svg_wrapper(930, 410, "Top Feature Importances (Best Train-CV Experimental Models)", body7), encoding="utf-8")
    generated.append(str(p7))

    print(f"Generated {len(generated)} SVG charts under {charts_dir}")
    for g in generated:
        print(" ", g)
    return generated


if __name__ == "__main__":
    generate_all_charts(Path(__file__).resolve().parent.parent)

