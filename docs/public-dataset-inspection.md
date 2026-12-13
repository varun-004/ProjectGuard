# ProjectGuard Public ML Dataset Inspection Report (Task 1)

**Inspection Date:** 2026-12-11
**Policy Compliance:** Strictly read-only inspection. Zero models trained, zero original dataset files modified, zero production code/DB/ML config modified, zero Git commits or pushes performed.
**Inspected Directories:**
1. **Mendeley Dataset:** [experiments/Risk of IT project failure/](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure)
2. **UCI SETAP Dataset:** [experiments/SETAP PROCESS DATA CORRECT AS FIE2016/](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016)

---

## 1. File Inventory & Record Counts

### 1.1 Mendeley Dataset (`Risk of IT project failure`)

| File | Format / Notes | Sheets / Structure | Data Rows | Total Columns |
|---|---|---|---:|---:|
| [it_project_dataset_risk.csv](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure/it_project_dataset_risk.csv) | Semicolon-delimited (`;`), comma decimals (`,`), UTF-8 | Single flat table (`5,001` physical lines) | **5,000** | **30** |
| [it_project_dataset_risk.xlsx](file:///E:/ProjectGuard/experiments/Risk%20of%20IT%20project%20failure/it_project_dataset_risk.xlsx) | Excel OpenXML workbook | Sheet `Projects` (`5,001` rows, identical 30 headers) | **5,000** | **30** |
| *(same workbook)* | Sheet `Data_Dictionary` | Variable notes (`31` rows incl. header) | **30** *(field docs)* | **2** (`column`, `usage_note`) |

### 1.2 UCI SETAP Dataset (`SETAP PROCESS DATA CORRECT AS FIE2016`)

| File | Milestone Interval | Physical Lines | Data Rows | Columns | Target Header Name |
|---|---|---:|---:|---:|---|
| [README.txt](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/README.txt) | Documentation | `427` | — | — | — |
| [setapProcessT1.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT1.csv) | `T1` (`M1`) | `66` | **64** | **85** | `SE Process grade` |
| [setapProcessT2.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT2.csv) | `T2` (`M2`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT3.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT3.csv) | `T3` (`M3`) | `76` | **74** | **85** | `SE Process grade ` *(trailing space)* |
| [setapProcessT4.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT4.csv) | `T4` (`M4`) | `65` | **63** | **85** | `SE Process grade` |
| [setapProcessT5.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT5.csv) | `T5` (`M5`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT6.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT6.csv) | `T6` (`M1–M2`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT7.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT7.csv) | `T7` (`M1–M3`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT8.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT8.csv) | `T8` (`M1–M4`) | `76` | **74** | **85** | `SE Process class` |
| [setapProcessT9.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT9.csv) | `T9` (`M1–M5`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT10.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT10.csv) | `T10` (`M4–M5`) | `76` | **74** | **85** | `SE Process grade` |
| [setapProcessT11.csv](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/setapProcessT11.csv) | `T11` (`M3–M5`) | `76` | **74** | **85** | `SE Process class` |
| **Total (`T1`–`T11`)** | `11` intervals | — | **793** *(rows)* | **85** | *(Only **74** unique teams total; `setapProductT*` not present)* |

Note: Each SETAP CSV has a comment header on line 1 (`# SETAP Process Training Data for Time Interval N,,,...`) followed by the column header row on line 2 (`skiprows=1` required).

---

## 2. Columns & Data Types

### 2.1 Mendeley Dataset (`30` Columns, `n = 5,000`)

| # | Column | Parsed `dtype` | Unique / Range / Categories | Nulls | Timing & Dictionary Note (`Data_Dictionary`) |
|---:|---|---|---|---:|---|
| 1 | `project_type` | `object` | `7`: `software` (`1191`), `cybersecurity` (`796`), `data` (`699`), `ERP` (`609`), `cloud` (`595`), `mobile` (`582`), `infrastructure` (`528`) | 0 | Baseline (`Ознака або цільова змінна`) |
| 2 | `industry` | `object` | `8`: `manufacturing` (`657`), `finance` (`643`), `energy` (`629`), `public` (`622`), `retail` (`619`), `healthcare` (`618`), `education` (`606`), `telecom` (`606`) | 0 | Baseline |
| 3 | `methodology` | `object` | `3`: `Agile` (`2408`), `Hybrid` (`1298`), `Waterfall` (`1294`) | 0 | Baseline |
| 4 | `complexity` | `object` | `4`: `medium` (`1857`), `high` (`1507`), `low` (`896`), `very_high` (`740`) | 0 | Baseline |
| 5 | `priority` | `object` | `4`: `medium` (`1933`), `high` (`1675`), `critical` (`820`), `low` (`572`) | 0 | Baseline |
| 6 | `team_size` | `int64` | `3` to `22` (mean `10.01`; `3` rows `> 20`) | 0 | Baseline |
| 7 | `team_avg_experience_years` | `float64` | `0.5` to `13.6` (mean `5.57`) | 0 | Baseline |
| 8 | `planned_budget_uah` | `int64` | `15,000` to `865,827` (mean `40,292.26`) | 0 | Baseline |
| 9 | `planned_duration_months` | `float64` | `2.3` to `36.0` (mean `13.96`) | 0 | Baseline |
| 10 | `planned_effort_hours` | `int64` | `1,230` to `100,000` (mean `20,268.21`) | 0 | Baseline |
| 11 | `resource_utilization_pct` | `float64` | `41.9` to `115.0` (mean `77.98`) | 0 | Baseline |
| 12 | `requirements_volatility_pct` | `float64` | `1.0` to `95.37` (mean `35.79`) | 0 | Baseline / Execution instability estimate |
| 13 | `dependency_count` | `int64` | `0` to `14` (mean `5.02`) | 0 | Baseline |
| 14 | `vendor_count` | `int64` | `0` to `6` (mean `1.17`) | 0 | Baseline |
| 15 | `risk_register_count` | `int64` | `0` to `19` (mean `7.23`) | 0 | Baseline |
| 16 | `risk_mitigation_maturity_1_5` | `int64` | `1` to `5` (mean `3.01`) | 0 | Baseline |
| 17 | `stakeholder_engagement_1_5` | `int64` | `1` to `5` (mean `3.00`) | 0 | Baseline |
| 18 | `expected_change_requests` | `int64` | `0` to `11` (mean `3.22`) | 0 | Baseline |
| 19 | `expected_team_turnover_pct` | `float64` | `0.1` to `45.0` (mean `13.09`) | 0 | Baseline |
| 20 | `legacy_integration_required` | `int64` | `0` or `1` (mean `0.36`) | 0 | Baseline |
| 21 | `data_quality_maturity_1_5` | `int64` | `1` to `5` (mean `3.01`) | 0 | Baseline |
| 22 | `security_requirements_level_1_5` | `int64` | `1` to `5` (mean `2.96`) | 0 | Baseline |
| 23 | `governance_maturity_1_5` | `int64` | `1` to `5` (mean `2.97`) | 0 | Baseline |
| 24 | `schedule_delay_days` | `int64` | `-12` to `145` (mean `28.65`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 25 | `actual_duration_days` | `int64` | `89` to `1,214` (mean `453.54`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 26 | `budget_overrun_pct` | `float64` | `-17.2` to `77.6` (mean `32.80`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 27 | `actual_budget_uah` | `int64` | `12,420` to `1,230,340` (mean `53,606.95`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 28 | `deliverable_completion_pct` | `float64` | `68.2` to `100.0` (mean `93.18`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 29 | `quality_score_1_5` | `float64` | `2.6` to `5.0` (mean `4.46`) | 0 | **Outcome-time (`"Result; do not include at the beginning"`)** |
| 30 | `target_project_risk_class` | `object` | `3`: `low` (`3462`), `medium` (`1387`), `high` (`151`) | 0 | **Target label (`low / medium / high`)** |

### 2.2 UCI SETAP Dataset (`85` Columns Across `setapProcessT1.csv`–`setapProcessT11.csv`)

While `README.txt` describes `115` raw TAM features (`L308–L426`), the downloaded `setapProcessT1..T11.csv` files contain **`85` columns** (`84` numeric predictors + `1` target column):

- **Team composition (`1`–`4`, `int64`/`float64`):** `teamMemberCount` (`int64`, `3–7`), `femaleTeamMembersPercent` (`float64`), `teamLeadGender` (`int64`, `0/1`), `teamDistribution` (`int64`, `0=local, 1=global`).
- **Response & weekly timecard aggregates (`5`–`64`, mostly `float64` + integer counts in `T5`):** `teamMemberResponseCount` (`int64`), plus `Total`, `Average`, and `StandardDeviation` (overall, `ByWeek`, and `ByStudent`) for `meetingHours`, `inPersonMeetingHours`, `nonCodingDeliverablesHours`, `codingDeliverablesHours`, `helpHours`, and `responses`. *(Note: `T1–T4, T6–T11` have `74 float64 + 10 int64 + 1 object`; `T5` has `67 float64 + 17 int64 + 1 object` because some `T5` integer timecard fields parse without decimals.)*
- **Git/SVN tool logs (`65`–`81`):** `commitCount` (`int64`), `uniqueCommitMessageCount` (`int64`), `uniqueCommitMessagePercent` (`float64`), `commitMessageLengthTotal` (`int64`), `commitMessageLengthAverage`, `commitMessageLengthStandardDeviation`, plus weekly and per-student aggregations (`averageCommitCountByWeek`, `averageUniqueCommitMessageCountByStudent`, etc.).
- **Instructor issue tracking (`82`–`84`, `int64`):** `issueCount`, `onTimeIssueCount`, `lateIssueCount`.
- **Target (`85`, `object`):** `'SE Process grade'` (or `'SE Process grade '` in `T3`, `'SE Process class'` in `T8` & `T11`) taking `'A'` or `'F'`.
- **Omitted vs `README.txt` (`30` columns absent from CSVs):** `year`, `semester`, `timeInterval`, `teamNumber`, `semesterId`; `18` `leadAdminHours*` and `globalLeadAdminHours*` columns; `5` trailing student-commit summary columns (`standardDeviationUniqueCommitMessageCountByStudent`, `averageUniqueCommitMessagePercentByStudent`, `standardDeviationUniqueCommitMessagePercentByStudent`, `averageCommitMessageLength*ByStudent` variants after col 81); and `productLetterGrade`.

---

## 3. Missing Values & Duplicate Records

- **Mendeley (`5,000 x 30`):**
  - Missing values: **`0` missing cells** across all `150,000` values (`0` nulls in every column).
  - Exact duplicate rows: **`0`**.
  - Feature-only duplicate rows (excluding target): **`0`**.
- **UCI SETAP (`T1`–`T11`, `793` total rows):**
  - Missing values (`NULL`/`null`/`?`/empty): **`0` missing cells** across all `11` CSVs (the `leadAdminHours*` and `globalLeadAdminHours*` columns that `README.txt` warns contain frequent `NULL`s were already stripped from these files).
  - Within-file exact duplicates: **`0`** in every `Ti` file.
  - Within-file feature-only duplicates: **`0`** in every `Ti` file.
  - **Cross-file duplication hazard:** Across `T1`–`T11`, all `793` rows come from the **same `74` SFSU teams** measured at different/overlapping intervals (`T6–T11` cumulatively aggregate `T1–T5`), and the CSVs omit `teamNumber` and `semesterId`, making naive concatenation leak the same team across files.

---

## 4. Target Class Distributions

### 4.1 Mendeley (`target_project_risk_class`, `n = 5,000`)

| Class | Count | Share (%) | Imbalance Notes |
|---|---:|---:|---|
| `low` | **3,462** | **69.24%** | Majority class |
| `medium` | **1,387** | **27.74%** | Intermediate risk |
| `high` | **151** | **3.02%** | Severe minority (`22.93 : 1` `low` vs `high`) |

### 4.2 UCI SETAP (`SE Process grade` / `SE Process class`)

| File / Subset | Rows (`n`) | `A` (At/Above Expectations) | `F` (Below Expectations) | `A %` | `F %` |
|---|---:|---:|---:|---:|---:|
| `setapProcessT1.csv` | `64` | **44** | **20** | 68.75% | 31.25% |
| `setapProcessT4.csv` | `63` | **45** | **18** | 71.43% | 28.57% |
| `T2, T3, T5, T6, T7, T8, T9, T10, T11` (each) | `74` | **49** | **25** | 66.22% | 33.78% |
| Pooled `T1–T11` *(repeated teams)* | `793` | **530** | **263** | 66.83% | 33.17% |

---

## 5. Complete UCI README & Time Intervals (`T1`–`T11`)

Per [README.txt](file:///E:/ProjectGuard/experiments/SETAP%20PROCESS%20DATA%20CORRECT%20AS%20FIE2016/README.txt):
- **Study Setting:** Collected over **7 semesters** (**Fall 2012 – Fall 2015**) across **18 class sections** (`CSC 640`, `CSC 648`, `CSC 848`) at San Francisco State University involving **383 students** in **74 teams** (**59 local teams** at SFSU + **15 global teams**, 3–7 SFSU students per row).
- **SAM → TAM Pipeline:** Weekly Student Activity Measures (`SAM` from weekly timecards `WTS`, instructor observations `IO`, and version-control tool logs `TL`) are aggregated into Team Activity Measures (`TAM`) for each milestone period.
- **Process vs Product Labels:** Two independent semester-end instructor grades (`A` / `F`) exist in SETAP — **SE Process** (`49 A / 25 F`, present here) and **SE Product** (`42 A / 32 F`, absent from this folder). `README.txt` notes they must be modeled separately.
- **Total Issues Logged in Full Study:** `255` issues (`202` on-time, `53` late). Activity hours per team row range from `[2.5, 90.1]` hrs in `T1` up to `[136.4, 982.1]` hrs in cumulative `T9`.

### All 11 Time Intervals + `T0`

| Interval | Milestone Span Covered | Lifecycle Role |
|---|---|---|
| `T0` *(not present in CSVs)* | Milestone 0 | Pre-milestone kickoff / baseline |
| `T1` (`setapProcessT1.csv`) | **M1** | High-level requirements & specifications |
| `T2` (`setapProcessT2.csv`) | **M2** | More detailed requirements & specifications |
| `T3` (`setapProcessT3.csv`) | **M3** | First working prototype |
| `T4` (`setapProcessT4.csv`) | **M4** | Beta release |
| `T5` (`setapProcessT5.csv`) | **M5** | Final delivery |
| `T6` (`setapProcessT6.csv`) | **M1 – M2** inclusive | Combined requirements & specification phase |
| `T7` (`setapProcessT7.csv`) | **M1 – M3** inclusive | Requirements through first prototype |
| `T8` (`setapProcessT8.csv`) | **M1 – M4** inclusive | Requirements through beta release |
| `T9` (`setapProcessT9.csv`) | **M1 – M5** inclusive | Full-semester cumulative activity (`M1`–`M5`) |
| `T10` (`setapProcessT10.csv`) | **M4 – M5** inclusive | Late implementation & final delivery phase |
| `T11` (`setapProcessT11.csv`) | **M3 – M5** inclusive | Prototype through final delivery (implementation focus) |

---

## 6. Sources, Authors & Licenses

| Dataset | Source / Provenance | Authors / Attribution | License & Terms |
|---|---|---|---|
| **UCI SETAP** | San Francisco State University SETAP v0.7 (UCI ML Repository / FIE 2016: *"Using the Random Forest Classifier to Assess and Predict Student Learning of Software Engineering Teamwork"*, NSF grant `NSF-TUES1140172`) | San Francisco State University, **Dragutin Petkovic** (`petkovic@sfsu.edu`), **Marc Sosnick-Perez**, K. Okada, R. Todtenhoefer, S. Huang, N. Miglani, A. Vigil | **Creative Commons Attribution-NonCommercial 4.0 International (`CC BY-NC 4.0`)** — explicitly permits non-commercial research with attribution; **commercial use prohibited**; authors request email notice on research usage. |
| **Mendeley (`Risk of IT project failure`)** | No local `README` or `LICENSE` file in download folder; workbook OpenXML `docProps/core.xml` lists `dc:creator = openpyxl`, `cp:lastModifiedBy = Елена Шаповалова`, Ukrainian `App.xml` / `Data_Dictionary` notes (`"Аркуші"`, `"Ознака або цільова змінна"`), currency `UAH`, and created timestamp `2026-11-01T15:53:46Z`. Public web queries did not index a matching DOI/license page for `it_project_dataset_risk`. | Attributed in XLSX metadata to **Елена Шаповалова** (no DOI/citation bundled locally) | **Unverified locally.** Cannot confirm Creative Commons / commercial redistribution license until original Mendeley record citation/license is checked. Strong indicators of synthetic/simulated enterprise IT generation (`planned_effort_hours` up to `100,000`, `budget_uah`). |

---

## 7. Outcome-Time Columns & Potential Target Leakage

### 7.1 Mendeley Dataset (`Risk of IT project failure`)

Six columns are explicit **post-project outcome measurements**, corroborated directly by `Data_Dictionary` (`"Result; do not include at the beginning"`):

| Outcome-Time Column | Range Observed (`high` vs `low` risk mean) | Leakage / Methodological Issue |
|---|---|---|
| `schedule_delay_days` | `high`: min `32`, mean `84.01` vs `low`: min `-12`, mean `18.40` | Direct outcome metric known only after project slip/completion. |
| `actual_duration_days` | `high`: mean `503.79` vs `low`: mean `442.83` | Post-completion calendar duration. |
| `budget_overrun_pct` | `high`: min `17.3`, mean `44.30` vs `low`: min `-17.2`, mean `29.54` | Known only after budget closeout. |
| `actual_budget_uah` | `high`: mean `61,891` vs `low`: mean `51,656` | Actual expenditure post-execution. |
| `deliverable_completion_pct` | `high`: max `95.3`, mean `84.22` vs `low`: max `100.0`, mean `95.12` | Post-execution completion percentage. |
| `quality_score_1_5` | `high`: mean `4.03` vs `low`: mean `4.57` | Final quality score awarded after delivery. |

In addition, `target_project_risk_class` (`low`/`medium`/`high`) captures **enterprise IT project risk**, not individual student project feasibility, and there is no `student_profile_id` grouping key.

### 7.2 UCI SETAP Dataset

1. **In-execution / late-milestone leakage:** All `84` predictors measure *execution activity during the semester* (logged hours, commits, instructor issues) rather than pre-project student capability or planned scope. Using late intervals (`T4, T5, T8, T9, T10, T11`) predicts end-of-semester grades using end-of-semester work logs. Only `T1` (`M1` specs) or `T2`/`T6` represent early-stage signals.
2. **Cross-interval team leakage:** Because `year`, `semesterId`, and `teamNumber` were omitted from the `11` CSVs while the same `74` teams appear across `T1`–`T11` (`T6–T11` sum `T1–T5`), concatenating multiple files breaks ProjectGuard's mandatory group-split guarantee (`StratifiedGroupKFold` on student/team ID).
3. **Sensitive attributes:** `femaleTeamMembersPercent` and `teamLeadGender` represent demographic gender attributes that should not drive student academic feasibility decisions.

---

## 8 & 9. Mapping Against ProjectGuard's ML Feature Schema

ProjectGuard's authoritative Phase 9/10 supervised schema ([dataset_validator.py](file:///E:/ProjectGuard/ml-service/app/dataset_validator.py), [dataset_preprocessor.py](file:///E:/ProjectGuard/ml-service/app/dataset_preprocessor.py)) requires **10 baseline pre-start features + `actual_outcome` + `student_profile_id`**:

| ProjectGuard Schema Column & Range | Mendeley Match | UCI SETAP Match | Compatibility Summary |
|---|---|---|---|
| `student_skill_level` (`[1.0, 4.0]` float) | **UNAVAILABLE** *(only `team_avg_experience_years`)* | **UNAVAILABLE** *(no skill quiz/proficiency data)* | **Unavailable** in both datasets |
| `skill_gap` (`[0.0, 25.0]` float) | **UNAVAILABLE** | **UNAVAILABLE** | **Unavailable** in both datasets |
| `project_complexity` (`EASY \| MEDIUM \| HARD`) | **APPROXIMATE** — `complexity` (`low/medium/high/very_high` requires lossy 4→3 mapping `high,very_high -> HARD`) | **UNAVAILABLE** | **Approximate** (Mendeley only) |
| `team_size` (`[1, 20]` int) | **APPROXIMATE / NEAR-EXACT** — `team_size` (`3–22`; `3` rows exceed `[1, 20]`) | **EXACT (type/unit)** — `teamMemberCount` (`3–7`, within `[1, 20]`, narrower student-team range) | **Exact type/unit** in SETAP (`3–7`); Mendeley needs clamping/filtering for `>20` |
| `available_hours_per_week` (`[1.0, 80.0]` float hrs/wk) | **APPROXIMATE (derived assumption)** — `planned_effort_hours / (planned_duration_months * 4.33 * team_size)` gives `17.85–49.18` enterprise hrs/dev/wk (mean full-time IT, not student hours) | **APPROXIMATE (execution-time)** — `average*TotalByWeek` logs *actual* weekly team hours spent during a milestone, not pre-start committed weekly budget | **Approximate** in both (enterprise/in-flight semantics mismatch) |
| `technology_familiarity` (`[1.0, 4.0]` float) | **UNAVAILABLE** | **UNAVAILABLE** | **Unavailable** in both datasets |
| `number_of_requirements` (`>= 0` int) | **UNAVAILABLE** *(only `requirements_volatility_pct`, `expected_change_requests`)* | **UNAVAILABLE** *(`issueCount` `0–12` counts instructor-assigned tickets, not planned requirements)* | **Unavailable** in both datasets |
| `number_of_features` (`>= 0` int) | **UNAVAILABLE** | **UNAVAILABLE** | **Unavailable** in both datasets |
| `previous_experience` (`[0.0, 50.0]` float years) | **APPROXIMATE** — `team_avg_experience_years` (`0.5–13.6` team mean IT years, not individual student years) | **UNAVAILABLE** | **Approximate** (Mendeley only) |
| `estimated_effort` (`>= 1.0` float hours) | **APPROXIMATE (scale mismatch)** — `planned_effort_hours` (`1,230–100,000` enterprise team person-hours vs ProjectGuard student scope `~30–600` hrs) | **UNAVAILABLE** *(contains only actual logged activity hours `coding+nonCoding+meeting+help`, not pre-start estimate)* | **Approximate** (Mendeley only, severe scale mismatch) |
| `actual_outcome` (`FEASIBLE \| NOT_FEASIBLE`) | **INCOMPATIBLE** — `target_project_risk_class` (`low/medium/high` 3-class enterprise IT risk) | **INCOMPATIBLE / PROXIED ONLY** — `SE Process grade` (`A/F` process teamwork grade, not student-scope project feasibility) | **Unavailable / Different target definition** |
| `student_profile_id` *(grouped split key)* | **UNAVAILABLE** *(no student/org ID)* | **UNAVAILABLE IN CSVs** *(`teamNumber`/`semesterId` stripped from CSVs; same `74` teams repeat across `T1..T11`)* | **Unavailable** in both datasets |

### Match Tally vs ProjectGuard's 10-Feature Supervised Schema

- **Exact Matches (semantics + unit + scale):** **0 / 10** across Mendeley; **1 / 10** (`teamMemberCount` -> `team_size`, narrow range `3–7`) in UCI SETAP.
- **Approximate Matches (domain/unit/granularity mismatch):** **5 / 10** in Mendeley (`complexity`, `team_size`, derived `available_hours_per_week`, `team_avg_experience_years`, `planned_effort_hours` scale mismatch); **1 / 10** in UCI SETAP (execution-time weekly hours).
- **Unavailable Core ProjectGuard Features:** **5 / 10** completely absent from Mendeley and **8 / 10** completely absent from UCI SETAP — notably **all three core student-readiness features (`student_skill_level`, `skill_gap`, `technology_familiarity`) plus `number_of_requirements` and `number_of_features` exist in neither public dataset**.

---

## Conclusion & Readiness Assessment

Neither dataset can populate ProjectGuard's existing 10-feature supervised feasibility model directly without inventing `5–8` missing core inputs or substituting incompatible target labels (`low/medium/high` IT risk or `A/F` teamwork process grade). Both datasets remain valuable for **isolated exploratory experiments or future auxiliary features** (e.g., separate risk pre-analysis or early-milestone teamwork risk signals), while ProjectGuard's primary Phase 10 model gate continues to require `>= 50` authentic verified student project records matching the 10-feature schema.
