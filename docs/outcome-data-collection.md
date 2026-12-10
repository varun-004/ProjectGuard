# ProjectGuard Outcome Data Collection & Verification Guide (Item 6.1)

**Purpose:** Define the exact schema, units, valid ranges, authenticity standards, and administrator verification requirements needed before supervised ML feasibility training can run (`>= 50` `VALIDATED` outcomes covering both `FEASIBLE` and `NOT_FEASIBLE`).

---

## 1. Supervised Dataset Schema, Units, and Valid Ranges

All 10 baseline input features must come from observed student/project records at project registration/selection time — never fabricated or filled with defaults.

| Field Name (Python / CSV) | Java Entity Field | Unit / Type | Valid Range / Allowed Values | Source & Calculation |
|---|---|---|---|---|
| `student_profile_id` | `MlDataset.studentProfile.id` | Long integer (group ID) | Existing `student_profiles.id` (`>= 1`) | Used strictly for leak-free grouped train/test splitting (`StratifiedGroupKFold`); never fed as a predictive feature. |
| `student_skill_level` | `MlDataset.studentSkillLevel` | Mean score (`1.0–4.0` scale) | `1.0` to `4.0` (`float`) | Mean proficiency across newest assessed `AssessmentResult` per skill (`BEGINNER=1.0`, `INTERMEDIATE=2.0`, `ADVANCED=3.0`, `EXPERT=4.0`) and `StudentSkill`. |
| `skill_gap` | `MlDataset.skillGap` | Gap score (points) | `0.0` to `25.0` (`float`) | Computed Phase 7 gap between required project skills and student's assessed/recorded skills. |
| `project_complexity` | `MlDataset.projectComplexity` | Enum string | `EASY`, `MEDIUM`, `HARD` | Mapped from `Project.complexityLevel`. |
| `team_size` | `MlDataset.teamSize` | Count (students) | `1` to `20` (`int`) | Committed team member count on registration (`MlProjectRegistrationRequest.teamSize`) or `StudentProfile.teamSize`. |
| `available_hours_per_week` | `MlDataset.availableHoursPerWeek` | Hours / week | `1.0` to `80.0` (`float`) | Weekly hours committed at project registration (`MlProjectRegistrationRequest.availableHoursPerWeek`). **Never** copy `StudentProfile.availableTimeWeeks`. |
| `technology_familiarity` | `MlDataset.technologyFamiliarity` | Mean score (`1.0–4.0` scale) | `1.0` to `4.0` (`float`) | Average student score across technologies required by the project. |
| `number_of_requirements` | `MlDataset.numberOfRequirements` | Count | `>= 0` (`int`) | Observed count from `Project.requirements` / project spec. |
| `number_of_features` | `MlDataset.numberOfFeatures` | Count | `>= 0` (`int`) | Observed count from registration override or project features. |
| `previous_experience` | `MlDataset.previousExperience` | Years (`float`) | `0.0` to `50.0` (`float`) | Prior practical development experience in years from registration/profile. |
| `estimated_effort` | `MlDataset.estimatedEffort` | Hours (`float`) | `>= 1.0` (`float`) | `project.estimatedWeeks (weeks) * availableHoursPerWeek (hrs/week)` (or explicit registration override). |
| `actual_outcome` | `MlDataset.actualOutcome` / `outcomeStatus` | Binary target label | `FEASIBLE` or `NOT_FEASIBLE` | Assigned **only** by an authorized administrator (`Role.ADMIN`, different user from the student) after outcome submission and verification. |

---

## 2. Student Outcome Submission Fields (`POST /api/ml-dataset/submit-outcome`)

When a project concludes or stalls, the student records observed delivery metrics (`ProjectOutcomeSubmissionRequest`):

| Field | Type / Constraint | Description |
|---|---|---|
| `projectId` | Long (required) | Persisted `Project.id` linked to the student's baseline snapshot. |
| `finalCompletionStatus` | Enum string (required) | One of `COMPLETED`, `PARTIALLY_COMPLETED`, `ABANDONED`, `FAILED`. |
| `evidence` | Text (`>= 10` chars, required) | Verifiable proof: Git repository URL/tag, deployment/demo link, or submitted project report reference. |
| `actualCompletionDate` | Date (`YYYY-MM-DD`, optional) | Actual end/delivery date. |
| `actualEffortHours` | Hours (`>= 0.1`, optional) | Logged project hours; if omitted, summed strictly from project-scoped execution `EffortLog` entries. |
| `requirementsAchieved` | Int (`>= 0`, optional) | Number of baseline requirements actually delivered. |
| `featuresCompleted` | Int (`>= 0`, optional) | Number of planned features actually completed. |
| `timelineVarianceDays` | Int (optional, can be negative) | Signed schedule slip (`+days` late, `0` on time, `-days` early). |
| `technicalDifficulties` / `resourceLimitations` / `delayReasons` | Text (optional) | Observed blockers experienced during execution. |

Submitting an outcome sets `validationStatus = SUBMITTED_FOR_VERIFICATION` (or `INCOMPLETE` if baseline features are missing) and keeps `outcomeStatus = PENDING_OUTCOME` until admin verification.

---

## 3. What Counts as an Authentic Completed-Project Outcome

A record is eligible for `VALIDATED` training status **only** if all conditions hold:
1. **Real student & real project:** Created by an actual student workflow — never synthetic QA scripts, seeded demos, or fabricated outcomes.
2. **Complete pre-execution baseline:** All 10 features were recorded in range before or independently of post-hoc grading.
3. **Substantive completion evidence:** Verifiable artifacts show what was delivered (or why the project failed/stalled).
4. **Independent evaluator approval:** Verified by an authorized `ADMIN` (`verifiedBy != student.user`), preventing student self-approval.
5. **Grouped-split suitability:** Because training splits keep all projects of a given `student_profile_id` on one side (`StratifiedGroupKFold`), both `FEASIBLE` and `NOT_FEASIBLE` outcomes should come from **diverse students (`>= 2` distinct student profiles per class)** rather than one student submitting dozens of rows.

---

## 4. Covering `FEASIBLE` and `NOT_FEASIBLE` Honestly

Supervised classification requires genuine negative examples alongside positive examples — never invert labels artificially or force balance:

- **`FEASIBLE`:** Project reached `COMPLETED` (or full core scope delivered), met core requirements/features within realistic schedule and effort bounds (`effortVariance` and delivery confirmed by faculty/evaluator review), matching the initial commitment.
- **`NOT_FEASIBLE`:** Project resulted in `FAILED`, `ABANDONED`, or severely incomplete `PARTIALLY_COMPLETED` delivery under the planned timeline/team/hours (e.g., missed core requirements, extreme overrun against baseline `estimated_effort`, or scope abandonment due to skill/tech gaps). Honest negative records make early feasibility warnings genuinely protective for future students.

---

## 5. Evidence Required for Admin Verification (`POST /api/ml-dataset/{id}/verify`)

Before approving `approved=true`, the administrator must verify:
1. **Faculty / guide confirmation:** Grade sheet, review rubric, or mentor sign-off confirming final completion status (`COMPLETED`, `PARTIALLY_COMPLETED`, `ABANDONED`, `FAILED`).
2. **Submission record:** Official department report upload, viva attendance record, or milestone audit trail in ProjectGuard.
3. **Repository / artifact link:** Working repository URL, commit/tag history, or live demo evidence consistent with `requirementsAchieved` and `featuresCompleted` (checking anomalies such as achieved > planned without an approved change request).
4. **Evaluator justification (`labelEvidence`, `>= 10` chars):** Concise summary of checked artifacts saved alongside `verifiedBy` and `verifiedAt`.

---

## 6. Blank Collection Templates

Use the blank templates (headers and field descriptions only, **0 data rows**) in:
- [outcome-collection-template.csv](file:///E:/ProjectGuard/docs/templates/outcome-collection-template.csv)
- [outcome-collection-field-descriptions.csv](file:///E:/ProjectGuard/docs/templates/outcome-collection-field-descriptions.csv)
