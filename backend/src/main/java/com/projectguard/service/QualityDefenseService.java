package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.quality.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 18 & Phase 23 — Project Quality & Technical Defense Preparation Service.
 * Strictly separates database-verified AUTOMATED checks from student/reviewer-verified MANUAL checks.
 * Phase 23 enhances Viva preparation with 15 project-grounded question categories,
 * key-point rubrics, answer submission practice feedback, and question history.
 */
@Service
@Transactional
public class QualityDefenseService {

    @Value("${projectguard.ai.provider:none}")
    private String aiProvider;

    @Value("${gemini.api.key:${projectguard.ai.api-key:}}")
    private String geminiApiKey;

    private final ProjectQualityAuditRepository auditRepository;
    private final ProjectQualityCheckItemRepository checkItemRepository;
    private final ProjectDefensePrepRepository defensePrepRepository;
    private final ProjectVivaQuestionRepository vivaRepository;
    private final ProjectRequirementRepository requirementRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ProjectEffortEstimationRepository effortEstimationRepository;
    private final ProjectRiskRepository riskRepository;
    private final ProjectExecutionService executionService;
    private final ObjectMapper objectMapper;

    @Autowired(required = false)
    private VivaPracticeAttemptRepository practiceAttemptRepository;
    @Autowired(required = false)
    private RequirementChangeRequestRepository changeRequestRepository;
    @Autowired(required = false)
    private TraceabilityLinkRepository traceabilityLinkRepository;
    @Autowired(required = false)
    private ProjectQualityEvaluationRepository qualityEvaluationRepository;
    @Autowired(required = false)
    private MlModelService mlModelService;

    public QualityDefenseService(ProjectQualityAuditRepository auditRepository,
                                 ProjectQualityCheckItemRepository checkItemRepository,
                                 ProjectDefensePrepRepository defensePrepRepository,
                                 ProjectVivaQuestionRepository vivaRepository,
                                 ProjectRequirementRepository requirementRepository,
                                 ProjectTaskRepository taskRepository,
                                 ProjectMilestoneRepository milestoneRepository,
                                 ProjectTechValidationRepository techValidationRepository,
                                 ProjectEffortEstimationRepository effortEstimationRepository,
                                 ProjectRiskRepository riskRepository,
                                 ProjectExecutionService executionService,
                                 ObjectMapper objectMapper) {
        this.auditRepository = auditRepository;
        this.checkItemRepository = checkItemRepository;
        this.defensePrepRepository = defensePrepRepository;
        this.vivaRepository = vivaRepository;
        this.requirementRepository = requirementRepository;
        this.taskRepository = taskRepository;
        this.milestoneRepository = milestoneRepository;
        this.techValidationRepository = techValidationRepository;
        this.effortEstimationRepository = effortEstimationRepository;
        this.riskRepository = riskRepository;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    public QualityAuditResponse evaluateQualityAudit(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        ProjectQualityAudit audit = auditRepository
                .findTopByProjectIdAndStudentProfileIdOrderByLastEvaluatedAtDesc(projectId, profile.getId())
                .orElseGet(() -> {
                    ProjectQualityAudit a = new ProjectQualityAudit();
                    a.setProject(project);
                    a.setStudentProfile(profile);
                    return a;
                });

        List<ProjectQualityCheckItem> existingManual = audit.getId() != null
                ? checkItemRepository.findByAuditIdOrderByIdAsc(audit.getId()).stream()
                        .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL).toList()
                : Collections.emptyList();

        List<ProjectQualityCheckItem> existingAutomated = audit.getId() != null
                ? checkItemRepository.findByAuditIdOrderByIdAsc(audit.getId()).stream()
                        .filter(i -> i.getVerificationMode() == VerificationMode.AUTOMATED).toList()
                : Collections.emptyList();

        // Real DB signals
        List<ProjectRequirement> requirements = requirementRepository.findByProjectId(projectId);
        List<ProjectTask> tasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, profile.getId());
        long completedTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        double loggedHours = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        Optional<ProjectTechValidation> techVal = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(projectId, profile.getId());
        List<ProjectRisk> risks = riskRepository.findByProjectIdOrderBySeverityDesc(projectId);
        long activeHighRisks = risks.stream()
                .filter(r -> r.getStatus() == RiskStatus.ACTIVE
                        && (r.getSeverity() == RiskSeverity.CRITICAL || r.getSeverity() == RiskSeverity.HIGH))
                .count();

        // Build/refresh automated checks strictly from DB telemetry
        List<ProjectQualityCheckItem> freshAutomated = new ArrayList<>();
        freshAutomated.add(buildAutoItem(audit, "REQUIREMENTS",
                "Project Requirements Defined in Registry",
                "Verified against database project_requirements and functional requirements specification.",
                (!requirements.isEmpty() || (project.getFunctionalRequirements() != null && !project.getFunctionalRequirements().isBlank()))
                        ? QualityCheckStatus.PASSED : QualityCheckStatus.NEEDS_ATTENTION,
                String.format("Found %d structured requirements; functional spec present=%s.",
                        requirements.size(), project.getFunctionalRequirements() != null && !project.getFunctionalRequirements().isBlank())));

        freshAutomated.add(buildAutoItem(audit, "REQUIREMENTS",
                "Phase 13 Technology Stack Validation Completed",
                "Checks persisted project_tech_validations record for architectural soundness.",
                techVal.map(v -> v.getOverallScore() >= 60.0 ? QualityCheckStatus.PASSED : QualityCheckStatus.NEEDS_ATTENTION)
                        .orElse(QualityCheckStatus.FAILED),
                techVal.map(v -> String.format("Latest Tech Validation score: %.1f%% (%s).", v.getOverallScore(), v.getStatus()))
                        .orElse("No Phase 13 technology stack validation recorded yet.")));

        boolean taskProgressHealthy = !tasks.isEmpty() && ((double) completedTasks / tasks.size()) >= 0.5;
        freshAutomated.add(buildAutoItem(audit, "TESTING_EVIDENCE",
                "Phase 11/15 Engineering Task Execution Progress (>= 50%)",
                "Evaluates actual completed vs total tasks in project_tasks.",
                tasks.isEmpty() ? QualityCheckStatus.FAILED : (taskProgressHealthy ? QualityCheckStatus.PASSED : QualityCheckStatus.NEEDS_ATTENTION),
                tasks.isEmpty() ? "No roadmap tasks generated or executed yet."
                        : String.format("%d/%d tasks completed (%.1f%%).", completedTasks, tasks.size(), (double) completedTasks / tasks.size() * 100.0)));

        freshAutomated.add(buildAutoItem(audit, "DOCUMENTATION",
                "Engineering Effort Traceability Logged",
                "Checks task_effort_logs / actual_hours recorded in execution tracking.",
                loggedHours > 0 ? QualityCheckStatus.PASSED : QualityCheckStatus.NEEDS_ATTENTION,
                String.format("Total logged engineering effort: %.1f hours.", loggedHours)));

        freshAutomated.add(buildAutoItem(audit, "SECURITY_PERFORMANCE",
                "Critical & High Project Risks Mitigated",
                "Evaluates project_risks table for unresolved HIGH/CRITICAL ACTIVE risks.",
                risks.isEmpty() ? QualityCheckStatus.NEEDS_ATTENTION
                        : (activeHighRisks == 0 ? QualityCheckStatus.PASSED : QualityCheckStatus.NEEDS_ATTENTION),
                risks.isEmpty() ? "No Phase 11 risk assessment executed yet."
                        : String.format("%d active HIGH/CRITICAL risk(s) remaining out of %d tracked.", activeHighRisks, risks.size())));

        // Seed manual verification items ONLY on initial audit creation so prior manual verifications persist
        List<ProjectQualityCheckItem> manualItems = existingManual.isEmpty()
                ? createDefaultManualChecklist(audit)
                : existingManual;

        audit.setRequirementsTotalCount(Math.max(requirements.size(), 1));
        int reqVerified = (int) Math.round(tasks.isEmpty() ? 0 : ((double) completedTasks / tasks.size()) * audit.getRequirementsTotalCount());
        audit.setRequirementsVerifiedCount(Math.min(audit.getRequirementsTotalCount(), reqVerified));
        audit.setLastEvaluatedAt(LocalDateTime.now());
        ProjectQualityAudit savedAudit = auditRepository.save(audit);

        if (!existingAutomated.isEmpty()) {
            checkItemRepository.deleteAll(existingAutomated);
        }
        for (ProjectQualityCheckItem item : freshAutomated) {
            item.setAudit(savedAudit);
            checkItemRepository.save(item);
        }
        if (existingManual.isEmpty()) {
            for (ProjectQualityCheckItem item : manualItems) {
                item.setAudit(savedAudit);
                checkItemRepository.save(item);
            }
        }

        return recalculateAuditScoresAndMap(savedAudit);
    }

    @Transactional(readOnly = true)
    public QualityAuditResponse getLatestQualityAudit(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        executionService.getAuthorizedProject(projectId, profile, user);

        ProjectQualityAudit audit = auditRepository
                .findTopByProjectIdAndStudentProfileIdOrderByLastEvaluatedAtDesc(projectId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No quality audit found for project " + projectId));
        return computeAndMapAuditResponse(audit, false);
    }

    public QualityAuditResponse updateManualCheckItem(String username, Long itemId, UpdateQualityItemRequest request) {
        User user = executionService.getUser(username);
        ProjectQualityCheckItem item = checkItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Quality check item not found: " + itemId));

        ProjectQualityAudit audit = item.getAudit();
        if (user.getRole() != Role.ADMIN) {
            StudentProfile profile = executionService.resolveStudentProfile(user);
            executionService.getAuthorizedProject(audit.getProject().getId(), profile, user);
            if (!audit.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("Access denied: You do not own this quality audit.");
            }
        }

        if (item.getVerificationMode() == VerificationMode.AUTOMATED) {
            throw new BadRequestException("Automated checks reflect live database state and cannot be manually overridden.");
        }

        QualityCheckStatus targetStatus = request.getStatus() != null ? request.getStatus() : item.getStatus();
        String effectiveNotes = request.getEvidenceNotes() != null ? request.getEvidenceNotes() : item.getEvidenceNotes();
        String effectiveRef = request.getArtifactReference() != null ? request.getArtifactReference() : item.getArtifactReference();

        if (targetStatus == QualityCheckStatus.PASSED && !hasMeaningfulManualEvidence(effectiveNotes, effectiveRef)) {
            throw new BadRequestException("Manual PASSED status requires substantive inspection evidence (at least 12 non-placeholder characters describing what was verified).");
        }

        if (request.getStatus() != null) item.setStatus(request.getStatus());
        if (request.getEvidenceNotes() != null) item.setEvidenceNotes(request.getEvidenceNotes().trim());
        if (request.getArtifactReference() != null) item.setArtifactReference(request.getArtifactReference().trim());
        item.setVerifiedBy(user);
        item.setVerifiedAt(LocalDateTime.now());
        checkItemRepository.save(item);

        return recalculateAuditScoresAndMap(audit);
    }

    private static final Set<String> PLACEHOLDER_EVIDENCE = Set.of(
            "ok", "okay", "done", "yes", "y", "pass", "passed", "good", "fine",
            "checked", "verified", "verify", "complete", "completed", "na", "n/a",
            "none", "todo", "tbd", "nil", "null", "test", "tested", "working", "works", "..."
    );

    private boolean hasMeaningfulManualEvidence(String notes, String artifactRef) {
        String trimmedNotes = notes != null ? notes.trim() : "";
        String lowerNotes = trimmedNotes.toLowerCase(Locale.ROOT);
        if (trimmedNotes.isBlank() || PLACEHOLDER_EVIDENCE.contains(lowerNotes)) {
            return false;
        }
        String trimmedRef = artifactRef != null ? artifactRef.trim() : "";
        boolean hasValidRef = trimmedRef.length() >= 4 && !PLACEHOLDER_EVIDENCE.contains(trimmedRef.toLowerCase(Locale.ROOT));
        if (trimmedNotes.length() >= 12 && !lowerNotes.matches("^(.)\\1+$")) {
            return true;
        }
        return hasValidRef && trimmedNotes.length() >= 8;
    }

    @Transactional(readOnly = true)
    public DefensePrepResponse getDefensePrep(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        executionService.getAuthorizedProject(projectId, profile, user);

        ProjectDefensePrep existing = defensePrepRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No defense preparation generated yet for project " + projectId));
        return mapDefensePrep(existing);
    }

    public DefensePrepResponse generateOrGetDefensePrep(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        Optional<ProjectDefensePrep> existing = defensePrepRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId());
        if (existing.isPresent()) {
            return mapDefensePrep(existing.get());
        }

        Optional<ProjectTechValidation> techVal = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(projectId, profile.getId());
        Optional<ProjectEffortEstimation> effortEst = effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(projectId, profile.getId());
        List<ProjectTask> tasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, profile.getId());
        List<ProjectRisk> risks = riskRepository.findByProjectIdOrderBySeverityDesc(projectId);

        String stackSummary = techVal.map(ProjectTechValidation::getSummary)
                .orElse("Validated domain technologies and modular backend/frontend layers.");
        String effortSummary = effortEst.map(e -> String.format("%.0f estimated hours over %.1f weeks (%.2fx complexity).",
                e.getTotalEstimatedHours(), e.getEstimatedDurationWeeks(), e.getComplexityMultiplier()))
                .orElse("Standard capstone sprint schedule.");

        List<Map<String, String>> reportSections = List.of(
                section("abstract", "1. Abstract & Problem Statement",
                        project.getProblemStatement() != null ? project.getProblemStatement() : project.getDescription()),
                section("objectives", "2. Objectives, Stakeholders & KPIs",
                        (project.getTargetStakeholders() != null ? "Stakeholders: " + project.getTargetStakeholders() + " | " : "")
                                + (project.getExpectedOutcomeKpis() != null ? "KPIs: " + project.getExpectedOutcomeKpis() : "Measurable delivery & accuracy KPIs.")),
                section("architecture", "3. System Architecture & Tech Stack", stackSummary),
                section("implementation", "4. Implementation Plan & Effort Traceability",
                        effortSummary + " Tracked tasks in execution: " + tasks.size() + "."),
                section("testing_security", "5. Testing, Security & Risk Mitigation",
                        (project.getTestingValidation() != null ? project.getTestingValidation() : "Unit, integration, and role-security verification.")
                                + String.format(" Risk items tracked: %d.", risks.size())),
                section("conclusion", "6. Conclusion, Outcomes & Future Scope",
                        project.getDeploymentAcademicDepth() != null ? project.getDeploymentAcademicDepth()
                                : "Summarize verified outcomes, limitations, and production roadmap.")
        );

        List<Map<String, String>> slides = List.of(
                slide("1", "Title & Team Introduction", project.getTitle() + " — Domain: " + (project.getDomain() != null ? project.getDomain().getName() : "Engineering")),
                slide("2", "Problem Statement & Motivation", project.getProblemStatement() != null ? project.getProblemStatement() : "Real-world engineering pain point"),
                slide("3", "Proposed Solution & Innovation", project.getProposedSolution() != null ? project.getProposedSolution() : project.getDescription()),
                slide("4", "System Architecture Diagram", "Frontend -> REST API / Auth -> MySQL + ML/Analytics Engine"),
                slide("5", "Technology Stack Justification", stackSummary),
                slide("6", "Database Schema & Security Model", "Normalized relational tables, JWT authentication, RBAC & multi-user isolation"),
                slide("7", "Execution Roadmap, Effort & Risk Mitigation", effortSummary),
                slide("8", "Live System Demo & Key Workflows", "Walk through primary end-to-end user journey and persistence"),
                slide("9", "Testing & Quality Audit Results", "Show automated DB checks, test suite counts, and manual verification evidence"),
                slide("10", "Conclusion, Limitations & Future Work", "Honest discussion of constraints and next-phase scalability")
        );

        ProjectDefensePrep prep = new ProjectDefensePrep();
        prep.setProject(project);
        prep.setStudentProfile(profile);
        prep.setReportSectionsJson(toJson(reportSections));
        prep.setSlideDeckOutlineJson(toJson(slides));
        prep.setCompletedSectionsJson("[]");
        prep.setPreparationProgressPercentage(0.0);
        prep.setGeneratedAt(LocalDateTime.now());

        ProjectDefensePrep saved = defensePrepRepository.save(prep);

        List<ProjectVivaQuestion> questions = new ArrayList<>(
                buildProjectVivaQuestions(saved, project, stackSummary, effortSummary, risks.size()));
        List<ProjectVivaQuestion> savedQuestions = vivaRepository.saveAll(questions);
        saved.getVivaQuestions().clear();
        saved.getVivaQuestions().addAll(savedQuestions);

        return mapDefensePrep(saved);
    }

    /**
     * Phase 23 — Regenerates project-specific defense questions grounded in the latest persisted project telemetry
     * (requirements, Phase 20 changes, Phase 21 traceability, Phase 22 quality, and ML status) while preserving report progress.
     */
    public DefensePrepResponse regenerateEnhancedDefenseQuestions(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        ProjectDefensePrep prep = defensePrepRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId())
                .orElse(null);
        if (prep == null) {
            return generateOrGetDefensePrep(username, projectId);
        }

        Optional<ProjectTechValidation> techVal = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(projectId, profile.getId());
        Optional<ProjectEffortEstimation> effortEst = effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(projectId, profile.getId());
        List<ProjectRisk> risks = riskRepository.findByProjectIdOrderBySeverityDesc(projectId);

        String stackSummary = techVal.map(ProjectTechValidation::getSummary)
                .orElse("Validated domain technologies and modular backend/frontend layers.");
        String effortSummary = effortEst.map(e -> String.format("%.0f estimated hours over %.1f weeks (%.2fx complexity).",
                e.getTotalEstimatedHours(), e.getEstimatedDurationWeeks(), e.getComplexityMultiplier()))
                .orElse("Standard capstone sprint schedule.");

        List<ProjectVivaQuestion> existingQuestions = vivaRepository.findByDefensePrepIdOrderByIdAsc(prep.getId());
        if (!existingQuestions.isEmpty()) {
            if (practiceAttemptRepository != null) {
                for (ProjectVivaQuestion oldQ : existingQuestions) {
                    List<VivaPracticeAttempt> attempts = practiceAttemptRepository.findByVivaQuestionIdOrderByAttemptedAtDesc(oldQ.getId());
                    if (!attempts.isEmpty()) {
                        practiceAttemptRepository.deleteAll(attempts);
                    }
                }
                practiceAttemptRepository.flush();
            }
            prep.getVivaQuestions().clear();
            vivaRepository.deleteAll(existingQuestions);
            vivaRepository.flush();
        }

        List<ProjectVivaQuestion> freshQuestions = new ArrayList<>(
                buildProjectVivaQuestions(prep, project, stackSummary, effortSummary, risks.size()));
        List<ProjectVivaQuestion> savedQuestions = vivaRepository.saveAll(freshQuestions);
        prep.getVivaQuestions().addAll(savedQuestions);
        recalcDefenseProgress(prep);

        return mapDefensePrep(defensePrepRepository.save(prep));
    }

    /**
     * Phase 23 — Evaluates student practice answer against the question's expected key points
     * and stores a VivaPracticeAttempt history record.
     */
    public VivaPracticeAttemptDto submitVivaPractice(String username, Long questionId, VivaPracticeRequest request) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        ProjectVivaQuestion q = vivaRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Viva question not found: " + questionId));
        ProjectDefensePrep prep = q.getDefensePrep();
        if (user.getRole() != Role.ADMIN) {
            executionService.getAuthorizedProject(prep.getProject().getId(), profile, user);
            if (!prep.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("Access denied: You do not own this defense prep record.");
            }
        }

        String submitted = request.getSubmittedAnswer().trim();
        String lower = submitted.toLowerCase();
        List<String> keyPoints = fromJsonStringList(q.getKeyPointsJson());
        if (keyPoints.isEmpty()) {
            keyPoints = List.of("Core architectural rationale", "Implementation evidence", "Trade-offs or constraints");
        }

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (String kp : keyPoints) {
            // Check if meaningful tokens from the key point appear in the student's answer
            String[] tokens = kp.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
            int hits = 0;
            int significant = 0;
            for (String tok : tokens) {
                if (tok.length() >= 4) {
                    significant++;
                    if (lower.contains(tok) || (tok.length() >= 6 && lower.contains(tok.substring(0, 5)))) {
                        hits++;
                    }
                }
            }
            if (significant > 0 && (hits >= 1 && (significant <= 2 || (double) hits / significant >= 0.4))) {
                matched.add(kp);
            } else {
                missing.add(kp);
            }
        }

        double score = keyPoints.isEmpty() ? 0.0
                : Math.round(((double) matched.size() / keyPoints.size()) * 1000.0) / 10.0;
        String feedback = String.format(
                "Covered %d of %d expected key point(s) (%.1f%%). %s",
                matched.size(), keyPoints.size(), score,
                missing.isEmpty()
                        ? "Strong coverage! Answer addresses all core rubric criteria."
                        : "Add specific project evidence covering: " + String.join("; ", missing) + ".");

        VivaPracticeAttempt attempt = new VivaPracticeAttempt();
        attempt.setVivaQuestion(q);
        attempt.setStudentProfile(profile);
        attempt.setSubmittedAnswer(submitted);
        attempt.setMatchedKeyPointsJson(toJson(matched));
        attempt.setMissingKeyPointsJson(toJson(missing));
        attempt.setFeedbackSummary(feedback);
        attempt.setScorePercentage(score);
        if (practiceAttemptRepository != null) {
            attempt = practiceAttemptRepository.save(attempt);
        }

        q.setStudentPracticeNotes(submitted);
        if (score >= 75.0) {
            q.setIsMastered(true);
        }
        vivaRepository.save(q);
        recalcDefenseProgress(prep);
        defensePrepRepository.save(prep);

        return toPracticeAttemptDto(attempt);
    }

    public DefensePrepResponse toggleReportSection(String username, Long projectId, String sectionKey) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        executionService.getAuthorizedProject(projectId, profile, user);

        ProjectDefensePrep prep = defensePrepRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Defense prep not initialized for project " + projectId));

        List<String> completed = new ArrayList<>(fromJsonStringList(prep.getCompletedSectionsJson()));
        if (completed.contains(sectionKey)) {
            completed.remove(sectionKey);
        } else {
            completed.add(sectionKey);
        }
        prep.setCompletedSectionsJson(toJson(completed));
        recalcDefenseProgress(prep);
        return mapDefensePrep(defensePrepRepository.save(prep));
    }

    public DefensePrepResponse updateVivaQuestion(String username, Long questionId, UpdateVivaQuestionRequest request) {
        User user = executionService.getUser(username);
        ProjectVivaQuestion q = vivaRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Viva question not found: " + questionId));
        ProjectDefensePrep prep = q.getDefensePrep();
        if (user.getRole() != Role.ADMIN) {
            StudentProfile profile = executionService.resolveStudentProfile(user);
            executionService.getAuthorizedProject(prep.getProject().getId(), profile, user);
            if (!prep.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("Access denied: You do not own this defense prep record.");
            }
        }
        if (request.getStudentPracticeNotes() != null) q.setStudentPracticeNotes(request.getStudentPracticeNotes());
        if (request.getIsMastered() != null) q.setIsMastered(request.getIsMastered());
        vivaRepository.save(q);

        recalcDefenseProgress(prep);
        return mapDefensePrep(defensePrepRepository.save(prep));
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private ProjectQualityCheckItem buildAutoItem(ProjectQualityAudit audit, String category, String title,
                                                  String description, QualityCheckStatus status, String notes) {
        ProjectQualityCheckItem item = new ProjectQualityCheckItem();
        item.setAudit(audit);
        item.setCategory(category);
        item.setTitle(title);
        item.setDescription(description);
        item.setVerificationMode(VerificationMode.AUTOMATED);
        item.setStatus(status);
        item.setEvidenceNotes(notes);
        item.setVerifiedAt(LocalDateTime.now());
        return item;
    }

    private List<ProjectQualityCheckItem> createDefaultManualChecklist(ProjectQualityAudit audit) {
        return new ArrayList<>(List.of(
                manualItem(audit, "TESTING_EVIDENCE", "Unit, Integration & End-to-End Test Evidence",
                        "Manually verify that test suites pass and screenshots/logs of critical user workflows are archived."),
                manualItem(audit, "DOCUMENTATION", "SRS, Architecture Diagrams & User Documentation",
                        "Manually verify that ER diagram, API specifications, and setup instructions reflect the final build."),
                manualItem(audit, "CODE_QUALITY", "Manual Code Quality & Maintainability Peer Review",
                        "Inspect codebase structure for modularity, consistent error handling, and removal of dead/duplicate code."),
                manualItem(audit, "SECURITY_PERFORMANCE", "Security, Input Validation & Performance Checklist",
                        "Verify JWT authentication, role guards, secret hygiene, input bounds, and acceptable query latency.")
        ));
    }

    private ProjectQualityCheckItem manualItem(ProjectQualityAudit audit, String category, String title, String desc) {
        ProjectQualityCheckItem item = new ProjectQualityCheckItem();
        item.setAudit(audit);
        item.setCategory(category);
        item.setTitle(title);
        item.setDescription(desc);
        item.setVerificationMode(VerificationMode.MANUAL);
        item.setStatus(QualityCheckStatus.PENDING);
        return item;
    }

    private QualityAuditResponse recalculateAuditScoresAndMap(ProjectQualityAudit audit) {
        return computeAndMapAuditResponse(audit, true);
    }

    private QualityAuditResponse computeAndMapAuditResponse(ProjectQualityAudit audit, boolean persistChanges) {
        List<ProjectQualityCheckItem> items = checkItemRepository.findByAuditIdOrderByIdAsc(audit.getId());
        List<ProjectQualityCheckItem> autoItems = items.stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.AUTOMATED).toList();
        List<ProjectQualityCheckItem> manualItems = items.stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL).toList();

        double autoScore = scoreChecklist(autoItems);
        double manualScore = scoreChecklist(manualItems);
        double overall = Math.round((autoScore * 0.60 + manualScore * 0.40) * 10.0) / 10.0;
        String grade = overall >= 80.0 ? "DEFENSE_READY" : (overall >= 55.0 ? "NEEDS_POLISH" : "NOT_READY");
        String summary = String.format(
                "Automated DB Score: %.1f%% (%d checks) | Manual Verification Score: %.1f%% (%d checks) -> Overall: %.1f%% (%s).",
                autoScore, autoItems.size(), manualScore, manualItems.size(), overall, grade);

        if (persistChanges) {
            audit.setAutomatedScore(autoScore);
            audit.setManualScore(manualScore);
            audit.setOverallReadinessScore(overall);
            audit.setReadinessGrade(grade);
            audit.setSummary(summary);
            auditRepository.save(audit);
        }

        QualityAuditResponse res = new QualityAuditResponse();
        res.setId(audit.getId());
        res.setProjectId(audit.getProject().getId());
        res.setProjectTitle(audit.getProject().getTitle());
        res.setOverallReadinessScore(overall);
        res.setAutomatedScore(autoScore);
        res.setManualScore(manualScore);
        res.setReadinessGrade(grade);
        res.setRequirementsVerifiedCount(audit.getRequirementsVerifiedCount());
        res.setRequirementsTotalCount(audit.getRequirementsTotalCount());
        res.setSummary(summary);
        res.setLastEvaluatedAt(audit.getLastEvaluatedAt());
        res.setItems(items.stream().map(this::toCheckDto).collect(Collectors.toList()));
        return res;
    }

    private double scoreChecklist(List<ProjectQualityCheckItem> items) {
        if (items.isEmpty()) return 0.0;
        double points = 0.0;
        for (ProjectQualityCheckItem i : items) {
            if (i.getStatus() == QualityCheckStatus.PASSED) points += 1.0;
            else if (i.getStatus() == QualityCheckStatus.NEEDS_ATTENTION) points += 0.4;
        }
        return Math.round((points / items.size()) * 1000.0) / 10.0;
    }

    private QualityCheckItemDto toCheckDto(ProjectQualityCheckItem i) {
        QualityCheckItemDto dto = new QualityCheckItemDto();
        dto.setId(i.getId());
        dto.setCategory(i.getCategory());
        dto.setTitle(i.getTitle());
        dto.setDescription(i.getDescription());
        dto.setVerificationMode(i.getVerificationMode());
        dto.setStatus(i.getStatus());
        dto.setEvidenceNotes(i.getEvidenceNotes());
        dto.setArtifactReference(i.getArtifactReference());
        dto.setVerifiedByUsername(i.getVerifiedBy() != null ? i.getVerifiedBy().getUsername() : null);
        dto.setVerifiedAt(i.getVerifiedAt());
        return dto;
    }

    private List<ProjectVivaQuestion> buildProjectVivaQuestions(ProjectDefensePrep prep, Project project,
                                                              String stackSummary, String effortSummary, int riskCount) {
        String title = project.getTitle() != null ? project.getTitle() : "Your Project";
        String domain = project.getDomain() != null ? project.getDomain().getName() : "Software Engineering";
        Long pid = project.getId();
        Long spid = prep.getStudentProfile().getId();

        String techNames = (project.getProjectTechnologies() != null && !project.getProjectTechnologies().isEmpty())
                ? project.getProjectTechnologies().stream()
                    .filter(pt -> pt.getTechnology() != null)
                    .map(pt -> pt.getTechnology().getName())
                    .collect(Collectors.joining(", "))
                : "your chosen technology stack";

        List<ProjectRequirement> requirements = requirementRepository.findEffectiveRequirements(pid, spid);
        int reqCount = requirements.size();
        String highlightedReqs = requirements.stream()
                .map(r -> r.getTitle() != null && !r.getTitle().isBlank() ? r.getTitle().trim() : r.getRequirementText())
                .filter(s -> s != null && !s.isBlank())
                .limit(3)
                .collect(Collectors.joining("; "));
        String primaryReqFocus = highlightedReqs.isBlank()
                ? (project.getFunctionalRequirements() != null && !project.getFunctionalRequirements().isBlank()
                        ? summarizeText(project.getFunctionalRequirements(), 120)
                        : "core functional requirements for " + title)
                : highlightedReqs;

        List<ProjectMilestone> milestones = milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(pid, spid);
        List<ProjectTask> tasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(pid, spid);
        List<ProjectRisk> projectRisks = riskRepository.findByProjectIdOrderBySeverityDesc(pid);
        String topRiskTitle = !projectRisks.isEmpty() && projectRisks.get(0).getTitle() != null
                ? projectRisks.get(0).getTitle()
                : "schedule variance and integration bottlenecks";

        long changeCount = changeRequestRepository != null
                ? changeRequestRepository.findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(pid, spid).size() : 0;
        long traceLinkCount = traceabilityLinkRepository != null
                ? traceabilityLinkRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(pid, spid).size() : 0;

        String problemFocus = project.getProblemStatement() != null && !project.getProblemStatement().isBlank()
                ? summarizeText(project.getProblemStatement(), 140)
                : "the core operational pain points targeted by " + title;
        String solutionFocus = project.getProposedSolution() != null && !project.getProposedSolution().isBlank()
                ? summarizeText(project.getProposedSolution(), 150)
                : "the end-to-end engineering workflow implemented for " + title;
        String dataFocus = project.getDataRequirements() != null && !project.getDataRequirements().isBlank()
                ? summarizeText(project.getDataRequirements(), 130)
                : "domain entities, validation keys, foreign-key relationships, and versioned audit history for " + title;
        String securityFocus = project.getSecurityPrivacySafety() != null && !project.getSecurityPrivacySafety().isBlank()
                ? summarizeText(project.getSecurityPrivacySafety(), 150)
                : "Role-based access boundaries, token/credential authentication, input sanitization, and tenant/ownership isolation for " + title + ".";
        String testingFocus = project.getTestingValidation() != null && !project.getTestingValidation().isBlank()
                ? summarizeText(project.getTestingValidation(), 150)
                : "Unit tests, API/service integration checks, and traceability verification across " + reqCount + " tracked requirements.";
        String scalabilityFocus = project.getScalabilityIntegration() != null && !project.getScalabilityIntegration().isBlank()
                ? summarizeText(project.getScalabilityIntegration(), 140)
                : "Connection pooling, indexed queries, caching, and latency monitoring under peak load.";
        String constraintsFocus = project.getConstraintsDependencies() != null && !project.getConstraintsDependencies().isBlank()
                ? summarizeText(project.getConstraintsDependencies(), 140)
                : "Hardware/runtime dependencies, data volume limits until labeled production cohorts mature, and manual peer-review boundaries.";

        String mlFacts = "For " + title + ", analytical or predictive outputs must rely on validated real telemetry; predictive models are gated on verified two-class outcomes before activation.";
        if (mlModelService != null) {
            try {
                var status = mlModelService.getModelStatus();
                mlFacts = status.isModelAvailable()
                        ? "Active predictive classifier (" + status.getAlgorithm() + " " + status.getActiveVersion() + ") evaluates feature signals with held-out validation checks for " + title + "."
                        : "Any supervised feasibility/predictive workflow applies strict data-gate thresholds (at least 50 verified two-class outcomes) and uses deterministic heuristics rather than fabricating predictions.";
            } catch (Exception ignored) {}
        }

        String genSource = "RULE_BASED";

        return new ArrayList<>(List.of(
                vivaFull(prep, "INTRODUCTION", "BEGINNER",
                        "Introduce '" + title + "' and explain its primary real-world value in " + domain + ".",
                        (project.getDescription() != null && !project.getDescription().isBlank() ? project.getDescription() + " " : "")
                                + "Highlight target stakeholders and how " + solutionFocus + " addresses " + problemFocus + ".",
                        List.of("Project scope", "Target domain (" + domain + ")", "Primary stakeholders"),
                        title + " Overview", "Project overview & domain metadata", genSource),

                vivaFull(prep, "PROBLEM_STATEMENT", "BEGINNER",
                        "What concrete problem in " + domain + " does '" + title + "' solve, and how are expected outcomes measured?",
                        "Address: " + problemFocus + ". Expected KPIs: "
                                + (project.getExpectedOutcomeKpis() != null && !project.getExpectedOutcomeKpis().isBlank()
                                ? project.getExpectedOutcomeKpis()
                                : "measurable reliability, response time, and accuracy targets."),
                        List.of("Pain point", "Target stakeholders", "Measurable KPIs"),
                        "Problem & Objectives", "Problem definition & KPIs", genSource),

                vivaFull(prep, "ARCHITECTURE", "INTERMEDIATE",
                        "Walk through the end-to-end system architecture of '" + title + "' using " + techNames + ".",
                        "Explain component interactions across data acquisition/UI, backend application services, persistence storage, and analytics modules. " + solutionFocus + " " + stackSummary,
                        List.of("Component architecture", "API/protocol boundaries", "Persistence and telemetry"),
                        "System Architecture (" + domain + ")", "Architecture & technology design", genSource),

                vivaFull(prep, "TECHNOLOGY_SELECTION", "INTERMEDIATE",
                        "Why did you select " + techNames + " for '" + title + "' instead of alternative stacks?",
                        stackSummary + " Justify team familiarity, library ecosystem support in " + domain + ", operational cost, and integration trade-offs.",
                        List.of("Stack fit (" + techNames + ")", "Skill alignment", "Architectural trade-offs"),
                        "Technology Stack: " + techNames, "Project technology stack & compatibility review", genSource),

                vivaFull(prep, "DATABASE_DESIGN", "INTERMEDIATE",
                        "How is data modeled and persisted for '" + title + "' (focusing on: " + primaryReqFocus + ")?",
                        "Data model & integrity plan: " + dataFocus + " Currently tracking " + reqCount + " formal requirement(s) and " + traceLinkCount + " traceability link(s).",
                        List.of("Schema normalization", "Foreign key integrity", "Audit and history tracking"),
                        "Data & Storage Design", "Data requirements & relational model", genSource),

                vivaFull(prep, "BACKEND_IMPLEMENTATION", "INTERMEDIATE",
                        "How are core workflows and service boundaries structured in '" + title + "' to implement " + primaryReqFocus + "?",
                        "Explain clean separation between API handlers, business rules, transaction boundaries, input validation, and structured error handling for " + title + ".",
                        List.of("Service layer boundaries", "Transactional integrity", "Input validation and error handling"),
                        "Core Application Modules", "Functional requirements & solution design", genSource),

                vivaFull(prep, "FRONTEND_IMPLEMENTATION", "BEGINNER",
                        "How does the operator/user interface for '" + title + "' present real status without hiding errors or empty states?",
                        "Discuss UI state management, protected views, form validation, clear loading/empty/error states, and live integration with " + title + " endpoints.",
                        List.of("Protected routes", "Form validation", "Loading and error states"),
                        "User Interface & Dashboard", "Frontend integration & UX design", genSource),

                vivaFull(prep, "AUTH_SECURITY", "INTERMEDIATE",
                        "For '" + title + "', how do you protect data and enforce authentication, RBAC roles, and ownership isolation?",
                        "Applied security controls: " + securityFocus + " Pair stateless JWT authentication / token validation with RBAC roles and strict user ownership isolation.",
                        List.of("JWT authentication", "RBAC roles", "Ownership isolation"),
                        "Security & Access Boundaries", "Security, privacy & safety specification", genSource),

                vivaFull(prep, "MACHINE_LEARNING", "ADVANCED",
                        "What data quality, validation, and guardrail rules govern analytical or predictive components in '" + title + "'?",
                        mlFacts,
                        List.of("Feature quality", "Two-class validation gate", "No fabricated predictions"),
                        "Analytics & Predictive Logic", "Data pipeline & validation rules", genSource),

                vivaFull(prep, "ALGORITHMS_METHODOLOGY", "ADVANCED",
                        "What planning, estimation, and risk-mitigation strategies keep '" + title + "' on schedule (" + milestones.size() + " milestones, " + tasks.size() + " tasks, top risk: " + summarizeText(topRiskTitle, 60) + ")?",
                        "Connect " + effortSummary + " with tracked execution blockers and " + riskCount + " identified risk item(s), explaining contingency plans for " + summarizeText(topRiskTitle, 80) + ".",
                        List.of("Effort and schedule tracking", "Overdue tasks and blockers", "Risk mitigation (" + riskCount + " risks)"),
                        "Execution & Risk Control", "Milestones, tasks & risk register", genSource),

                vivaFull(prep, "TESTING", "INTERMEDIATE",
                        "How do you verify '" + title + "' against its requirements (" + primaryReqFocus + ") and validate edge cases?",
                        "Verification strategy: " + testingFocus + " Backed by " + traceLinkCount + " requirement-to-test traceability link(s).",
                        List.of("Test strategy", "Traceability coverage", "Edge-case validation"),
                        "Testing & Traceability", "Testing & validation strategy", genSource),

                vivaFull(prep, "PERFORMANCE", "ADVANCED",
                        "How will '" + title + "' handle concurrency spikes, payload throughput, and latency targets using " + techNames + "?",
                        "Scalability plan: " + scalabilityFocus,
                        List.of("Latency budgets", "Connection and resource pooling", "Caching and indexing"),
                        "Performance & Scalability", "Scalability & integration specification", genSource),

                vivaFull(prep, "REQUIREMENT_CHANGES", "ADVANCED",
                        "If a core requirement in '" + title + "' changes mid-project (e.g., around " + summarizeText(primaryReqFocus, 70) + "), how do you assess effort and schedule impact?",
                        "Assess requirement delta, impacted architecture/tasks, additional effort hours, and peer-review approval before updating milestones and effort baselines (" + changeCount + " tracked change request(s)).",
                        List.of("Impact assessment", "Effort and schedule delta", "Approval and baseline update"),
                        "Change Impact Control", "Requirement baseline & change history", genSource),

                vivaFull(prep, "LIMITATIONS", "INTERMEDIATE",
                        "What are the technical limitations, assumptions, and unresolved constraints of '" + title + "'?",
                        "Honest constraints & assumptions: " + constraintsFocus + ". Be explicit about manual verification scope, external dependencies, and data boundaries.",
                        List.of("System assumptions", "External dependencies", "Unautomated verification bounds"),
                        "Known Limitations", "Constraints, dependencies & assumptions", genSource),

                vivaFull(prep, "FUTURE_ENHANCEMENTS", "BEGINNER",
                        "Beyond the current MVP of '" + title + "', what realistic next-phase improvements would you prioritize?",
                        project.getDeploymentAcademicDepth() != null && !project.getDeploymentAcademicDepth().isBlank()
                                ? project.getDeploymentAcademicDepth()
                                : "Expand automated CI/hardware regression pipelines, broaden " + domain + " field dataset validation, and add production observability for " + title + ".",
                        List.of("CI automation", "Larger field validation cohort", "Production observability"),
                        "Future Roadmap", "Deployment & scalability outlook", genSource)
        ));
    }

    private String summarizeText(String text, int maxLen) {
        if (text == null) return "";
        String clean = text.trim().replaceAll("\\s+", " ");
        return clean.length() <= maxLen ? clean : clean.substring(0, maxLen - 3) + "...";
    }

    private ProjectVivaQuestion vivaFull(ProjectDefensePrep prep, String category, String difficulty, String q, String a,
                                         List<String> keyPoints, String relatedComponent, String sourceInfo, String genSource) {
        ProjectVivaQuestion v = new ProjectVivaQuestion();
        v.setDefensePrep(prep);
        v.setCategory(category);
        v.setDifficulty(difficulty);
        v.setQuestion(q);
        v.setSuggestedAnswer(a);
        v.setIsMastered(false);
        v.setKeyPointsJson(toJson(keyPoints));
        v.setRelatedComponent(relatedComponent);
        v.setSourceOfInformation(sourceInfo);
        v.setGenerationSource(genSource);
        return v;
    }

    private void recalcDefenseProgress(ProjectDefensePrep prep) {
        List<Map<String, String>> sections = fromJsonMapList(prep.getReportSectionsJson());
        List<String> completedSections = fromJsonStringList(prep.getCompletedSectionsJson());
        List<ProjectVivaQuestion> questions = vivaRepository.findByDefensePrepIdOrderByIdAsc(prep.getId());

        double sectionRatio = sections.isEmpty() ? 0.0 : Math.min(1.0, (double) completedSections.size() / sections.size());
        long mastered = questions.stream().filter(q -> Boolean.TRUE.equals(q.getIsMastered())).count();
        double vivaRatio = questions.isEmpty() ? 0.0 : (double) mastered / questions.size();
        prep.setPreparationProgressPercentage(Math.round(((sectionRatio * 0.5) + (vivaRatio * 0.5)) * 1000.0) / 10.0);
    }

    private DefensePrepResponse mapDefensePrep(ProjectDefensePrep prep) {
        List<ProjectVivaQuestion> questions = vivaRepository.findByDefensePrepIdOrderByIdAsc(prep.getId());
        DefensePrepResponse res = new DefensePrepResponse();
        res.setId(prep.getId());
        res.setProjectId(prep.getProject().getId());
        res.setProjectTitle(prep.getProject().getTitle());
        res.setReportSections(fromJsonMapList(prep.getReportSectionsJson()));
        res.setSlideDeckOutline(fromJsonMapList(prep.getSlideDeckOutlineJson()));
        res.setCompletedSections(fromJsonStringList(prep.getCompletedSectionsJson()));
        res.setPreparationProgressPercentage(prep.getPreparationProgressPercentage());
        res.setTotalQuestionsCount(questions.size());
        res.setMasteredQuestionsCount((int) questions.stream().filter(q -> Boolean.TRUE.equals(q.getIsMastered())).count());
        res.setVivaQuestions(questions.stream().map(q -> {
            VivaQuestionDto dto = new VivaQuestionDto();
            dto.setId(q.getId());
            dto.setCategory(q.getCategory());
            dto.setDifficulty(q.getDifficulty());
            dto.setQuestion(q.getQuestion());
            dto.setSuggestedAnswer(q.getSuggestedAnswer());
            dto.setStudentPracticeNotes(q.getStudentPracticeNotes());
            dto.setIsMastered(q.getIsMastered());
            dto.setKeyPoints(fromJsonStringList(q.getKeyPointsJson()));
            dto.setRelatedComponent(q.getRelatedComponent());
            dto.setSourceOfInformation(q.getSourceOfInformation());
            dto.setGenerationSource(q.getGenerationSource() != null ? q.getGenerationSource() : "RULE_BASED");
            if (practiceAttemptRepository != null) {
                dto.setPracticeHistory(practiceAttemptRepository.findByVivaQuestionIdOrderByAttemptedAtDesc(q.getId())
                        .stream().map(this::toPracticeAttemptDto).collect(Collectors.toList()));
            }
            return dto;
        }).collect(Collectors.toList()));
        res.setGeneratedAt(prep.getGeneratedAt());
        return res;
    }

    private VivaPracticeAttemptDto toPracticeAttemptDto(VivaPracticeAttempt a) {
        VivaPracticeAttemptDto dto = new VivaPracticeAttemptDto();
        dto.setId(a.getId());
        dto.setVivaQuestionId(a.getVivaQuestion().getId());
        dto.setSubmittedAnswer(a.getSubmittedAnswer());
        dto.setMatchedKeyPoints(fromJsonStringList(a.getMatchedKeyPointsJson()));
        dto.setMissingKeyPoints(fromJsonStringList(a.getMissingKeyPointsJson()));
        dto.setFeedbackSummary(a.getFeedbackSummary());
        dto.setScorePercentage(a.getScorePercentage());
        dto.setAttemptedAt(a.getAttemptedAt());
        return dto;
    }

    private Map<String, String> section(String key, String title, String guidance) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("title", title);
        m.put("guidance", guidance);
        return m;
    }

    private Map<String, String> slide(String number, String title, String talkingPoints) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("slideNumber", number);
        m.put("title", title);
        m.put("talkingPoints", talkingPoints);
        return m;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<Map<String, String>> fromJsonMapList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> fromJsonStringList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
