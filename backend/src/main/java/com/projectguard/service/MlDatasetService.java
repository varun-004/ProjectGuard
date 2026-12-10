package com.projectguard.service;

import com.projectguard.dto.mldataset.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.MlOutcomeStatus;
import com.projectguard.entity.enums.MlValidationStatus;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.ProjectComplexity;
import com.projectguard.entity.enums.Role;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class MlDatasetService {

    private static final Logger log = LoggerFactory.getLogger(MlDatasetService.class);

    private final MlDatasetRepository mlDatasetRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AssessmentResultRepository assessmentResultRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProjectMilestoneRepository milestoneRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TaskEffortLogRepository effortLogRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private MlServiceClient mlServiceClient;

    public MlDatasetService(MlDatasetRepository mlDatasetRepository,
                            StudentProfileRepository studentProfileRepository,
                            ProjectRepository projectRepository,
                            UserRepository userRepository,
                            AssessmentResultRepository assessmentResultRepository) {
        this.mlDatasetRepository = mlDatasetRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.assessmentResultRepository = assessmentResultRepository;
    }

    public void setMlServiceClient(MlServiceClient mlServiceClient) {
        this.mlServiceClient = mlServiceClient;
    }

    /**
     * Records or updates an ML dataset snapshot for a student-project combination.
     * Prevents duplicate snapshots by updating existing unverified record or maintaining idempotent record.
     */
    @Transactional
    public MlDataset recordDatasetSnapshot(StudentProfile profile,
                                           Project project,
                                           Double availableHoursPerWeek,
                                           Integer overrideTeamSize,
                                           Double overridePreviousExperience,
                                           Double overrideEstimatedEffort,
                                           Integer overrideNumberOfFeatures,
                                           String dataSource) {
        if (profile == null || project == null) {
            throw new IllegalArgumentException("StudentProfile and Project are required to capture an ML dataset record");
        }

        Optional<MlDataset> existingOpt = mlDatasetRepository.findByStudentProfileIdAndProjectId(profile.getId(), project.getId());
        MlDataset record = existingOpt.orElseGet(MlDataset::new);

        record.setStudentProfile(profile);
        record.setProject(project);

        if (dataSource != null && !dataSource.isBlank()) {
            record.setDataSource(dataSource);
        }

        // Feature 1: student_skill_level (1.0 to 4.0)
        Double skillLevel = calculateStudentSkillLevel(profile);
        record.setStudentSkillLevel(skillLevel);

        // Feature 2: skill_gap (Phase 7 scale: 0.0 to 25.0)
        Double skillGap = calculateSkillGap(profile, project);
        record.setSkillGap(skillGap);

        // Feature 3: project_complexity (EASY, MEDIUM, HARD)
        ProjectComplexity complexity = ProjectComplexity.fromString(project.getComplexityLevel());
        record.setProjectComplexity(complexity);

        // Feature 4: team_size — observed from profile or project, never default to 1 blindly
        Integer teamSize = overrideTeamSize != null && overrideTeamSize > 0
                ? overrideTeamSize
                : (profile.getTeamSize() != null && profile.getTeamSize() > 0
                        ? profile.getTeamSize()
                        : (project.getMinTeamSize() != null && project.getMinTeamSize() > 0 ? project.getMinTeamSize() : null));
        record.setTeamSize(teamSize);

        // Feature 5: available_hours_per_week — observed from explicit input or existing snapshot, never default to 15.0
        Double hoursPerWeek = availableHoursPerWeek != null && availableHoursPerWeek > 0.0
                ? round2(availableHoursPerWeek)
                : record.getAvailableHoursPerWeek();
        record.setAvailableHoursPerWeek(hoursPerWeek);

        // Feature 6: technology_familiarity (1.0 to 4.0)
        Double techFamiliarity = calculateTechnologyFamiliarity(profile, project);
        record.setTechnologyFamiliarity(techFamiliarity);

        // Feature 7: number_of_requirements (observed from project, never default to 2)
        Integer numReqs = calculateNumberOfRequirements(project);
        record.setNumberOfRequirements(numReqs);

        // Feature 8: number_of_features (observed from project, never default to 3)
        Integer numFeatures = overrideNumberOfFeatures != null && overrideNumberOfFeatures >= 0
                ? overrideNumberOfFeatures
                : calculateNumberOfFeatures(project);
        record.setNumberOfFeatures(numFeatures);

        // Feature 9: previous_experience in years (never invented)
        Double prevExp = overridePreviousExperience != null && overridePreviousExperience >= 0.0
                ? round2(overridePreviousExperience)
                : extractPreviousExperience(profile);
        record.setPreviousExperience(prevExp);

        // Feature 10: estimated_effort in hours (calculated from observed effort/hours, never fabricated)
        Double effort = overrideEstimatedEffort != null && overrideEstimatedEffort > 0.0
                ? round2(overrideEstimatedEffort)
                : calculateEstimatedEffort(project, hoursPerWeek);
        record.setEstimatedEffort(effort);

        // Ensure outcome is not automatically decided
        if (record.getId() == null || record.getOutcomeStatus() == null || record.getOutcomeStatus() == MlOutcomeStatus.PENDING_OUTCOME) {
            record.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);
            record.setActualOutcome(null);
            record.setValidationStatus(isRecordComplete(record) ? MlValidationStatus.PENDING : MlValidationStatus.INCOMPLETE);
        }

        MlDataset saved = mlDatasetRepository.save(record);
        log.info("Saved ML dataset snapshot id={} for studentProfileId={} and projectId={} (outcome={}, validationStatus={})",
                saved.getId(), profile.getId(), project.getId(), saved.getOutcomeStatus(), saved.getValidationStatus());
        return saved;
    }

    /**
     * Authenticated student registers a project candidate, providing available hours and workflow parameters.
     * Enforces strict service-level ownership: a student cannot register another student's non-catalog project.
     */
    @Transactional
    public MlDatasetRecordDto registerStudentProject(String usernameOrEmail, MlProjectRegistrationRequest request) {
        User user = userRepository.findByEmail(usernameOrEmail)
                .or(() -> userRepository.findByUsername(usernameOrEmail))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + usernameOrEmail));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Student profile not found. Please complete profile first."));

        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + request.getProjectId()));

        // Service-level data ownership verification
        boolean isCatalog = Boolean.TRUE.equals(project.getIsCatalog());
        boolean isOwner = project.getStudentProfile() != null && project.getStudentProfile().getId().equals(profile.getId());
        boolean isUnassignedCustom = project.getStudentProfile() == null && !isCatalog;

        if (!isCatalog && !isOwner && !isUnassignedCustom) {
            throw new BadRequestException("Unauthorized: You cannot register a project that belongs to another student.");
        }

        if (request.getAvailableHoursPerWeek() == null || request.getAvailableHoursPerWeek() < 1.0 || request.getAvailableHoursPerWeek() > 80.0) {
            throw new BadRequestException("available_hours_per_week must be between 1.0 and 80.0");
        }
        if (request.getTeamSize() != null && (request.getTeamSize() < 1 || request.getTeamSize() > 20)) {
            throw new BadRequestException("team_size must be between 1 and 20");
        }
        if (request.getPreviousExperience() != null && (request.getPreviousExperience() < 0.0 || request.getPreviousExperience() > 50.0)) {
            throw new BadRequestException("previous_experience must be between 0.0 and 50.0");
        }
        if (request.getEstimatedEffort() != null && request.getEstimatedEffort() < 1.0) {
            throw new BadRequestException("estimated_effort must be at least 1.0 hours");
        }
        if (request.getNumberOfFeatures() != null && request.getNumberOfFeatures() < 0) {
            throw new BadRequestException("number_of_features must be non-negative");
        }

        // Associate project with student if not already catalog or owned
        if (isUnassignedCustom) {
            project.setStudentProfile(profile);
            projectRepository.save(project);
        }

        MlDataset saved = recordDatasetSnapshot(
                profile,
                project,
                request.getAvailableHoursPerWeek(),
                request.getTeamSize(),
                request.getPreviousExperience(),
                request.getEstimatedEffort(),
                request.getNumberOfFeatures(),
                "PROJECT_REGISTRATION"
        );

        return mapToDto(saved);
    }

    /**
     * Controlled evaluator / administrator outcome verification.
     * Overload for internal calls.
     */
    @Transactional
    public MlDatasetRecordDto recordActualOutcome(Long datasetId, MlOutcomeUpdateRequest request) {
        return recordActualOutcome(datasetId, request, null);
    }

    /**
     * Controlled evaluator / administrator outcome verification.
     * Requires explicit confirmation, meaningful evidence, and safe correction process.
     */
    @Transactional
    public MlDatasetRecordDto recordActualOutcome(Long datasetId, MlOutcomeUpdateRequest request, User operator) {
        if (operator != null && operator.getRole() != Role.ADMIN) {
            throw new BadRequestException("Unauthorized: Only administrators can record verified actual project outcomes.");
        }

        MlDataset record = mlDatasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("ML dataset record not found: " + datasetId));

        if (request == null) {
            throw new BadRequestException("Outcome update request cannot be null.");
        }

        // Rule 1b: Anti-self-verification when operator is supplied
        if (operator != null && operator.getId() != null
                && record.getStudentProfile() != null && record.getStudentProfile().getUser() != null
                && operator.getId().equals(record.getStudentProfile().getUser().getId())) {
            throw new BadRequestException("Conflict of interest: You cannot verify your own project outcome.");
        }

        // Rule 1: Explicit validation confirmation required
        if (!Boolean.TRUE.equals(request.getValidationConfirmed())) {
            throw new BadRequestException("Explicit validation confirmation (validationConfirmed=true) is required before recording a verified outcome.");
        }

        // Rule 2: Meaningful label evidence required (minimum 10 characters)
        if (request.getLabelEvidence() == null || request.getLabelEvidence().trim().length() < 10) {
            throw new BadRequestException("Meaningful label evidence (at least 10 characters) is required before recording a verified outcome.");
        }

        // Rule 3: Valid outcome
        if (request.getActualOutcome() == null || request.getActualOutcome().isBlank()) {
            throw new BadRequestException("Actual outcome is required (FEASIBLE or NOT_FEASIBLE).");
        }
        String outcome = request.getActualOutcome().trim().toUpperCase();
        if (!"FEASIBLE".equals(outcome) && !"NOT_FEASIBLE".equals(outcome)) {
            throw new BadRequestException("Actual outcome must be FEASIBLE or NOT_FEASIBLE");
        }

        // Rule 4: Safe correction process — do not overwrite a previously verified outcome silently
        if (record.getOutcomeStatus() != MlOutcomeStatus.PENDING_OUTCOME && record.getActualOutcome() != null) {
            if (!Boolean.TRUE.equals(request.getAllowCorrection())) {
                throw new BadRequestException("Record id=" + datasetId + " already has a verified outcome ('" +
                        record.getActualOutcome() + "'). Set allowCorrection=true and provide explanation to update it.");
            }
            String audit = "[AUDIT: Outcome corrected from " + record.getActualOutcome() + " to " + outcome +
                    " by " + (operator != null ? operator.getUsername() : "ADMIN") + " at " + LocalDateTime.now() + "]";
            String notes = request.getLabelNotes() != null ? request.getLabelNotes().trim() : "";
            record.setLabelNotes(notes.isBlank() ? audit : audit + " " + notes);
        } else {
            record.setLabelNotes(request.getLabelNotes());
        }

        if (!isRecordComplete(record)) {
            throw new BadRequestException("Cannot record verified outcome because baseline dataset features are incomplete: "
                    + String.join("; ", validateFeatureCompleteness(record)));
        }

        record.setActualOutcome(outcome);
        record.setOutcomeStatus(MlOutcomeStatus.valueOf(outcome));
        record.setLabelEvidence(request.getLabelEvidence().trim());
        record.setValidationStatus(MlValidationStatus.VALIDATED);

        MlDataset updated = mlDatasetRepository.save(record);
        log.info("Recorded verified outcome '{}' for ML dataset record id={} (validationStatus={})",
                outcome, updated.getId(), updated.getValidationStatus());
        return mapToDto(updated);
    }

    // ─── Phase 12 Outcome Submission & Verification Workflow ─────────────────

    @Transactional
    public MlDatasetRecordDto submitProjectOutcome(String userEmailOrName, ProjectOutcomeSubmissionRequest request) {
        if (request == null) {
            throw new BadRequestException("Outcome submission request cannot be null.");
        }
        User user = userRepository.findByEmail(userEmailOrName)
                .or(() -> userRepository.findByUsername(userEmailOrName))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmailOrName));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Student profile not found for user: " + user.getUsername()));

        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + request.getProjectId()));

        // Validate completion status and outcome counts before mutating snapshot
        if (request.getFinalCompletionStatus() == null || request.getFinalCompletionStatus().isBlank()) {
            throw new BadRequestException("Final completion status is required (COMPLETED, PARTIALLY_COMPLETED, ABANDONED, or FAILED).");
        }
        String normalizedCompletionStatus = request.getFinalCompletionStatus().trim().toUpperCase();
        if (!Set.of("COMPLETED", "PARTIALLY_COMPLETED", "ABANDONED", "FAILED").contains(normalizedCompletionStatus)) {
            throw new BadRequestException("Invalid finalCompletionStatus '" + request.getFinalCompletionStatus()
                    + "'. Allowed values: COMPLETED, PARTIALLY_COMPLETED, ABANDONED, FAILED.");
        }
        if (request.getRequirementsAchieved() != null && request.getRequirementsAchieved() < 0) {
            throw new BadRequestException("requirementsAchieved cannot be negative.");
        }
        if (request.getFeaturesCompleted() != null && request.getFeaturesCompleted() < 0) {
            throw new BadRequestException("featuresCompleted cannot be negative.");
        }
        if (request.getActualEffortHours() != null && request.getActualEffortHours() <= 0.0) {
            throw new BadRequestException("actualEffortHours must be positive when provided.");
        }

        // Snapshot preservation: look up or create original snapshot preserving initial 10 features
        Optional<MlDataset> existingOpt = mlDatasetRepository.findByStudentProfileIdAndProjectId(profile.getId(), project.getId());
        MlDataset record = existingOpt.orElseGet(() -> recordDatasetSnapshot(
                profile,
                project,
                null,
                profile.getTeamSize(),
                null,
                null,
                null,
                "STUDENT_OUTCOME_SUBMISSION"
        ));

        // Prevent overriding already VALIDATED outcomes without admin correction
        if (record.getValidationStatus() == MlValidationStatus.VALIDATED) {
            throw new BadRequestException("Outcome for project '" + project.getTitle() + "' has already been verified and validated by an administrator.");
        }

        // Derive actual effort strictly from project-scoped Phase 11 effort logs if not provided
        Double actualEffort = request.getActualEffortHours();
        if (actualEffort == null && effortLogRepository != null) {
            Double sumHours = effortLogRepository.sumHoursSpentByProjectIdAndStudentProfileId(project.getId(), profile.getId());
            if (sumHours != null && sumHours > 0.0) {
                actualEffort = round1(sumHours);
            }
        }

        record.setActualCompletionDate(request.getActualCompletionDate() != null ? request.getActualCompletionDate() : LocalDate.now());
        record.setActualEffortHours(actualEffort);
        record.setRequirementsAchieved(request.getRequirementsAchieved());
        record.setFeaturesCompleted(request.getFeaturesCompleted());
        record.setTimelineVarianceDays(request.getTimelineVarianceDays());
        record.setTechnicalDifficulties(request.getTechnicalDifficulties());
        record.setResourceLimitations(request.getResourceLimitations());
        record.setDelayReasons(request.getDelayReasons());
        record.setFinalCompletionStatus(normalizedCompletionStatus);
        record.setLabelEvidence(request.getEvidence() != null ? request.getEvidence().trim() : null);
        record.setLabelNotes(request.getSubmissionNotes());
        record.setSubmittedAt(LocalDateTime.now());
        record.setValidationStatus(isRecordComplete(record) ? MlValidationStatus.SUBMITTED_FOR_VERIFICATION : MlValidationStatus.INCOMPLETE);
        record.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);
        record.setRejectionReason(null);

        MlDataset saved = mlDatasetRepository.save(record);
        log.info("Student '{}' submitted project outcome for datasetId={}, projectId={}",
                user.getUsername(), saved.getId(), project.getId());
        return mapToDto(saved);
    }

    @Transactional
    public MlDatasetRecordDto verifyProjectOutcome(Long datasetId, OutcomeVerificationRequest request, User verifier) {
        if (verifier == null || verifier.getRole() != Role.ADMIN) {
            throw new BadRequestException("Unauthorized: Only administrators or authorized evaluators can verify project outcomes.");
        }
        if (request == null) {
            throw new BadRequestException("Verification request cannot be null.");
        }

        MlDataset record = mlDatasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("ML dataset record not found: " + datasetId));

        // Security check: Student cannot verify their own outcome
        if (record.getStudentProfile() != null && record.getStudentProfile().getUser() != null) {
            if (verifier.getId().equals(record.getStudentProfile().getUser().getId())) {
                throw new BadRequestException("Conflict of interest: You cannot verify your own submitted project outcome.");
            }
        }

        if (Boolean.TRUE.equals(request.getApproved())) {
            if (request.getOutcome() == null || request.getOutcome().isBlank()) {
                throw new BadRequestException("Outcome class (FEASIBLE or NOT_FEASIBLE) is required when approving an outcome.");
            }
            String outcome = request.getOutcome().trim().toUpperCase();
            if (!"FEASIBLE".equals(outcome) && !"NOT_FEASIBLE".equals(outcome)) {
                throw new BadRequestException("Outcome must be FEASIBLE or NOT_FEASIBLE");
            }
            if (request.getLabelEvidence() == null || request.getLabelEvidence().trim().length() < 10) {
                throw new BadRequestException("Verification evaluation evidence (at least 10 characters) is required.");
            }

            // Safe correction handling
            if (record.getValidationStatus() == MlValidationStatus.VALIDATED && !Boolean.TRUE.equals(request.getAllowCorrection())) {
                throw new BadRequestException("Record already has a verified outcome. Set allowCorrection=true to update it.");
            }

            if (!isRecordComplete(record)) {
                throw new BadRequestException("Cannot approve outcome because baseline dataset features are incomplete: "
                        + String.join("; ", validateFeatureCompleteness(record)));
            }

            record.setActualOutcome(outcome);
            record.setOutcomeStatus(MlOutcomeStatus.valueOf(outcome));
            record.setValidationStatus(MlValidationStatus.VALIDATED);
            record.setLabelEvidence(request.getLabelEvidence().trim());
            record.setVerificationNotes(request.getVerificationNotes());
            record.setVerifiedAt(LocalDateTime.now());
            record.setVerifiedBy(verifier);
            record.setRejectionReason(null);
        } else {
            if (request.getRejectionReason() == null || request.getRejectionReason().trim().length() < 5) {
                throw new BadRequestException("Rejection reason (at least 5 characters) is required when rejecting an outcome.");
            }
            record.setValidationStatus(MlValidationStatus.REJECTED);
            record.setRejectionReason(request.getRejectionReason().trim());
            record.setVerificationNotes(request.getVerificationNotes());
            record.setVerifiedAt(LocalDateTime.now());
            record.setVerifiedBy(verifier);
        }

        MlDataset saved = mlDatasetRepository.save(record);
        log.info("Verifier '{}' updated outcome for datasetId={}, validationStatus={}, outcome={}",
                verifier.getUsername(), saved.getId(), saved.getValidationStatus(), saved.getActualOutcome());
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public OutcomeEvaluationCriteriaDto getOutcomeEvaluationAssistance(Long datasetId) {
        MlDataset record = mlDatasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("ML dataset record not found: " + datasetId));

        OutcomeEvaluationCriteriaDto dto = new OutcomeEvaluationCriteriaDto();
        dto.setDatasetId(record.getId());
        if (record.getProject() != null) {
            dto.setProjectId(record.getProject().getId());
            dto.setProjectTitle(record.getProject().getTitle());
        }
        if (record.getStudentProfile() != null) {
            dto.setStudentProfileId(record.getStudentProfile().getId());
            if (record.getStudentProfile().getUser() != null) {
                dto.setStudentName(record.getStudentProfile().getUser().getUsername());
            }
        }

        dto.setInitialRequirements(record.getNumberOfRequirements());
        dto.setInitialFeatures(record.getNumberOfFeatures());
        dto.setInitialEstimatedEffort(record.getEstimatedEffort());

        dto.setActualRequirementsAchieved(record.getRequirementsAchieved());
        dto.setActualFeaturesCompleted(record.getFeaturesCompleted());
        dto.setActualEffortHours(record.getActualEffortHours());
        dto.setTimelineVarianceDays(record.getTimelineVarianceDays());
        dto.setFinalCompletionStatus(record.getFinalCompletionStatus());
        dto.setEvidence(record.getLabelEvidence());

        // Objective calculations
        double reqRate = 0.0;
        if (record.getNumberOfRequirements() != null && record.getNumberOfRequirements() > 0 && record.getRequirementsAchieved() != null) {
            reqRate = Math.min(100.0, round1((record.getRequirementsAchieved().doubleValue() / record.getNumberOfRequirements().doubleValue()) * 100.0));
        }
        dto.setRequirementsCompletionRate(reqRate);

        double featRate = 0.0;
        if (record.getNumberOfFeatures() != null && record.getNumberOfFeatures() > 0 && record.getFeaturesCompleted() != null) {
            featRate = Math.min(100.0, round1((record.getFeaturesCompleted().doubleValue() / record.getNumberOfFeatures().doubleValue()) * 100.0));
        }
        dto.setFeaturesCompletionRate(featRate);

        Double effortRatio = null;
        if (record.getEstimatedEffort() != null && record.getEstimatedEffort() > 0 && record.getActualEffortHours() != null) {
            effortRatio = round2(record.getActualEffortHours() / record.getEstimatedEffort());
        }
        dto.setEffortVarianceRatio(effortRatio);

        // Checklist items (5 structured criteria)
        List<Map<String, Object>> checklist = new ArrayList<>();
        boolean isCompletedStatus = "COMPLETED".equalsIgnoreCase(record.getFinalCompletionStatus());
        boolean reqPass = reqRate >= 75.0 || (isCompletedStatus && reqRate >= 60.0);
        boolean featPass = record.getNumberOfFeatures() == null || record.getNumberOfFeatures() == 0
                || featRate >= 75.0 || (isCompletedStatus && featRate >= 60.0);
        boolean deliveryPass = reqPass && featPass;
        checklist.add(Map.of(
                "criterion", "Requirements & Features Completion (>= 75% or completed with >= 60%)",
                "passed", deliveryPass,
                "detail", reqRate + "% requirements, " + featRate + "% features achieved"
        ));

        boolean timePass = record.getTimelineVarianceDays() != null && record.getTimelineVarianceDays() <= 14;
        checklist.add(Map.of(
                "criterion", "Timeline Adherence (variance <= 14 days)",
                "passed", timePass,
                "detail", record.getTimelineVarianceDays() != null ? record.getTimelineVarianceDays() + " days variance" : "Timeline variance not recorded"
        ));

        boolean effortPass = effortRatio != null && effortRatio <= 2.0;
        checklist.add(Map.of(
                "criterion", "Effort Expenditure within reasonable boundary (<= 2.0x estimated)",
                "passed", effortPass,
                "detail", effortRatio != null ? effortRatio + "x of estimated effort" : "Actual effort hours not recorded"
        ));

        boolean evidencePass = record.getLabelEvidence() != null && record.getLabelEvidence().trim().length() >= 10;
        checklist.add(Map.of("criterion", "Acceptance & Quality Evidence Present", "passed", evidencePass, "detail", evidencePass ? "Evidence supplied" : "Missing meaningful evidence"));

        boolean statusPass = isCompletedStatus;
        checklist.add(Map.of("criterion", "Completed Delivery Status", "passed", statusPass, "detail", String.valueOf(record.getFinalCompletionStatus())));

        dto.setCriteriaChecklist(checklist);

        boolean scopeExceededNote = (record.getNumberOfRequirements() != null && record.getRequirementsAchieved() != null
                && record.getRequirementsAchieved() > record.getNumberOfRequirements())
                || (record.getNumberOfFeatures() != null && record.getFeaturesCompleted() != null
                && record.getFeaturesCompleted() > record.getNumberOfFeatures());
        String scopeSuffix = scopeExceededNote
                ? " Note: reported achieved deliverables exceed initial baseline counts (verify approved scope changes)."
                : "";

        // Recommendation
        if (deliveryPass && timePass && effortPass && evidencePass && statusPass) {
            dto.setSuggestedOutcome("FEASIBLE");
            dto.setPolicyRationale("Project meets objective completion standards: requirements achieved (" + reqRate + "%), features completed (" + featRate + "%), acceptable timeline variance, manageable effort expenditure, and valid delivery evidence." + scopeSuffix);
        } else {
            dto.setSuggestedOutcome("NOT_FEASIBLE");
            List<String> shortcomings = new ArrayList<>();
            if (!reqPass) shortcomings.add("low requirements completion (" + reqRate + "%)");
            if (!featPass) shortcomings.add("low features completion (" + featRate + "%)");
            if (!timePass) shortcomings.add(record.getTimelineVarianceDays() != null ? "excessive timeline delay (" + record.getTimelineVarianceDays() + " days)" : "missing timeline variance");
            if (!effortPass) shortcomings.add(effortRatio != null ? "extreme effort overrun (" + effortRatio + "x estimated)" : "missing actual effort hours");
            if (!evidencePass) shortcomings.add("insufficient validation evidence");
            if (!statusPass) shortcomings.add("delivery status is " + record.getFinalCompletionStatus());
            dto.setPolicyRationale("Objective evaluation indicates potential non-feasibility due to: " + String.join(", ", shortcomings) + ". Verifier should inspect qualitative factors before finalizing determination." + scopeSuffix);
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public List<MlDatasetRecordDto> getMyOutcomeSubmissions(String userEmailOrName) {
        User user = userRepository.findByEmail(userEmailOrName)
                .or(() -> userRepository.findByUsername(userEmailOrName))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmailOrName));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElse(null);
        if (profile == null) {
            return Collections.emptyList();
        }

        return mlDatasetRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<MlDatasetRecordDto> getPendingVerifications(Pageable pageable) {
        return mlDatasetRepository.findByValidationStatus(MlValidationStatus.SUBMITTED_FOR_VERIFICATION, pageable)
                .map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public DatasetQualityGovernanceDto getDatasetQualityGovernance() {
        List<MlDataset> all = mlDatasetRepository.findAll();
        DatasetQualityGovernanceDto dto = new DatasetQualityGovernanceDto();
        dto.setTotalRecords(all.size());

        long pending = 0;
        long submitted = 0;
        long validated = 0;
        long rejected = 0;
        long incomplete = 0;

        long feasible = 0;
        long notFeasible = 0;
        long pendingOutcome = 0;
        long validatedFeasible = 0;
        long validatedNotFeasible = 0;
        long validatedTrainingReady = 0;

        Map<String, Long> branchMap = new LinkedHashMap<>();
        Map<String, Long> domainMap = new LinkedHashMap<>();
        Map<String, Long> complexityMap = new LinkedHashMap<>();
        Map<String, Long> outcomeMap = new LinkedHashMap<>();
        Map<String, Long> monthlyGrowthMap = new LinkedHashMap<>();

        Set<String> studentProjectKeys = new HashSet<>();
        long duplicates = 0;
        long missingFeatures = 0;
        long outOfRange = 0;

        for (MlDataset d : all) {
            // Validation status
            if (d.getValidationStatus() == MlValidationStatus.SUBMITTED_FOR_VERIFICATION) {
                submitted++;
            } else if (d.getValidationStatus() == MlValidationStatus.VALIDATED) {
                validated++;
            } else if (d.getValidationStatus() == MlValidationStatus.REJECTED) {
                rejected++;
            } else if (d.getValidationStatus() == MlValidationStatus.INCOMPLETE) {
                incomplete++;
            } else {
                pending++;
            }

            // Outcome status (count overall outcome distribution separately from verified training eligibility)
            boolean isValidatedAndComplete = d.getValidationStatus() == MlValidationStatus.VALIDATED
                    && validateRecordFields(d).isEmpty();
            if (d.getOutcomeStatus() == MlOutcomeStatus.FEASIBLE) {
                feasible++;
                if (isValidatedAndComplete) {
                    validatedFeasible++;
                    validatedTrainingReady++;
                }
            } else if (d.getOutcomeStatus() == MlOutcomeStatus.NOT_FEASIBLE) {
                notFeasible++;
                if (isValidatedAndComplete) {
                    validatedNotFeasible++;
                    validatedTrainingReady++;
                }
            } else {
                pendingOutcome++;
            }

            // Outcome Map
            String outcomeKey = d.getOutcomeStatus() != null ? d.getOutcomeStatus().name() : "PENDING_OUTCOME";
            outcomeMap.put(outcomeKey, outcomeMap.getOrDefault(outcomeKey, 0L) + 1);

            // Complexity Map
            String compKey = d.getProjectComplexity() != null ? d.getProjectComplexity().name() : "UNKNOWN";
            complexityMap.put(compKey, complexityMap.getOrDefault(compKey, 0L) + 1);

            // Branch Map
            String branchName = (d.getStudentProfile() != null && d.getStudentProfile().getBranch() != null)
                    ? d.getStudentProfile().getBranch().getName()
                    : "Unassigned";
            branchMap.put(branchName, branchMap.getOrDefault(branchName, 0L) + 1);

            // Domain Map
            String domainName = (d.getProject() != null && d.getProject().getDomain() != null)
                    ? d.getProject().getDomain().getName()
                    : (d.getStudentProfile() != null && d.getStudentProfile().getDomain() != null
                            ? d.getStudentProfile().getDomain().getName()
                            : "General Engineering");
            domainMap.put(domainName, domainMap.getOrDefault(domainName, 0L) + 1);

            // Growth by Month (YYYY-MM)
            if (d.getCreatedAt() != null) {
                String monthKey = d.getCreatedAt().getYear() + "-" + String.format("%02d", d.getCreatedAt().getMonthValue());
                monthlyGrowthMap.put(monthKey, monthlyGrowthMap.getOrDefault(monthKey, 0L) + 1);
            }

            // Duplicate & quality check
            String spKey = (d.getStudentProfile() != null ? d.getStudentProfile().getId() : "null") + "_" +
                    (d.getProject() != null ? d.getProject().getId() : "null");
            if (!studentProjectKeys.add(spKey)) {
                duplicates++;
            }

            List<String> errors = validateRecordFields(d);
            if (!errors.isEmpty()) {
                for (String err : errors) {
                    if (err.contains("missing")) missingFeatures++;
                    if (err.contains("outside") || err.contains("negative")) outOfRange++;
                }
            }
        }

        dto.setPendingRecords(pending);
        dto.setSubmittedRecords(submitted);
        dto.setValidatedRecords(validated);
        dto.setRejectedRecords(rejected);
        dto.setIncompleteRecords(incomplete);

        dto.setFeasibleCount(feasible);
        dto.setNotFeasibleCount(notFeasible);
        dto.setPendingOutcomeCount(pendingOutcome);

        dto.setBranchDistribution(branchMap);
        dto.setDomainDistribution(domainMap);
        dto.setComplexityDistribution(complexityMap);
        dto.setOutcomeDistribution(outcomeMap);

        List<Map<String, Object>> growthList = new ArrayList<>();
        monthlyGrowthMap.forEach((period, count) -> growthList.add(Map.of("period", period, "count", count)));
        dto.setGrowthTimeline(growthList);

        dto.setDuplicateCount(duplicates);
        dto.setMissingFeaturesCount(missingFeatures);
        dto.setOutOfRangeCount(outOfRange);

        List<String> issues = new ArrayList<>();
        if (duplicates > 0) issues.add(duplicates + " duplicate snapshot records detected");
        if (missingFeatures > 0) issues.add(missingFeatures + " feature fields missing across records");
        if (outOfRange > 0) issues.add(outOfRange + " values out of expected bounds");
        dto.setQualityIssues(issues);

        // Training readiness gate evaluation (minimum 50 validated complete records and both classes)
        int requiredRecords = 50;
        int needed = Math.max(0, requiredRecords - (int) validated);
        boolean bothClasses = validatedFeasible > 0 && validatedNotFeasible > 0;
        boolean eligible = validatedTrainingReady >= requiredRecords && bothClasses;

        dto.setTrainingEligible(eligible);
        dto.setRequiredValidatedCount(requiredRecords);
        dto.setRecordsNeededForTraining(needed);
        dto.setBothClassesPresent(bothClasses);

        double balanceRatio = (validatedFeasible + validatedNotFeasible > 0)
                ? round2((double) Math.min(validatedFeasible, validatedNotFeasible) / (double) Math.max(validatedFeasible, validatedNotFeasible > 0 ? validatedNotFeasible : 1))
                : 0.0;
        dto.setClassImbalanceRatio(balanceRatio);

        List<String> missingReqs = new ArrayList<>();
        if (validatedTrainingReady < requiredRecords) {
            missingReqs.add("Insufficient authentic verified records: " + validatedTrainingReady + " / " + requiredRecords + " (" + needed + " more needed)");
        }
        if (validatedFeasible == 0) {
            missingReqs.add("Missing verified FEASIBLE outcome records (0 present)");
        }
        if (validatedNotFeasible == 0) {
            missingReqs.add("Missing verified NOT_FEASIBLE outcome records (0 present)");
        }
        dto.setMissingReadinessRequirements(missingReqs);

        if (eligible) {
            dto.setReadinessMessage("✅ Training Ready: Dataset satisfies all readiness gates (" + validated + " validated records with balanced classes).");
        } else {
            dto.setReadinessMessage("🔒 Training Blocked: " + String.join("; ", missingReqs) + ".");
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public MlDatasetStatisticsDto getStatistics() {
        List<MlDataset> all = mlDatasetRepository.findAll();
        MlDatasetStatisticsDto stats = new MlDatasetStatisticsDto();
        stats.setTotalRecords(all.size());

        long complete = 0;
        long incomplete = 0;
        long pending = 0;
        long feasible = 0;
        long notFeasible = 0;
        long trainingReady = 0;

        Set<String> studentProjectKeys = new HashSet<>();
        long duplicates = 0;

        for (MlDataset d : all) {
            String key = (d.getStudentProfile() != null ? d.getStudentProfile().getId() : "null") + "_" +
                    (d.getProject() != null ? d.getProject().getId() : "null");
            if (!studentProjectKeys.add(key)) {
                duplicates++;
            }

            if (isRecordComplete(d)) {
                complete++;
            } else {
                incomplete++;
            }

            boolean isVerifiedReady = d.getValidationStatus() == MlValidationStatus.VALIDATED
                    && validateRecordFields(d).isEmpty();
            if (d.getOutcomeStatus() == MlOutcomeStatus.PENDING_OUTCOME || d.getValidationStatus() != MlValidationStatus.VALIDATED) {
                pending++;
            } else if (d.getOutcomeStatus() == MlOutcomeStatus.FEASIBLE) {
                feasible++;
                if (isVerifiedReady) {
                    trainingReady++;
                }
            } else if (d.getOutcomeStatus() == MlOutcomeStatus.NOT_FEASIBLE) {
                notFeasible++;
                if (isVerifiedReady) {
                    trainingReady++;
                }
            }
        }

        stats.setCompleteRecords(complete);
        stats.setIncompleteRecords(incomplete);
        stats.setRejectedRecords(all.stream().filter(d -> d.getValidationStatus() == MlValidationStatus.REJECTED).count());
        stats.setPendingOutcomeRecords(pending);
        stats.setVerifiedFeasibleRecords(feasible);
        stats.setVerifiedNotFeasibleRecords(notFeasible);
        stats.setTrainingReadyRecords(trainingReady);
        stats.setDuplicateRecords(duplicates);

        return stats;
    }

    @Transactional(readOnly = true)
    public Page<MlDatasetRecordDto> getRecords(Pageable pageable, MlOutcomeStatus outcomeStatus, Long studentProfileId) {
        Page<MlDataset> page;
        if (studentProfileId != null) {
            page = mlDatasetRepository.findByStudentProfileId(studentProfileId, pageable);
        } else if (outcomeStatus != null) {
            page = mlDatasetRepository.findByOutcomeStatus(outcomeStatus, pageable);
        } else {
            page = mlDatasetRepository.findAll(pageable);
        }
        return page.map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public Page<MlDatasetRecordDto> getPendingOutcomes(Pageable pageable) {
        return mlDatasetRepository.findByOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME, pageable)
                .map(this::mapToDto);
    }

    /**
     * Dedicated Step 6 dataset preparation and validation routine.
     * Enforces strict training eligibility rules:
     * - All 10 input features present and valid.
     * - Actual outcome is FEASIBLE or NOT_FEASIBLE.
     * - Meaningful label evidence present.
     * - Non-duplicate student-project snapshot.
     */
    @Transactional
    public MlDatasetPrepareSummaryDto prepareAndValidateDataset() {
        List<MlDataset> all = mlDatasetRepository.findAll();
        MlDatasetPrepareSummaryDto summary = new MlDatasetPrepareSummaryDto();
        summary.setTotalDatabaseRecords(all.size());

        List<MlDatasetPrepareSummaryDto.ExcludedRecordDetail> details = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        long complete = 0;
        long incomplete = 0;
        long eligible = 0;
        long excluded = 0;
        long rejected = 0;
        long pending = 0;
        long feasible = 0;
        long notFeasible = 0;
        long duplicates = 0;

        for (MlDataset rec : all) {
            Long sid = rec.getStudentProfile() != null ? rec.getStudentProfile().getId() : null;
            Long pid = rec.getProject() != null ? rec.getProject().getId() : null;
            String key = sid + "_" + pid;

            boolean isDup = !seenKeys.add(key);
            if (isDup) {
                duplicates++;
            }

            if (isRecordComplete(rec)) {
                complete++;
            } else {
                incomplete++;
            }

            if (rec.getOutcomeStatus() == MlOutcomeStatus.PENDING_OUTCOME) {
                pending++;
                excluded++;
                if (rec.getValidationStatus() != MlValidationStatus.SUBMITTED_FOR_VERIFICATION) {
                    if (isRecordComplete(rec)) {
                        rec.setValidationStatus(MlValidationStatus.PENDING);
                    } else {
                        rec.setValidationStatus(MlValidationStatus.INCOMPLETE);
                    }
                }
                details.add(new MlDatasetPrepareSummaryDto.ExcludedRecordDetail(
                        rec.getId(), sid, pid, "Pending outcome: not yet verified by evaluator (excluded from supervised training)"
                ));
                continue;
            }

            if (rec.getOutcomeStatus() == MlOutcomeStatus.FEASIBLE) feasible++;
            if (rec.getOutcomeStatus() == MlOutcomeStatus.NOT_FEASIBLE) notFeasible++;

            List<String> errors = validateRecordFields(rec);
            if (isDup) {
                errors.add("Duplicate student-project snapshot");
            }
            if (rec.getLabelEvidence() == null || rec.getLabelEvidence().trim().length() < 10) {
                errors.add("Meaningful label evidence is missing or too short");
            }

            if (!errors.isEmpty()) {
                excluded++;
                rejected++;
                rec.setValidationStatus(isRecordComplete(rec) ? MlValidationStatus.REJECTED : MlValidationStatus.INCOMPLETE);
                details.add(new MlDatasetPrepareSummaryDto.ExcludedRecordDetail(
                        rec.getId(), sid, pid, String.join("; ", errors)
                ));
            } else {
                eligible++;
                rec.setValidationStatus(MlValidationStatus.VALIDATED);
            }
        }

        mlDatasetRepository.saveAll(all);

        summary.setCompleteRecords(complete);
        summary.setIncompleteRecords(incomplete);
        summary.setEligibleRecords(eligible);
        summary.setExcludedRecords(excluded);
        summary.setRejectedRecords(rejected);
        summary.setPendingOutcomeRecords(pending);
        summary.setVerifiedFeasibleRecords(feasible);
        summary.setVerifiedNotFeasibleRecords(notFeasible);
        summary.setDuplicateRecords(duplicates);
        summary.setExclusionDetails(details);

        return summary;
    }

    /**
     * Step 8 CSV Export: exports only complete, validated records with verified actual outcomes.
     * Strictly requires validationStatus == VALIDATED and valid evidence.
     */
    @Transactional(readOnly = true)
    public void exportCleanedTrainingCsv(Writer writer) {
        PrintWriter pw = new PrintWriter(writer);
        // Step 2 exact column names
        pw.println("student_skill_level,skill_gap,project_complexity,team_size,available_hours_per_week,technology_familiarity,number_of_requirements,number_of_features,previous_experience,estimated_effort,actual_outcome");

        List<MlDataset> all = mlDatasetRepository.findAll();
        for (MlDataset rec : all) {
            // Rule: strictly require validationStatus == VALIDATED
            if (rec.getValidationStatus() != MlValidationStatus.VALIDATED) {
                continue;
            }
            if (rec.getOutcomeStatus() == MlOutcomeStatus.PENDING_OUTCOME) {
                continue; // Do not export pending outcomes
            }
            if (rec.getActualOutcome() == null || (!"FEASIBLE".equalsIgnoreCase(rec.getActualOutcome()) && !"NOT_FEASIBLE".equalsIgnoreCase(rec.getActualOutcome()))) {
                continue;
            }
            if (rec.getLabelEvidence() == null || rec.getLabelEvidence().trim().isBlank()) {
                continue; // Require valid evidence
            }
            List<String> errors = validateRecordFields(rec);
            if (!errors.isEmpty()) {
                continue; // Skip invalid records
            }

            pw.printf(Locale.US, "%.2f,%.2f,%s,%d,%.1f,%.2f,%d,%d,%.2f,%.1f,%s%n",
                    rec.getStudentSkillLevel(),
                    rec.getSkillGap(),
                    rec.getProjectComplexity().name(),
                    rec.getTeamSize(),
                    rec.getAvailableHoursPerWeek(),
                    rec.getTechnologyFamiliarity(),
                    rec.getNumberOfRequirements(),
                    rec.getNumberOfFeatures(),
                    rec.getPreviousExperience(),
                    rec.getEstimatedEffort(),
                    rec.getActualOutcome().toUpperCase()
            );
        }
        pw.flush();
    }

    /**
     * Retrieves all verified, validated records eligible for ML training.
     */
    @Transactional(readOnly = true)
    public List<MlDatasetRecordDto> getTrainingReadyRecords() {
        return mlDatasetRepository.findAll().stream()
                .filter(r -> r.getValidationStatus() == MlValidationStatus.VALIDATED)
                .filter(r -> r.getOutcomeStatus() != MlOutcomeStatus.PENDING_OUTCOME)
                .filter(r -> "FEASIBLE".equalsIgnoreCase(r.getActualOutcome()) || "NOT_FEASIBLE".equalsIgnoreCase(r.getActualOutcome()))
                .filter(r -> validateRecordFields(r).isEmpty())
                .map(this::mapToDto)
                .toList();
    }

    /**
     * Authoritative flow:
     * MySQL -> Spring Boot prepare & validate -> Export training-ready records -> Python ML Service pipeline -> 80/20 train/test CSVs.
     */
    @Transactional
    public Map<String, Object> triggerMlServicePipeline() {
        // Step 1: Run full validation and preparation on MySQL records
        MlDatasetPrepareSummaryDto prepSummary = prepareAndValidateDataset();

        // Step 2: Fetch only training-ready records
        List<MlDataset> all = mlDatasetRepository.findAll();
        List<MlDatasetRecordDto> trainingReadyRecords = all.stream()
                .filter(r -> r.getValidationStatus() == MlValidationStatus.VALIDATED)
                .filter(r -> r.getOutcomeStatus() != MlOutcomeStatus.PENDING_OUTCOME)
                .filter(r -> "FEASIBLE".equalsIgnoreCase(r.getActualOutcome()) || "NOT_FEASIBLE".equalsIgnoreCase(r.getActualOutcome()))
                .filter(r -> validateRecordFields(r).isEmpty())
                .map(this::mapToDto)
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("databasePreparationSummary", prepSummary);
        response.put("trainingReadyRecordsCount", trainingReadyRecords.size());

        // Step 3: Call Python ML Service
        if (mlServiceClient != null) {
            Map<String, Object> pyResult = mlServiceClient.triggerPipeline(trainingReadyRecords, 0.20, 42, true);
            response.put("mlServicePipeline", pyResult);
        } else {
            Map<String, Object> offline = new LinkedHashMap<>();
            offline.put("status", "UNCONFIGURED");
            offline.put("message", "MlServiceClient is not configured on Spring Boot backend.");
            response.put("mlServicePipeline", offline);
        }

        return response;
    }

    /**
     * Step 9 Split statistics and readiness report.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getSplitReport() {
        List<MlDataset> all = mlDatasetRepository.findAll();
        List<MlDataset> trainingReady = all.stream()
                .filter(r -> r.getValidationStatus() == MlValidationStatus.VALIDATED)
                .filter(r -> r.getOutcomeStatus() != MlOutcomeStatus.PENDING_OUTCOME)
                .filter(r -> "FEASIBLE".equalsIgnoreCase(r.getActualOutcome()) || "NOT_FEASIBLE".equalsIgnoreCase(r.getActualOutcome()))
                .filter(r -> validateRecordFields(r).isEmpty())
                .toList();

        long feasibleCount = trainingReady.stream().filter(r -> "FEASIBLE".equalsIgnoreCase(r.getActualOutcome())).count();
        long notFeasibleCount = trainingReady.stream().filter(r -> "NOT_FEASIBLE".equalsIgnoreCase(r.getActualOutcome())).count();
        int total = trainingReady.size();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalTrainingReadyRecords", total);
        report.put("feasibleCount", feasibleCount);
        report.put("notFeasibleCount", notFeasibleCount);
        report.put("trainRatio", 0.80);
        report.put("testRatio", 0.20);
        report.put("randomSeed", 42);

        boolean ready = total >= 50 && feasibleCount >= 2 && notFeasibleCount >= 2;
        report.put("isReadyForTraining", ready);
        if (ready) {
            int trainSize = (int) Math.round(total * 0.80);
            int testSize = total - trainSize;
            report.put("estimatedTrainSize", trainSize);
            report.put("estimatedTestSize", testSize);
            report.put("message", "Dataset has verified outcomes ready for stratified 80/20 train/test split in Phase 10.");
        } else {
            report.put("estimatedTrainSize", 0);
            report.put("estimatedTestSize", 0);
            report.put("message", "Dataset contains insufficient verified real outcome labels (" + total + " verified records). " +
                    "A minimum of verified FEASIBLE and NOT_FEASIBLE records is required before reliable 80/20 model training.");
        }
        return report;
    }

    // ─── Feature Computation Helpers ──────────────────────────────────────────

    /**
     * Returns only the single newest AssessmentResult per skillId from descending assessment history.
     */
    private Map<Long, AssessmentResult> extractLatestAssessmentsBySkill(Long studentProfileId) {
        List<AssessmentResult> assessments = assessmentResultRepository
                .findByStudentProfileIdOrderByCreatedAtDesc(studentProfileId);
        Map<Long, AssessmentResult> latest = new LinkedHashMap<>();
        if (assessments != null) {
            for (AssessmentResult ar : assessments) {
                if (ar.getSkill() != null && ar.getSkill().getId() != null) {
                    latest.putIfAbsent(ar.getSkill().getId(), ar);
                }
            }
        }
        return latest;
    }

    private double assessmentToScore(AssessmentResult ar) {
        if (ar.getLevel() != null) {
            return proficiencyToScore(ar.getLevel());
        }
        return Math.min(4.0, Math.max(1.0, 1.0 + (ar.getPercentage() / 100.0) * 3.0));
    }

    /**
     * Feature 1: Average of student's available skill proficiency scores on 1.0 - 4.0 scale.
     * BEGINNER=1.0, INTERMEDIATE=2.0, ADVANCED=3.0, EXPERT=4.0.
     * Incorporates ONLY the latest Phase 5 assessment result per skill where available.
     * Does NOT assume missing values are zero.
     */
    public Double calculateStudentSkillLevel(StudentProfile profile) {
        if (profile == null) return null;

        List<StudentSkill> declared = profile.getStudentSkills();
        Map<Long, AssessmentResult> latestAssessments = extractLatestAssessmentsBySkill(profile.getId());

        Map<Long, Double> skillScores = new HashMap<>();

        if (declared != null) {
            for (StudentSkill ss : declared) {
                if (ss.getSkill() != null && ss.getProficiencyLevel() != null) {
                    double score = proficiencyToScore(ss.getProficiencyLevel());
                    skillScores.put(ss.getSkill().getId(), score);
                }
            }
        }

        for (Map.Entry<Long, AssessmentResult> entry : latestAssessments.entrySet()) {
            Long skillId = entry.getKey();
            double assessScore = assessmentToScore(entry.getValue());
            if (skillScores.containsKey(skillId)) {
                double blended = assessScore * 0.75 + skillScores.get(skillId) * 0.25;
                skillScores.put(skillId, blended);
            } else {
                skillScores.put(skillId, assessScore);
            }
        }

        if (skillScores.isEmpty()) {
            return null; // Missing, do NOT assume zero
        }

        double sum = 0.0;
        for (double v : skillScores.values()) {
            sum += v;
        }
        return round2(sum / skillScores.size());
    }

    /**
     * Feature 2: Existing Phase 7 skill-gap value.
     * In Phase 7: WEIGHT_SKILLS = 25.0. Skill fit score is computed via computeSkillFit.
     * Skill gap = 25.0 - skillFitScore (range: 0.0 to 25.0).
     */
    public Double calculateSkillGap(StudentProfile profile, Project project) {
        if (profile == null || project == null) return null;

        List<Skill> required = project.getRequiredSkills();
        if (required == null || required.isEmpty()) {
            return 0.0; // No required skills implies zero skill gap
        }

        Map<Long, AssessmentResult> latestAssessments = extractLatestAssessmentsBySkill(profile.getId());

        Map<Long, StudentSkill> declared = new HashMap<>();
        if (profile.getStudentSkills() != null) {
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getSkill() != null) {
                    declared.put(ss.getSkill().getId(), ss);
                }
            }
        }

        double matchedPoints = 0.0;
        for (Skill s : required) {
            AssessmentResult ar = latestAssessments.get(s.getId());
            StudentSkill ss = declared.get(s.getId());

            if (ar != null) {
                matchedPoints += Math.min(1.0, ar.getPercentage() / 100.0);
            } else if (ss != null) {
                double declFraction = switch (ss.getProficiencyLevel() != null ? ss.getProficiencyLevel() : ProficiencyLevel.BEGINNER) {
                    case EXPERT -> 0.85;
                    case ADVANCED -> 0.70;
                    case INTERMEDIATE -> 0.55;
                    case BEGINNER -> 0.40;
                };
                if (ss.getYearsOfExperience() != null && ss.getYearsOfExperience() > 0) {
                    declFraction = Math.min(0.95, declFraction + Math.min(0.08, ss.getYearsOfExperience() * 0.02));
                }
                matchedPoints += declFraction;
            }
        }

        double ratio = matchedPoints / (double) required.size();
        double skillFitScore = Math.min(25.0, Math.max(0.0, ratio * 25.0));
        double skillGap = Math.max(0.0, Math.min(25.0, 25.0 - skillFitScore));
        return round2(skillGap);
    }

    /**
     * Feature 6: Average familiarity score for project's required technologies (1.0 to 4.0).
     */
    public Double calculateTechnologyFamiliarity(StudentProfile profile, Project project) {
        if (profile == null || project == null) return null;

        List<ProjectTechnology> projectTechs = project.getProjectTechnologies();
        if (projectTechs == null || projectTechs.isEmpty()) {
            // Project has no specific technologies; if student has general skill level, use it as fallback
            return calculateStudentSkillLevel(profile);
        }

        Map<Long, StudentSkill> declaredSkills = new HashMap<>();
        if (profile.getStudentSkills() != null) {
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getSkill() != null) {
                    declaredSkills.put(ss.getSkill().getId(), ss);
                }
            }
        }

        Map<Long, AssessmentResult> latestAssessments = extractLatestAssessmentsBySkill(profile.getId());
        Map<Long, Double> skillScores = new HashMap<>();
        for (Map.Entry<Long, AssessmentResult> entry : latestAssessments.entrySet()) {
            skillScores.put(entry.getKey(), assessmentToScore(entry.getValue()));
        }

        List<Double> techScores = new ArrayList<>();
        Technology studentPrimaryTech = profile.getTechnology();
        boolean hasStudentProfileSignal = !declaredSkills.isEmpty() || !skillScores.isEmpty() || studentPrimaryTech != null;

        for (ProjectTechnology pt : projectTechs) {
            Technology tech = pt.getTechnology();
            if (tech == null) continue;

            List<Double> compScores = new ArrayList<>();
            if (tech.getSkills() != null && !tech.getSkills().isEmpty()) {
                for (Skill s : tech.getSkills()) {
                    if (skillScores.containsKey(s.getId())) {
                        compScores.add(skillScores.get(s.getId()));
                    } else if (declaredSkills.containsKey(s.getId())) {
                        compScores.add(proficiencyToScore(declaredSkills.get(s.getId()).getProficiencyLevel()));
                    }
                }
            }

            if (!compScores.isEmpty()) {
                double avg = compScores.stream().mapToDouble(Double::doubleValue).average().orElse(1.0);
                techScores.add(avg);
            } else if (studentPrimaryTech != null && studentPrimaryTech.getId().equals(tech.getId())) {
                Double studentLevel = calculateStudentSkillLevel(profile);
                techScores.add(studentLevel != null ? studentLevel : 2.5);
            } else if (hasStudentProfileSignal) {
                // Penalize unfamiliar required technologies honestly when student has a skill profile
                techScores.add(1.0);
            }
        }

        if (techScores.isEmpty()) {
            return null; // Missing technology familiarity, do NOT assume zero
        }

        double sum = techScores.stream().mapToDouble(Double::doubleValue).sum();
        return round2(sum / techScores.size());
    }

    /**
     * Feature 7: Total project requirements (non-negative integer).
     * Strictly observed from project definition — does NOT assume every project has 2 requirements.
     */
    public Integer calculateNumberOfRequirements(Project project) {
        if (project == null) return null;
        if (project.getRequirements() != null && !project.getRequirements().isEmpty()) {
            return project.getRequirements().size();
        }
        int count = 0;
        if (project.getFunctionalRequirements() != null && !project.getFunctionalRequirements().isBlank()) {
            count += splitCount(project.getFunctionalRequirements());
        }
        if (project.getNonFunctionalRequirements() != null && !project.getNonFunctionalRequirements().isBlank()) {
            count += splitCount(project.getNonFunctionalRequirements());
        }
        if (project.getDataRequirements() != null && !project.getDataRequirements().isBlank()) {
            count += splitCount(project.getDataRequirements());
        }
        return count > 0 ? count : null;
    }

    /**
     * Feature 8: Total project features (non-negative integer).
     * Strictly observed from project definition — does NOT assume every project has 3 features.
     */
    public Integer calculateNumberOfFeatures(Project project) {
        if (project == null) return null;
        int count = 0;
        if (project.getFunctionalRequirements() != null && !project.getFunctionalRequirements().isBlank()) {
            count = splitCount(project.getFunctionalRequirements());
        }
        if (count == 0 && project.getProposedSolution() != null && !project.getProposedSolution().isBlank()) {
            count = splitCount(project.getProposedSolution());
        }
        return count > 0 ? count : null;
    }

    /**
     * Feature 9: Relevant previous experience in years.
     */
    public Double extractPreviousExperience(StudentProfile profile) {
        if (profile == null) return null;
        if (profile.getStudentSkills() != null && !profile.getStudentSkills().isEmpty()) {
            double maxExp = 0.0;
            boolean hasExp = false;
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getYearsOfExperience() != null) {
                    hasExp = true;
                    if (ss.getYearsOfExperience() > maxExp) {
                        maxExp = ss.getYearsOfExperience();
                    }
                }
            }
            if (hasExp) {
                return round2(maxExp);
            }
        }
        // Do NOT invent experience if missing
        return null;
    }

    /**
     * Returns the student's committed weekly capacity (hours/week) for the given project if registered
     * in {@code ml_dataset}, never substituting {@code profile.availableTimeWeeks} (timeline duration in weeks).
     */
    @Transactional(readOnly = true)
    public Double findCommittedHoursPerWeek(Long studentProfileId, Long projectId) {
        if (studentProfileId == null || projectId == null) {
            return null;
        }
        return mlDatasetRepository.findByStudentProfileIdAndProjectId(studentProfileId, projectId)
                .map(MlDataset::getAvailableHoursPerWeek)
                .filter(h -> h != null && h > 0.0)
                .orElse(null);
    }

    /**
     * Feature 10: Total estimated solo capacity effort in hours.
     * Derived strictly as {@code projectDurationWeeks (weeks) * committedHoursPerWeek (hours/week)}.
     * Returns {@code null} when either input is absent or non-positive — never invents 12 weeks or 15 hrs/week.
     */
    public Double calculateEstimatedEffortHours(Integer projectDurationWeeks, Double committedHoursPerWeek) {
        if (projectDurationWeeks == null || projectDurationWeeks <= 0
                || committedHoursPerWeek == null || committedHoursPerWeek <= 0.0) {
            return null;
        }
        return round1(projectDurationWeeks * committedHoursPerWeek);
    }

    /**
     * Feature 10 wrapper taking a {@link Project} entity whose duration is stored in weeks ({@code estimatedWeeks}).
     */
    public Double calculateEstimatedEffort(Project project, Double committedHoursPerWeek) {
        if (project == null) {
            return null;
        }
        return calculateEstimatedEffortHours(project.getEstimatedWeeks(), committedHoursPerWeek);
    }

    public boolean isRecordComplete(MlDataset r) {
        return r.getStudentSkillLevel() != null &&
                r.getSkillGap() != null &&
                r.getProjectComplexity() != null &&
                r.getTeamSize() != null && r.getTeamSize() >= 1 && r.getTeamSize() <= 20 &&
                r.getAvailableHoursPerWeek() != null && r.getAvailableHoursPerWeek() >= 1.0 && r.getAvailableHoursPerWeek() <= 80.0 &&
                r.getTechnologyFamiliarity() != null &&
                r.getNumberOfRequirements() != null && r.getNumberOfRequirements() >= 0 &&
                r.getNumberOfFeatures() != null && r.getNumberOfFeatures() >= 0 &&
                r.getPreviousExperience() != null && r.getPreviousExperience() >= 0.0 && r.getPreviousExperience() <= 50.0 &&
                r.getEstimatedEffort() != null && r.getEstimatedEffort() >= 1.0;
    }

    public List<String> validateFeatureCompleteness(MlDataset r) {
        List<String> errors = new ArrayList<>();
        if (r.getStudentSkillLevel() == null || r.getStudentSkillLevel() < 1.0 || r.getStudentSkillLevel() > 4.0) {
            errors.add("Student skill level missing or outside [1.0, 4.0]");
        }
        if (r.getSkillGap() == null || r.getSkillGap() < 0.0 || r.getSkillGap() > 25.0) {
            errors.add("Skill gap missing or outside [0.0, 25.0]");
        }
        if (r.getProjectComplexity() == null) {
            errors.add("Project complexity missing");
        }
        if (r.getTeamSize() == null || r.getTeamSize() < 1 || r.getTeamSize() > 20) {
            errors.add("Team size must be integer between 1 and 20");
        }
        if (r.getAvailableHoursPerWeek() == null || r.getAvailableHoursPerWeek() < 1.0 || r.getAvailableHoursPerWeek() > 80.0) {
            errors.add("Available hours per week must be between 1.0 and 80.0");
        }
        if (r.getTechnologyFamiliarity() == null || r.getTechnologyFamiliarity() < 1.0 || r.getTechnologyFamiliarity() > 4.0) {
            errors.add("Technology familiarity missing or outside [1.0, 4.0]");
        }
        if (r.getNumberOfRequirements() == null || r.getNumberOfRequirements() < 0) {
            errors.add("Number of requirements must be non-negative integer");
        }
        if (r.getNumberOfFeatures() == null || r.getNumberOfFeatures() < 0) {
            errors.add("Number of features must be non-negative integer");
        }
        if (r.getPreviousExperience() == null || r.getPreviousExperience() < 0.0 || r.getPreviousExperience() > 50.0) {
            errors.add("Previous experience must be between 0.0 and 50.0 years");
        }
        if (r.getEstimatedEffort() == null || r.getEstimatedEffort() < 1.0) {
            errors.add("Estimated effort must be at least 1.0 hour");
        }
        return errors;
    }

    public List<String> validateRecordFields(MlDataset r) {
        List<String> errors = validateFeatureCompleteness(r);
        if (r.getActualOutcome() == null || (!"FEASIBLE".equalsIgnoreCase(r.getActualOutcome()) && !"NOT_FEASIBLE".equalsIgnoreCase(r.getActualOutcome()))) {
            errors.add("Actual outcome label missing or invalid (must be FEASIBLE or NOT_FEASIBLE)");
        }
        return errors;
    }

    private double proficiencyToScore(ProficiencyLevel level) {
        if (level == null) return 1.0;
        return switch (level) {
            case EXPERT -> 4.0;
            case ADVANCED -> 3.0;
            case INTERMEDIATE -> 2.0;
            case BEGINNER -> 1.0;
        };
    }

    private int splitCount(String text) {
        if (text == null || text.isBlank()) return 0;
        String[] items = text.split("[,;\\n•\\r]+");
        int count = 0;
        for (String s : items) {
            if (!s.trim().isBlank()) {
                count++;
            }
        }
        return count;
    }

    private Double round1(Double val) {
        if (val == null) return null;
        return BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private Double round2(Double val) {
        if (val == null) return null;
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public MlDatasetRecordDto mapToDto(MlDataset entity) {
        MlDatasetRecordDto dto = new MlDatasetRecordDto();
        dto.setId(entity.getId());
        if (entity.getStudentProfile() != null) {
            dto.setStudentProfileId(entity.getStudentProfile().getId());
            if (entity.getStudentProfile().getUser() != null) {
                dto.setStudentName(entity.getStudentProfile().getUser().getUsername());
                dto.setStudentEmail(entity.getStudentProfile().getUser().getEmail());
            }
        }
        if (entity.getProject() != null) {
            dto.setProjectId(entity.getProject().getId());
            dto.setProjectTitle(entity.getProject().getTitle());
        }
        dto.setStudentSkillLevel(entity.getStudentSkillLevel());
        dto.setSkillGap(entity.getSkillGap());
        dto.setProjectComplexity(entity.getProjectComplexity() != null ? entity.getProjectComplexity().name() : null);
        dto.setTeamSize(entity.getTeamSize());
        dto.setAvailableHoursPerWeek(entity.getAvailableHoursPerWeek());
        dto.setTechnologyFamiliarity(entity.getTechnologyFamiliarity());
        dto.setNumberOfRequirements(entity.getNumberOfRequirements());
        dto.setNumberOfFeatures(entity.getNumberOfFeatures());
        dto.setPreviousExperience(entity.getPreviousExperience());
        dto.setEstimatedEffort(entity.getEstimatedEffort());
        dto.setActualOutcome(entity.getActualOutcome());
        dto.setOutcomeStatus(entity.getOutcomeStatus() != null ? entity.getOutcomeStatus().name() : "PENDING_OUTCOME");
        dto.setDataSource(entity.getDataSource());
        dto.setValidationStatus(entity.getValidationStatus() != null ? entity.getValidationStatus().name() : "PENDING");
        dto.setLabelEvidence(entity.getLabelEvidence());
        dto.setLabelNotes(entity.getLabelNotes());

        dto.setActualCompletionDate(entity.getActualCompletionDate());
        dto.setActualEffortHours(entity.getActualEffortHours());
        dto.setRequirementsAchieved(entity.getRequirementsAchieved());
        dto.setFeaturesCompleted(entity.getFeaturesCompleted());
        dto.setTimelineVarianceDays(entity.getTimelineVarianceDays());
        dto.setTechnicalDifficulties(entity.getTechnicalDifficulties());
        dto.setResourceLimitations(entity.getResourceLimitations());
        dto.setDelayReasons(entity.getDelayReasons());
        dto.setFinalCompletionStatus(entity.getFinalCompletionStatus());
        dto.setSubmittedAt(entity.getSubmittedAt());
        dto.setVerifiedAt(entity.getVerifiedAt());
        if (entity.getVerifiedBy() != null) {
            dto.setVerifiedByUsername(entity.getVerifiedBy().getUsername());
        }
        dto.setRejectionReason(entity.getRejectionReason());
        dto.setVerificationNotes(entity.getVerificationNotes());

        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}

