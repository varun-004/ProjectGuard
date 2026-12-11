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

    @Value("${gemini.api.key:}")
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

        if (request.getStatus() != null) item.setStatus(request.getStatus());
        if (request.getEvidenceNotes() != null) item.setEvidenceNotes(request.getEvidenceNotes());
        if (request.getArtifactReference() != null) item.setArtifactReference(request.getArtifactReference());
        item.setVerifiedBy(user);
        item.setVerifiedAt(LocalDateTime.now());
        checkItemRepository.save(item);

        return recalculateAuditScoresAndMap(audit);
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
        String domain = project.getDomain() != null ? project.getDomain().getName() : "Software Engineering";
        Long pid = project.getId();
        Long spid = prep.getStudentProfile().getId();

        String techNames = (project.getProjectTechnologies() != null && !project.getProjectTechnologies().isEmpty())
                ? project.getProjectTechnologies().stream()
                    .filter(pt -> pt.getTechnology() != null)
                    .map(pt -> pt.getTechnology().getName())
                    .collect(Collectors.joining(", "))
                : "Spring Boot, React, MySQL";

        long reqCount = requirementRepository.findEffectiveRequirements(pid, spid).size();
        long changeCount = changeRequestRepository != null
                ? changeRequestRepository.findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(pid, spid).size() : 0;
        long traceLinkCount = traceabilityLinkRepository != null
                ? traceabilityLinkRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(pid, spid).size() : 0;

        String mlFacts = "ML model availability status is unverified or not trained until >= 50 verified records across two outcome classes exist.";
        if (mlModelService != null) {
            try {
                var status = mlModelService.getModelStatus();
                mlFacts = status.isModelAvailable()
                        ? "Active feasibility classifier (" + status.getAlgorithm() + " " + status.getActiveVersion() + ") trained on verified two-class outcomes."
                        : "ML training gate enforces >= 50 validated records across FEASIBLE and NOT_FEASIBLE classes; currently no trained model is active, so no fake predictions are fabricated.";
            } catch (Exception ignored) {}
        }

        String genSource = (aiProvider != null && !"none".equalsIgnoreCase(aiProvider) && geminiApiKey != null && !geminiApiKey.isBlank())
                ? "RULE_BASED" : "RULE_BASED";

        return new ArrayList<>(List.of(
                vivaFull(prep, "INTRODUCTION", "BEGINNER",
                        "Introduce '" + project.getTitle() + "' and explain its primary domain value in " + domain + ".",
                        project.getDescription() != null ? project.getDescription()
                                : "Summarize the core objective, target users, and real-world engineering workflow of the project.",
                        List.of("Project scope", "Target domain (" + domain + ")", "Primary stakeholders"),
                        "Project Overview", "Project Entity #" + pid, genSource),

                vivaFull(prep, "PROBLEM_STATEMENT", "BEGINNER",
                        "What concrete problem does '" + project.getTitle() + "' solve, and why is an engineering solution needed?",
                        project.getProblemStatement() != null ? project.getProblemStatement()
                                : "Explain the pain points, limitations of manual workflows, and measurable KPIs.",
                        List.of("Pain point", "Target stakeholders", "Measurable KPIs"),
                        "Problem Definition", "Project.problemStatement", genSource),

                vivaFull(prep, "ARCHITECTURE", "INTERMEDIATE",
                        "Explain the end-to-end system architecture of '" + project.getTitle() + "' across client, backend, database, and analytics layers.",
                        "Layered architecture connecting React/Vite UI -> Spring Boot REST/Security API -> MySQL 8 persistence -> FastAPI ML service (when enabled). " + stackSummary,
                        List.of("Layered architecture", "REST API contract", "MySQL persistence"),
                        "System Architecture", "ProjectTechValidation & Stack", genSource),

                vivaFull(prep, "TECHNOLOGY_SELECTION", "INTERMEDIATE",
                        "Why were these technologies (" + techNames + ") selected over alternatives for this project?",
                        stackSummary + " Trade-offs include strong ecosystem maturity, type safety, relational integrity, and team skill compatibility.",
                        List.of("Stack fit", "Skill alignment", "Architectural trade-offs"),
                        "Technology Stack", "ProjectTechnologies & Phase 13 Validation", genSource),

                vivaFull(prep, "DATABASE_DESIGN", "INTERMEDIATE",
                        "Describe the database schema design, normalization, foreign keys, and how requirement changes or traceability links are persisted.",
                        "Normalized InnoDB relational tables linking projects, student_profiles, project_requirements (" + reqCount + " effective reqs), milestones/tasks, traceability_links (" + traceLinkCount + " links), and audit logs.",
                        List.of("Foreign key constraints", "Normalization", "Audit and version history"),
                        "MySQL Schema", "MySQL projectguard Schema", genSource),

                vivaFull(prep, "BACKEND_IMPLEMENTATION", "INTERMEDIATE",
                        "Why was Spring Boot chosen for the backend, and how are service boundaries and transactions organized?",
                        "Spring Boot 3.5 / Java 21 enforces modular Controller -> Service -> Repository separation, declarative @Transactional boundaries, Bean Validation, and global exception handling.",
                        List.of("Service layer boundaries", "Transactional integrity", "Global exception handling"),
                        "Spring Boot Backend", "Backend Services & Controllers", genSource),

                vivaFull(prep, "FRONTEND_IMPLEMENTATION", "BEGINNER",
                        "How is the frontend structured and integrated with authenticated backend APIs?",
                        "React + Vite single-page application using protected routes, centralized Axios interceptors for JWT headers, explicit loading/empty/error states, and real backend telemetry.",
                        List.of("Protected routes", "Axios JWT interceptor", "Loading and error states"),
                        "React Frontend", "App.jsx & Axios Services", genSource),

                vivaFull(prep, "AUTH_SECURITY", "INTERMEDIATE",
                        "How are JWT authentication, role-based access control (ADMIN vs STUDENT), and multi-user ownership isolation enforced?",
                        "Stateless JWT verification filter (BCrypt password hashes), Spring Security RBAC guards, and service-level studentProfile ownership checks throwing AccessDeniedException on cross-user access.",
                        List.of("JWT authentication", "RBAC roles", "Ownership isolation"),
                        "SecurityConfig & JwtAuthenticationFilter", "Security Architecture", genSource),

                vivaFull(prep, "MACHINE_LEARNING", "ADVANCED",
                        "How does the feasibility prediction pipeline work, and what safeguards prevent fabricated ML predictions?",
                        mlFacts,
                        List.of("10 project features", "Two-class 50-record gate", "No fabricated predictions"),
                        "ML Feasibility Service", "MlModelService / FastAPI Status", genSource),

                vivaFull(prep, "ALGORITHMS_METHODOLOGY", "ADVANCED",
                        "How does ProjectGuard's 5D risk analysis engine identify delays and schedule threats?",
                        "Combines deterministic Schedule (30%), Technical (25%), Resource (15%), Requirement (15%), and Quality (15%) dimensions against actual overdue tasks, blockers, effort logs, and " + riskCount + " tracked risk(s). " + effortSummary,
                        List.of("Five risk dimensions", "Overdue tasks and blockers", "Effort variance"),
                        "ProjectRiskAnalysisService", "Phase 11 & 14 Telemetry", genSource),

                vivaFull(prep, "TESTING", "INTERMEDIATE",
                        "How is requirement traceability maintained (Phase 21), and how do you verify testing completeness?",
                        "Explicit Requirement -> Design -> Implementation -> Test links (" + traceLinkCount + " recorded) identify missing coverage, untested code, and unmapped tests without auto-assuming completion.",
                        List.of("Bidirectional links", "Missing link detection", "Test execution evidence"),
                        "Traceability & Test Suite", "Phase 21 Traceability & JUnit/Pytest", genSource),

                vivaFull(prep, "PERFORMANCE", "ADVANCED",
                        "How does your architecture measure API performance and handle sudden concurrency growth?",
                        "ApiMonitoringFilter tracks real per-endpoint latency and error rates in production, while database indexing, HikariCP connection pooling, caching, and load testing mitigate concurrency spikes.",
                        List.of("ApiMonitoringFilter latency", "Connection pooling", "Caching and indexing"),
                        "ApiMonitoringFilter & DB Layer", "Phase 19 Monitoring & Phase 20 Scaling", genSource),

                vivaFull(prep, "REQUIREMENT_CHANGES", "ADVANCED",
                        "What happens in ProjectGuard when a major project requirement changes mid-execution (e.g., 100 to 10,000 concurrent users)?",
                        "Phase 20 computes scale ratios, complexity/capability deltas, additional effort hours, schedule shift days, and technical risks (" + changeCount + " change request(s) tracked), enforces review permissions (no student self-approval), and propagates approved updates to Phase 11 tasks, Phase 14 estimates, and Phase 15 deadlines.",
                        List.of("Scale and effort delta", "Review without self-approval", "Propagates to tasks and risks"),
                        "ChangeImpactService", "Phase 20 Change History", genSource),

                vivaFull(prep, "LIMITATIONS", "INTERMEDIATE",
                        "What are the honest engineering limitations of your current system?",
                        "Without an external static-analysis engine configured, source-code quality relies on manual peer review (NOT_AVAILABLE otherwise); ML feasibility requires >= 50 verified two-class outcomes before training; and rule-based generators run transparently when no external LLM key is active.",
                        List.of("Static analysis NOT_AVAILABLE", "ML 50-record gate", "Rule-based vs AI disclosure"),
                        "System Boundaries", "Verified Architecture Constraints", genSource),

                vivaFull(prep, "FUTURE_ENHANCEMENTS", "BEGINNER",
                        "What realistic future enhancements could extend this system post-capstone?",
                        project.getDeploymentAcademicDepth() != null ? project.getDeploymentAcademicDepth()
                                : "Automated CI/CD static code scanner webhooks, larger verified multi-institution ML training cohorts, and external calendar/Git integration.",
                        List.of("CI static analysis webhook", "Larger verified dataset", "External integrations"),
                        "Roadmap & Scalability", "Project.deploymentAcademicDepth", genSource)
        ));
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

