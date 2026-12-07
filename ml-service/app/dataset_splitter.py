"""
ProjectGuard 80/20 Dataset Splitter (Phase 9)
Prepares reproducible training and testing splits:
- 80% train, 20% test
- Random seed = 42 for reproducibility
- Stratified sampling when class distribution permits (>=2 per class)
- Group-aware splitting when student identifier is available to avoid student leakage
- Handles insufficient data cleanly without artificial label manufacturing
"""
from typing import Dict, Any, Tuple, Optional
import os
import pandas as pd
import numpy as np

MIN_RECORDS_FOR_SPLIT = 10
MIN_PER_CLASS_FOR_STRATIFY = 2


def stratified_group_train_test_indices(
    y: pd.Series,
    groups: pd.Series,
    test_size: float = 0.20,
    random_state: int = 42,
) -> Tuple[Optional[np.ndarray], Optional[np.ndarray], str]:
    """
    Produces a leak-free, class-stratified train/test split by group (e.g. student_profile_id).
    Never splits a single student across train and test, and requires both target classes
    to remain represented in both splits.
    """
    from sklearn.model_selection import StratifiedGroupKFold  # type: ignore

    y_arr = np.asarray(y)
    safe_groups = groups.copy()
    missing_mask = safe_groups.isna()
    if missing_mask.any():
        safe_groups = safe_groups.astype(object)
        for pos in np.where(missing_mask.to_numpy())[0]:
            safe_groups.iloc[pos] = f"__ungrouped_{pos}"
    g_arr = np.asarray(safe_groups.astype(str))

    unique_groups = np.unique(g_arr)
    if len(unique_groups) < 2:
        return (
            None,
            None,
            f"Leak-free grouped split requires at least 2 distinct student groups, found {len(unique_groups)}."
        )

    unique_classes = np.unique(y_arr)
    if len(unique_classes) < 2:
        return (
            None,
            None,
            "At least 2 target outcome classes are required for stratified splitting."
        )

    desired_test_n = max(1, int(round(len(y_arr) * test_size)))
    target_splits = max(2, min(len(unique_groups), int(round(1.0 / max(test_size, 0.05)))))

    best_pair: Optional[Tuple[np.ndarray, np.ndarray]] = None
    for n_splits in range(target_splits, 1, -1):
        sgkf = StratifiedGroupKFold(
            n_splits=n_splits,
            shuffle=True,
            random_state=random_state,
        )
        fold_candidates = []
        for train_idx, test_idx in sgkf.split(np.zeros(len(y_arr)), y_arr, g_arr):
            if len(train_idx) == 0 or len(test_idx) == 0:
                continue
            if len(np.unique(y_arr[train_idx])) < 2 or len(np.unique(y_arr[test_idx])) < 2:
                continue
            diff = abs(len(test_idx) - desired_test_n)
            fold_candidates.append((diff, train_idx, test_idx))
        if fold_candidates:
            fold_candidates.sort(key=lambda item: item[0])
            _, train_best, test_best = fold_candidates[0]
            best_pair = (train_best, test_best)
            break

    if best_pair is None:
        rng = np.random.RandomState(random_state)
        group_stats = {}
        for grp in unique_groups:
            vals = y_arr[g_arr == grp]
            c0 = int(np.sum(vals == unique_classes[0]))
            c1 = int(np.sum(vals == unique_classes[1]))
            group_stats[grp] = (c0, c1)

        shuffled_groups = list(unique_groups)
        rng.shuffle(shuffled_groups)

        c0_groups = [g for g in shuffled_groups if group_stats[g][0] > 0 and group_stats[g][1] == 0]
        c1_groups = [g for g in shuffled_groups if group_stats[g][1] > 0 and group_stats[g][0] == 0]
        mixed_groups = [g for g in shuffled_groups if group_stats[g][0] > 0 and group_stats[g][1] > 0]

        test_groups = set()
        if len(mixed_groups) >= 2:
            n_mixed_test = max(1, min(len(mixed_groups) - 1, int(round(len(mixed_groups) * test_size))))
            test_groups.update(mixed_groups[:n_mixed_test])
        if len(c0_groups) >= 2:
            n0 = max(1, min(len(c0_groups) - 1, int(round(len(c0_groups) * test_size))))
            test_groups.update(c0_groups[:n0])
        if len(c1_groups) >= 2:
            n1 = max(1, min(len(c1_groups) - 1, int(round(len(c1_groups) * test_size))))
            test_groups.update(c1_groups[:n1])

        if test_groups:
            test_mask = np.isin(g_arr, list(test_groups))
            train_idx = np.where(~test_mask)[0]
            test_idx = np.where(test_mask)[0]
            if (
                len(train_idx) > 0
                and len(test_idx) > 0
                and len(np.unique(y_arr[train_idx])) == 2
                and len(np.unique(y_arr[test_idx])) == 2
            ):
                best_pair = (train_idx, test_idx)

    if best_pair is None:
        return (
            None,
            None,
            "Cannot construct a stratified group split with both outcome classes present in both train and test splits (at least 2 student groups must contribute examples to each class)."
        )

    return best_pair[0], best_pair[1], "StratifiedGroupKFold leak-free student-grouped split"


def split_dataset(
    df: pd.DataFrame,
    test_size: float = 0.20,
    random_state: int = 42,
    group_col: Optional[str] = None
) -> Tuple[pd.DataFrame, pd.DataFrame, Dict[str, Any]]:
    """
    Performs 80/20 train/test split on verified, labelled records.
    Returns (train_df, test_df, split_report).
    """
    report: Dict[str, Any] = {
        "total_records": len(df),
        "test_size_ratio": test_size,
        "train_size_ratio": 1.0 - test_size,
        "random_state": random_state,
        "is_ready_for_training": False,
        "message": ""
    }

    if df.empty or len(df) < MIN_RECORDS_FOR_SPLIT:
        report["message"] = (
            f"Dataset contains {len(df)} records, which is below the minimum required "
            f"({MIN_RECORDS_FOR_SPLIT}) for a reliable 80/20 train/test split. "
            "Model training cannot proceed until sufficient verified outcomes are recorded."
        )
        return pd.DataFrame(columns=df.columns), pd.DataFrame(columns=df.columns), report

    target_col = "actual_outcome"
    if target_col not in df.columns:
        report["message"] = f"Missing target column '{target_col}' in dataset."
        return pd.DataFrame(columns=df.columns), pd.DataFrame(columns=df.columns), report

    # Check class counts
    class_counts = df[target_col].astype(str).str.upper().value_counts().to_dict()
    feasible_count = class_counts.get("FEASIBLE", 0)
    not_feasible_count = class_counts.get("NOT_FEASIBLE", 0)

    report["feasible_count"] = feasible_count
    report["not_feasible_count"] = not_feasible_count

    if feasible_count < MIN_PER_CLASS_FOR_STRATIFY or not_feasible_count < MIN_PER_CLASS_FOR_STRATIFY:
        report["message"] = (
            f"Class imbalance constraint violated: FEASIBLE={feasible_count}, NOT_FEASIBLE={not_feasible_count}. "
            f"At least {MIN_PER_CLASS_FOR_STRATIFY} examples of each outcome are required for reliable stratified splitting."
        )
        return pd.DataFrame(columns=df.columns), pd.DataFrame(columns=df.columns), report

    # Group-aware stratified splitting if group_col exists and has non-null group labels
    if group_col and group_col in df.columns and df[group_col].notna().any():
        train_idx, test_idx, split_strategy = stratified_group_train_test_indices(
            df[target_col].astype(str).str.upper(),
            df[group_col],
            test_size=test_size,
            random_state=random_state,
        )
        if train_idx is None or test_idx is None:
            report["message"] = split_strategy
            return pd.DataFrame(columns=df.columns), pd.DataFrame(columns=df.columns), report

        train_df = df.iloc[train_idx].copy().reset_index(drop=True)
        test_df = df.iloc[test_idx].copy().reset_index(drop=True)
        report["splitting_strategy"] = f"{split_strategy} on '{group_col}'"
    else:
        # Stratified sampling by outcome
        shuffled = df.sample(frac=1.0, random_state=random_state).reset_index(drop=True)
        feasible_df = shuffled[shuffled[target_col].str.upper() == "FEASIBLE"]
        not_feasible_df = shuffled[shuffled[target_col].str.upper() == "NOT_FEASIBLE"]

        n_feas_test = max(1, int(round(len(feasible_df) * test_size)))
        n_not_feas_test = max(1, int(round(len(not_feasible_df) * test_size)))

        test_feas = feasible_df.iloc[:n_feas_test]
        train_feas = feasible_df.iloc[n_feas_test:]

        test_not_feas = not_feasible_df.iloc[:n_not_feas_test]
        train_not_feas = not_feasible_df.iloc[n_not_feas_test:]

        train_df = pd.concat([train_feas, train_not_feas]).sample(frac=1.0, random_state=random_state).reset_index(drop=True)
        test_df = pd.concat([test_feas, test_not_feas]).sample(frac=1.0, random_state=random_state).reset_index(drop=True)
        report["splitting_strategy"] = "Stratified sampling by actual_outcome"

    train_feas_count = int((train_df[target_col].astype(str).str.upper() == "FEASIBLE").sum())
    train_not_feas_count = int((train_df[target_col].astype(str).str.upper() == "NOT_FEASIBLE").sum())
    test_feas_count = int((test_df[target_col].astype(str).str.upper() == "FEASIBLE").sum())
    test_not_feas_count = int((test_df[target_col].astype(str).str.upper() == "NOT_FEASIBLE").sum())

    if len(train_df) == 0 or len(test_df) == 0 or train_feas_count == 0 or train_not_feas_count == 0 or test_feas_count == 0 or test_not_feas_count == 0:
        report["message"] = (
            "Stratified split produced an empty partition or a single-class split "
            f"(train F={train_feas_count}/NF={train_not_feas_count}, test F={test_feas_count}/NF={test_not_feas_count})."
        )
        return pd.DataFrame(columns=df.columns), pd.DataFrame(columns=df.columns), report

    report["is_ready_for_training"] = True
    report["train_records"] = len(train_df)
    report["test_records"] = len(test_df)
    report["train_feasible"] = train_feas_count
    report["train_not_feasible"] = train_not_feas_count
    report["test_feasible"] = test_feas_count
    report["test_not_feasible"] = test_not_feas_count
    report["message"] = f"Successfully generated stratified split: {len(train_df)} train, {len(test_df)} test."

    return train_df, test_df, report


def export_splits_to_csv(train_df: pd.DataFrame, test_df: pd.DataFrame, output_dir: str) -> Tuple[str, str]:
    """
    Exports train and test dataframes to projectguard_train.csv and projectguard_test.csv.
    """
    os.makedirs(output_dir, exist_ok=True)
    train_path = os.path.join(output_dir, "projectguard_train.csv")
    test_path = os.path.join(output_dir, "projectguard_test.csv")

    train_df.to_csv(train_path, index=False, encoding="utf-8")
    test_df.to_csv(test_path, index=False, encoding="utf-8")

    return train_path, test_path

