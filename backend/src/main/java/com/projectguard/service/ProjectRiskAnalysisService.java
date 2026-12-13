package com.projectguard.service;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProjectRiskAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(ProjectRiskAnalysisService.class);

    private final ProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final TaskEffortLogRepository effortLogRepository;
    private final ProjectRiskAssessmentRepository assessmentRepository;
    private final ProjectRiskRepository riskRepository;
    private final EarlyWarningRepository earlyWarningRepository;
    private final RiskMitigationActionRepository mitigationActionRepository;
    private final ProjectProgressSnapshotRepository snapshotRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final MlDatasetService mlDatasetService;
    private final MlServiceClient mlServiceClient;
    private final ProjectExecutionService executionService;

    public ProjectRiskAnalysisService(ProjectRepository projectRepository,
                                      ProjectMilestoneRepository milestoneRepository,
                                      ProjectTaskRepository taskRepository,
                                      TaskEffortLogRepository effortLogRepository,
                                      ProjectRiskAssessmentRepository assessmentRepository,
                                      ProjectRiskRepository riskRepository,
                                      EarlyWarningRepository earlyWarningRepository,
                                      RiskMitigationActionRepository mitigationActionRepository,
                                      ProjectProgressSnapshotRepository snapshotRepository,
                                      StudentProfileRepository studentProfileRepository,
                                      UserRepository userRepository,
                                      MlDatasetService mlDatasetService,
                                      MlServiceClient mlServiceClient,
                                      ProjectExecutionService executionService) {
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.effortLogRepository = effortLogRepository;
        this.assessmentRepository = assessmentRepository;
        this.riskRepository = riskRepository;
        this.earlyWarningRepository = earlyWarningRepository;
        this.mitigationActionRepository = mitigationActionRepository;
        this.snapshotRepository = snapshotRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.mlDatasetService = mlDatasetService;
        this.mlServiceClient = mlServiceClient;
        this.executionService = executionService;
    }

    // ─── Complete Risk Assessment Execution ────────────────────────────────────

    public RiskAssessmentResponse assessProjectRisk(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = resolveProfileForProject(projectId, user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        boolean hasActiveTeam = executionService.resolveActiveTeamForProject(projectId, user) != null;
        List<ProjectMilestone> milestones = hasActiveTeam
                ? executionService.resolveVisibleMilestones(projectId, profile, user)
                : (profile != null
                        ? milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(projectId, profile.getId())
                        : milestoneRepository.findByProjectIdOrderByOrderIndexAsc(projectId));
        List<ProjectTask> tasks = hasActiveTeam
                ? executionService.resolveVisibleTasks(projectId, profile, user)
                : (profile != null
                        ? taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, profile.getId())
                        : taskRepository.findByProjectIdOrderByDueDateAsc(projectId));

        // 1. Gather Project & Student Context
        Double skillGap = mlDatasetService.calculateSkillGap(profile, project);
        Double studentSkillLevel = mlDatasetService.calculateStudentSkillLevel(profile);
        Double techFamiliarity = mlDatasetService.calculateTechnologyFamiliarity(profile, project);
        Integer numReqs = mlDatasetService.calculateNumberOfRequirements(project);
        Integer numFeatures = mlDatasetService.calculateNumberOfFeatures(project);

        Double committedHours = profile != null
                ? mlDatasetService.findCommittedHoursPerWeek(profile.getId(), projectId)
                : null;
        double hoursPerWeek = committedHours != null ? committedHours : 0.0; // Committed hours/week only (never profile duration weeks)
        int teamSize = (profile.getTeamSize() != null && profile.getTeamSize() > 0)
                ? profile.getTeamSize()
                : (project.getMinTeamSize() != null ? project.getMinTeamSize() : 1);

        // 2. Identify Risks across 5 Categories
        List<ProjectRisk> identifiedRisks = new ArrayList<>();

        // A. Schedule Risks
        double scheduleScore = evaluateScheduleRisks(project, profile, milestones, tasks, identifiedRisks);

        // B. Technical Risks
        double technicalScore = evaluateTechnicalRisks(project, profile, skillGap, studentSkillLevel, techFamiliarity, identifiedRisks);

        // C. Resource Risks
        double resourceScore = evaluateResourceRisks(project, profile, teamSize, hoursPerWeek, tasks, milestones, identifiedRisks);

        // D. Requirement Risks
        double requirementScore = evaluateRequirementRisks(project, profile, numReqs, numFeatures, tasks, identifiedRisks);

        // E. Quality Risks
        double qualityScore = evaluateQualityRisks(project, profile, tasks, identifiedRisks);

        // 3. Weighted Combined Risk Score (0 - 100)
        // Schedule: 30%, Technical: 25%, Resource: 15%, Requirement: 15%, Quality: 15%
        double overallScore = (scheduleScore * 0.30)
                + (technicalScore * 0.25)
                + (resourceScore * 0.15)
                + (requirementScore * 0.15)
                + (qualityScore * 0.15);
        overallScore = Math.min(100.0, Math.max(0.0, Math.round(overallScore * 10.0) / 10.0));

        RiskSeverity riskLevel = scoreToSeverity(overallScore);

        // 4. Generate Explainable Reasoning
        String explanation = buildExplainableReasoning(scheduleScore, technicalScore, resourceScore, requirementScore, qualityScore, milestones, tasks, skillGap, hoursPerWeek);

        // 5. ML Model Status Check (Preserve Phase 10)
        String assessmentType = "RULE_BASED";
        String mlModelVersion = null;
        try {
            Map<String, Object> modelStatus = mlServiceClient.getModelStatus();
            if (Boolean.TRUE.equals(modelStatus.get("model_available"))) {
                assessmentType = "HYBRID_ML_ASSISTED";
                mlModelVersion = (String) modelStatus.get("active_version");
            }
        } catch (Exception e) {
            log.debug("ML Service status unavailable, defaulting to RULE_BASED: {}", e.getMessage());
        }

        // 6. Persist ProjectRiskAssessment
        ProjectRiskAssessment assessment = new ProjectRiskAssessment();
        assessment.setProject(project);
        assessment.setStudentProfile(profile);
        assessment.setOverallRiskScore(overallScore);
        assessment.setRiskLevel(riskLevel);
        assessment.setScheduleRiskScore(scheduleScore);
        assessment.setTechnicalRiskScore(technicalScore);
        assessment.setResourceRiskScore(resourceScore);
        assessment.setRequirementRiskScore(requirementScore);
        assessment.setQualityRiskScore(qualityScore);
        assessment.setExplanation(explanation);
        assessment.setAssessmentType(assessmentType);
        assessment.setMlModelVersion(mlModelVersion);

        ProjectRiskAssessment savedAssessment = assessmentRepository.save(assessment);

        // Link and save identified risks
        for (ProjectRisk r : identifiedRisks) {
            r.setAssessment(savedAssessment);
            r.setProject(project);
            r.setStudentProfile(profile);
        }
        List<ProjectRisk> savedRisks = riskRepository.saveAll(identifiedRisks);

        // 7. Evaluate Intelligent Early Warnings (Scenarios 1-6)
        List<EarlyWarning> activeWarnings = evaluateEarlyWarnings(project, profile, milestones, tasks, skillGap, hoursPerWeek);

        // 8. Generate Personalized Mitigation Actions
        List<RiskMitigationAction> mitigations = generatePersonalizedMitigations(project, profile, savedRisks, activeWarnings);

        // 9. Record / Update Progress Snapshot
        recordProgressSnapshot(project, profile, milestones, tasks, overallScore);

        // 10. Assemble Response DTO
        return assembleRiskAssessmentResponse(savedAssessment, savedRisks, activeWarnings, mitigations);
    }

    // ─── Risk Identification Rules ─────────────────────────────────────────────

    private double evaluateScheduleRisks(Project project, StudentProfile profile, List<ProjectMilestone> milestones, List<ProjectTask> tasks, List<ProjectRisk> risks) {
        if (milestones.isEmpty() && tasks.isEmpty()) {
            ProjectRisk r = new ProjectRisk();
            r.setTitle("No Execution Plan Defined");
            r.setCategory(RiskCategory.SCHEDULE);
            r.setSeverity(RiskSeverity.LOW);
            r.setLikelihood(RiskLikelihood.LOW);
            r.setImpact(RiskImpact.MEDIUM);
            r.setDetectionReason("Insufficient execution data: No milestones or tasks defined yet. Schedule and velocity risk cannot be tracked until a backlog is established.");
            r.setSupportingEvidence("Milestones: 0, Tasks: 0, Logged Hours: 0.0");
            r.setRecommendedMitigation("Establish project milestones and break them down into sprint tasks in the Milestones & Tasks tab.");
            risks.add(r);
            return 20.0; // Baseline low-medium when no plan is defined yet
        }

        double score = 10.0;
        int totalMilestones = milestones.size();
        int totalTasks = tasks.size();

        long delayedMilestones = milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.DELAYED || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(LocalDate.now()))).count();
        long overdueTasks = tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now())).count();

        Double plannedEffort = tasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        Double actualEffort = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();

        // Check Delayed Milestones
        if (delayedMilestones > 0) {
            score += Math.min(45.0, (double) delayedMilestones / Math.max(1, totalMilestones) * 60.0);
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Delayed Milestones Detected");
            r.setCategory(RiskCategory.SCHEDULE);
            r.setSeverity(delayedMilestones > 1 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(delayedMilestones + " milestone(s) are past their due date and remain uncompleted.");
            r.setSupportingEvidence("Delayed milestone count: " + delayedMilestones + " of " + totalMilestones);
            r.setRecommendedMitigation("Reschedule milestone timelines and concentrate exclusively on core deliverables.");
            risks.add(r);
        }

        // Check Overdue Tasks
        if (overdueTasks > 0) {
            score += Math.min(30.0, (double) overdueTasks / Math.max(1, totalTasks) * 40.0);
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Overdue Tasks Accumulating");
            r.setCategory(RiskCategory.SCHEDULE);
            r.setSeverity(overdueTasks >= 3 ? RiskSeverity.HIGH : RiskSeverity.MEDIUM);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.MEDIUM);
            r.setDetectionReason(overdueTasks + " task(s) have passed their due dates without reaching completion.");
            r.setSupportingEvidence("Overdue task count: " + overdueTasks + " of " + totalTasks);
            r.setRecommendedMitigation("Reassign or split overdue tasks into smaller sprint backlog items.");
            risks.add(r);
        }

        // Check Effort Overrun
        if (plannedEffort > 0 && actualEffort > plannedEffort) {
            double overrunPct = ((actualEffort - plannedEffort) / plannedEffort) * 100.0;
            if (overrunPct > 15.0) {
                score += Math.min(25.0, overrunPct * 0.4);
                ProjectRisk r = new ProjectRisk();
                r.setTitle("Project Effort Overrun");
                r.setCategory(RiskCategory.SCHEDULE);
                r.setSeverity(overrunPct > 40.0 ? RiskSeverity.HIGH : RiskSeverity.MEDIUM);
                r.setLikelihood(RiskLikelihood.HIGH);
                r.setImpact(RiskImpact.HIGH);
                r.setDetectionReason(String.format("Actual effort (%.1f hrs) exceeds planned effort (%.1f hrs) by %.1f%%.", actualEffort, plannedEffort, overrunPct));
                r.setSupportingEvidence(String.format("Planned: %.1f hrs, Actual: %.1f hrs, Variance: +%.1f hrs", plannedEffort, actualEffort, actualEffort - plannedEffort));
                r.setRecommendedMitigation("Review technical complexity bottlenecks and trim secondary scope features.");
                risks.add(r);
            }
        }

        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    private double evaluateTechnicalRisks(Project project, StudentProfile profile, Double skillGap, Double studentSkillLevel, Double techFamiliarity, List<ProjectRisk> risks) {
        double score = 10.0;

        // Skill Gap Evaluation (Phase 7 scale: 0.0 - 25.0)
        if (skillGap != null) {
            double normalizedGap = (skillGap / 25.0) * 100.0;
            score += normalizedGap * 0.45; // Contributes up to 45 pts

            if (skillGap >= 12.0) {
                ProjectRisk r = new ProjectRisk();
                r.setTitle("Significant Technical Skill Gap");
                r.setCategory(RiskCategory.TECHNICAL);
                r.setSeverity(skillGap >= 18.0 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
                r.setLikelihood(RiskLikelihood.HIGH);
                r.setImpact(RiskImpact.HIGH);
                r.setDetectionReason(String.format("Calculated skill gap is %.1f on the 0-25 scale across required project competencies.", skillGap));
                r.setSupportingEvidence("Phase 7 skill gap score: " + skillGap + "/25.0");
                r.setRecommendedMitigation("Allocate dedicated prep time to complete foundational coursework or practice tutorials before core development.");
                risks.add(r);
            }
        }

        // Technology Familiarity (1.0 to 4.0)
        if (techFamiliarity != null && techFamiliarity < 2.5) {
            score += (2.5 - techFamiliarity) * 20.0;
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Low Technology Familiarity");
            r.setCategory(RiskCategory.TECHNICAL);
            r.setSeverity(techFamiliarity < 1.8 ? RiskSeverity.HIGH : RiskSeverity.MEDIUM);
            r.setLikelihood(RiskLikelihood.MEDIUM);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(String.format("Average technology familiarity score is %.2f out of 4.0.", techFamiliarity));
            r.setSupportingEvidence("Technology familiarity metric: " + techFamiliarity + " (Threshold: 2.5)");
            r.setRecommendedMitigation("Build isolated proof-of-concept prototypes prior to integrating with the primary project codebase.");
            risks.add(r);
        }

        // High Complexity with Lower Skill Level
        if ("HARD".equalsIgnoreCase(project.getComplexityLevel()) || "ADVANCED".equalsIgnoreCase(project.getComplexityLevel())) {
            if (studentSkillLevel != null && studentSkillLevel < 2.5) {
                score += 20.0;
                ProjectRisk r = new ProjectRisk();
                r.setTitle("High Project Architecture Complexity");
                r.setCategory(RiskCategory.TECHNICAL);
                r.setSeverity(RiskSeverity.HIGH);
                r.setLikelihood(RiskLikelihood.HIGH);
                r.setImpact(RiskImpact.HIGH);
                r.setDetectionReason("Project complexity is ADVANCED while student skill level is foundational.");
                r.setSupportingEvidence("Complexity: " + project.getComplexityLevel() + ", Student skill level: " + studentSkillLevel);
                r.setRecommendedMitigation("Seek architectural mentorship or simplify advanced distributed/deep-learning components.");
                risks.add(r);
            }
        }

        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    private double evaluateResourceRisks(Project project, StudentProfile profile, int teamSize, double hoursPerWeek, List<ProjectTask> tasks, List<ProjectMilestone> milestones, List<ProjectRisk> risks) {
        double score = 10.0;

        // Team Size vs Min Required
        if (project.getMinTeamSize() != null && teamSize < project.getMinTeamSize()) {
            score += 35.0;
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Understaffed Team Allocation");
            r.setCategory(RiskCategory.RESOURCE);
            r.setSeverity(RiskSeverity.HIGH);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(String.format("Current team size (%d) is below recommended minimum headcount (%d).", teamSize, project.getMinTeamSize()));
            r.setSupportingEvidence("Current team: " + teamSize + ", Minimum required: " + project.getMinTeamSize());
            r.setRecommendedMitigation("Recruit additional peer collaborators or descope features to fit a solo development track.");
            risks.add(r);
        }

        // Velocity & Capacity Check
        Double totalEstimated = tasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        Double totalActual = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        double remainingEffort = Math.max(0.0, totalEstimated - totalActual);

        // Find remaining weeks
        double remainingWeeks = 8.0; // default assumption
        Optional<LocalDate> maxDue = milestones.stream().map(ProjectMilestone::getDueDate).filter(Objects::nonNull).max(LocalDate::compareTo);
        if (maxDue.isPresent()) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), maxDue.get());
            if (days > 0) remainingWeeks = Math.max(1.0, days / 7.0);
        }

        double requiredWeeklyPace = remainingEffort / remainingWeeks;
        if (hoursPerWeek > 0 && requiredWeeklyPace > hoursPerWeek) {
            double deficit = requiredWeeklyPace - hoursPerWeek;
            score += Math.min(45.0, (deficit / hoursPerWeek) * 50.0);

            ProjectRisk r = new ProjectRisk();
            r.setTitle("Weekly Capacity Deficit");
            r.setCategory(RiskCategory.RESOURCE);
            r.setSeverity(deficit > 10.0 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(String.format("Remaining effort (%.1f hrs over %.1f wks) requires %.1f hrs/wk, exceeding committed availability of %.1f hrs/wk.",
                    remainingEffort, remainingWeeks, requiredWeeklyPace, hoursPerWeek));
            r.setSupportingEvidence(String.format("Required pace: %.1f hrs/wk, Available: %.1f hrs/wk, Deficit: %.1f hrs/wk", requiredWeeklyPace, hoursPerWeek, deficit));
            r.setRecommendedMitigation("Increase weekly dedicated development time or trim remaining backlog scope.");
            risks.add(r);
        }

        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    private double evaluateRequirementRisks(Project project, StudentProfile profile, Integer numReqs, Integer numFeatures, List<ProjectTask> tasks, List<ProjectRisk> risks) {
        double score = 10.0;

        // Scope Creep / High Feature Count for Small Team
        int features = numFeatures != null ? numFeatures : (numReqs != null ? numReqs : 4);
        if (features > 7 && (profile.getTeamSize() == null || profile.getTeamSize() <= 1)) {
            score += 30.0;
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Excessive Scope for Team Capacity");
            r.setCategory(RiskCategory.REQUIREMENT);
            r.setSeverity(features > 10 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(String.format("Project encompasses %d distinct functional features for a solo/small team.", features));
            r.setSupportingEvidence("Features count: " + features + ", Team size: " + profile.getTeamSize());
            r.setRecommendedMitigation("Establish MoSCoW prioritization (Must-have vs Nice-to-have) and defer non-core features.");
            risks.add(r);
        }

        // Blocked Tasks Indicator
        long blockedCount = tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked()) || t.getStatus() == TaskStatus.BLOCKED).count();
        if (blockedCount > 0) {
            score += Math.min(40.0, blockedCount * 15.0);
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Blocked Project Tasks Present");
            r.setCategory(RiskCategory.REQUIREMENT);
            r.setSeverity(blockedCount > 2 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            r.setLikelihood(RiskLikelihood.HIGH);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason(blockedCount + " task(s) are flagged as BLOCKED due to unresolved external or architectural dependencies.");
            r.setSupportingEvidence("Blocked tasks count: " + blockedCount);
            r.setRecommendedMitigation("Consult academic advisor or technical mentor immediately to remove blockers.");
            risks.add(r);
        }

        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    private double evaluateQualityRisks(Project project, StudentProfile profile, List<ProjectTask> tasks, List<ProjectRisk> risks) {
        double score = 10.0;

        // Check if testing tasks are present
        long testingTasks = tasks.stream()
                .filter(t -> t.getTitle() != null && (t.getTitle().toLowerCase().contains("test")
                        || t.getTitle().toLowerCase().contains("qa")
                        || t.getTitle().toLowerCase().contains("validation")
                        || t.getTitle().toLowerCase().contains("evaluat")))
                .count();

        if (!tasks.isEmpty() && testingTasks == 0) {
            score += 30.0;
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Missing Quality & Testing Deliverables");
            r.setCategory(RiskCategory.QUALITY);
            r.setSeverity(RiskSeverity.MEDIUM);
            r.setLikelihood(RiskLikelihood.MEDIUM);
            r.setImpact(RiskImpact.HIGH);
            r.setDetectionReason("No dedicated testing, QA, or validation tasks are scheduled in the project backlog.");
            r.setSupportingEvidence("Testing tasks: 0 out of " + tasks.size() + " total tasks");
            r.setRecommendedMitigation("Add unit testing, integration verification, and empirical benchmark tasks to the project schedule.");
            risks.add(r);
        }

        // Check Project Quality Score (Phase 8 Quality Gate)
        if (project.getQualityScore() != null && project.getQualityScore() < 75.0) {
            score += (75.0 - project.getQualityScore()) * 0.8;
            ProjectRisk r = new ProjectRisk();
            r.setTitle("Low Baseline Quality Score");
            r.setCategory(RiskCategory.QUALITY);
            r.setSeverity(RiskSeverity.MEDIUM);
            r.setLikelihood(RiskLikelihood.MEDIUM);
            r.setImpact(RiskImpact.MEDIUM);
            r.setDetectionReason(String.format("Baseline project quality score is %.1f/100, indicating specification ambiguities.", project.getQualityScore()));
            r.setSupportingEvidence("Quality score: " + project.getQualityScore() + "/100");
            r.setRecommendedMitigation("Refine project acceptance criteria and formalize functional verification metrics.");
            risks.add(r);
        }

        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    // ─── Intelligent Early Warning Engine (Scenarios 1–6) ──────────────────────

    private List<EarlyWarning> evaluateEarlyWarnings(Project project, StudentProfile profile, List<ProjectMilestone> milestones, List<ProjectTask> tasks, Double skillGap, double hoursPerWeek) {
        List<EarlyWarning> activeWarnings = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // Scenario 1: Milestone due in <= 3 days, but completion < 50%
        for (ProjectMilestone m : milestones) {
            if (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null) {
                long daysUntilDue = ChronoUnit.DAYS.between(today, m.getDueDate());
                if (daysUntilDue >= 0 && daysUntilDue <= 3 && m.getCompletionPercentage() < 50.0) {
                    String dedupKey = "MS_IMM_DELAY_" + m.getId() + "_" + m.getDueDate();
                    EarlyWarning w = (profile != null
                            ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                            : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                            .orElseGet(() -> {
                                EarlyWarning ew = new EarlyWarning();
                                ew.setProject(project);
                                ew.setStudentProfile(profile);
                                ew.setCategory(RiskCategory.SCHEDULE);
                                ew.setDedupKey(dedupKey);
                                return ew;
                            });

                    w.setTitle("Milestone Imminent Deadline Warning: " + m.getTitle());
                    w.setSeverity(m.getCompletionPercentage() < 25.0 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
                    w.setTriggerReason(String.format("Milestone '%s' is due in %d day(s) (%s), but current completion is only %.1f%%.",
                            m.getTitle(), daysUntilDue, m.getDueDate(), m.getCompletionPercentage()));
                    w.setSupportingData(String.format("Milestone ID: %d, Due: %s, Progress: %.1f%%", m.getId(), m.getDueDate(), m.getCompletionPercentage()));
                    w.setRecommendedAction("Accelerate remaining tasks immediately or formally request a deadline extension.");
                    w.setDetectedAt(LocalDateTime.now());
                    activeWarnings.add(earlyWarningRepository.save(w));
                }
            }
        }

        // Scenario 2: Project requires tech/skill, but student skill gap is high / proficiency is beginner
        if (skillGap != null && skillGap >= 12.0) {
            String dedupKey = "TECH_DEFICIENT_" + project.getId();
            EarlyWarning w = (profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                    : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                    .orElseGet(() -> {
                        EarlyWarning ew = new EarlyWarning();
                        ew.setProject(project);
                        ew.setStudentProfile(profile);
                        ew.setCategory(RiskCategory.TECHNICAL);
                        ew.setDedupKey(dedupKey);
                        return ew;
                    });

            w.setTitle("Technical Competency Warning");
            w.setSeverity(skillGap >= 18.0 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            w.setTriggerReason(String.format("Assessed skill gap for project '%s' is %.1f/25.0, indicating high technical risk.",
                    project.getTitle(), skillGap));
            w.setSupportingData("Skill Gap: " + skillGap + "/25.0, Target Tech: " + (profile.getTechnology() != null ? profile.getTechnology().getName() : "General"));
            w.setRecommendedAction("Complete targeted learning tutorials on prerequisite frameworks before proceeding with core code implementation.");
            w.setDetectedAt(LocalDateTime.now());
            activeWarnings.add(earlyWarningRepository.save(w));
        }

        // Scenario 3: Actual effort significantly exceeds estimated effort (> 20%)
        Double plannedEffort = tasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        Double actualEffort = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        if (plannedEffort > 0 && actualEffort > plannedEffort * 1.20) {
            double overrunPct = ((actualEffort - plannedEffort) / plannedEffort) * 100.0;
            String dedupKey = "EFFORT_OVERRUN_" + project.getId();
            EarlyWarning w = (profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                    : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                    .orElseGet(() -> {
                        EarlyWarning ew = new EarlyWarning();
                        ew.setProject(project);
                        ew.setStudentProfile(profile);
                        ew.setCategory(RiskCategory.SCHEDULE);
                        ew.setDedupKey(dedupKey);
                        return ew;
                    });

            w.setTitle("Effort Overrun Warning");
            w.setSeverity(overrunPct > 40.0 ? RiskSeverity.HIGH : RiskSeverity.MEDIUM);
            w.setTriggerReason(String.format("Logged actual effort (%.1f hrs) has exceeded initial estimate (%.1f hrs) by %.1f%%.",
                    actualEffort, plannedEffort, overrunPct));
            w.setSupportingData(String.format("Planned Hours: %.1f, Actual Hours: %.1f, Variance: +%.1f hrs", plannedEffort, actualEffort, actualEffort - plannedEffort));
            w.setRecommendedAction("Recalibrate remaining task estimations and trim non-critical scope features.");
            w.setDetectedAt(LocalDateTime.now());
            activeWarnings.add(earlyWarningRepository.save(w));
        }

        // Scenario 4: Tasks are blocked
        List<ProjectTask> blockedTasks = tasks.stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsBlocked()) || t.getStatus() == TaskStatus.BLOCKED)
                .collect(Collectors.toList());
        if (!blockedTasks.isEmpty()) {
            String dedupKey = "TASK_BLOCKER_" + project.getId();
            EarlyWarning w = (profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                    : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                    .orElseGet(() -> {
                        EarlyWarning ew = new EarlyWarning();
                        ew.setProject(project);
                        ew.setStudentProfile(profile);
                        ew.setCategory(RiskCategory.RESOURCE);
                        ew.setDedupKey(dedupKey);
                        return ew;
                    });

            w.setTitle("Project Blocker Alert: " + blockedTasks.size() + " Task(s) Blocked");
            w.setSeverity(blockedTasks.size() > 2 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH);
            w.setTriggerReason(String.format("%d task(s) are currently marked as BLOCKED: %s",
                    blockedTasks.size(), blockedTasks.stream().map(ProjectTask::getTitle).limit(3).collect(Collectors.joining(", "))));
            w.setSupportingData("Blocked task IDs: " + blockedTasks.stream().map(t -> String.valueOf(t.getId())).collect(Collectors.joining(", ")));
            w.setRecommendedAction("Engage guide/mentor to resolve blocked architecture or environmental dependencies.");
            w.setDetectedAt(LocalDateTime.now());
            activeWarnings.add(earlyWarningRepository.save(w));
        }

        // Scenario 5: Available weekly hours insufficient for remaining work
        double remainingEffort = Math.max(0.0, plannedEffort - actualEffort);
        double remainingWeeks = 8.0;
        Optional<LocalDate> maxDue = milestones.stream().map(ProjectMilestone::getDueDate).filter(Objects::nonNull).max(LocalDate::compareTo);
        if (maxDue.isPresent()) {
            long days = ChronoUnit.DAYS.between(today, maxDue.get());
            if (days > 0) remainingWeeks = Math.max(1.0, days / 7.0);
        }
        double reqPace = remainingEffort / remainingWeeks;
        if (hoursPerWeek > 0 && reqPace > hoursPerWeek * 1.25) {
            String dedupKey = "CAPACITY_SHORTFALL_" + project.getId();
            EarlyWarning w = (profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                    : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                    .orElseGet(() -> {
                        EarlyWarning ew = new EarlyWarning();
                        ew.setProject(project);
                        ew.setStudentProfile(profile);
                        ew.setCategory(RiskCategory.RESOURCE);
                        ew.setDedupKey(dedupKey);
                        return ew;
                    });

            w.setTitle("Development Velocity Shortfall Warning");
            w.setSeverity(RiskSeverity.HIGH);
            w.setTriggerReason(String.format("Required pace of %.1f hrs/wk across remaining %.1f weeks exceeds committed weekly availability of %.1f hrs/wk.",
                    reqPace, remainingWeeks, hoursPerWeek));
            w.setSupportingData(String.format("Remaining Effort: %.1f hrs, Remaining Weeks: %.1f, Committed: %.1f hrs/wk", remainingEffort, remainingWeeks, hoursPerWeek));
            w.setRecommendedAction("Increase weekly working hours or descoping lower-priority backlog deliverables.");
            w.setDetectedAt(LocalDateTime.now());
            activeWarnings.add(earlyWarningRepository.save(w));
        }

        // Scenario 6: Overdue tasks accumulation
        List<ProjectTask> overdueTasks = tasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(today))
                .collect(Collectors.toList());
        if (!overdueTasks.isEmpty()) {
            String dedupKey = "OVERDUE_TASKS_" + project.getId();
            EarlyWarning w = (profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(project.getId(), profile.getId(), dedupKey)
                    : earlyWarningRepository.findByProjectIdAndDedupKeyAndIsResolvedFalse(project.getId(), dedupKey))
                    .orElseGet(() -> {
                        EarlyWarning ew = new EarlyWarning();
                        ew.setProject(project);
                        ew.setStudentProfile(profile);
                        ew.setCategory(RiskCategory.SCHEDULE);
                        ew.setDedupKey(dedupKey);
                        return ew;
                    });

            w.setTitle("Overdue Tasks Accumulation Warning");
            w.setSeverity(overdueTasks.size() >= 3 ? RiskSeverity.HIGH : RiskSeverity.MEDIUM);
            w.setTriggerReason(String.format("%d task(s) are past their deadline and remain incomplete.", overdueTasks.size()));
            w.setSupportingData("Overdue tasks: " + overdueTasks.stream().map(ProjectTask::getTitle).limit(3).collect(Collectors.joining(", ")));
            w.setRecommendedAction("Reprioritize overdue tasks and adjust downstream milestone dates if necessary.");
            w.setDetectedAt(LocalDateTime.now());
            activeWarnings.add(earlyWarningRepository.save(w));
        }

        return activeWarnings;
    }

    // ─── Personalized Risk Mitigation Action Generator ────────────────────────

    private List<RiskMitigationAction> generatePersonalizedMitigations(Project project, StudentProfile profile, List<ProjectRisk> risks, List<EarlyWarning> warnings) {
        List<RiskMitigationAction> existingActions = profile != null
                ? mitigationActionRepository.findByProjectIdAndStudentProfileIdAndStatus(project.getId(), profile.getId(), MitigationStatus.OPEN)
                : mitigationActionRepository.findByProjectIdAndStatus(project.getId(), MitigationStatus.OPEN);
        Set<String> existingTitles = existingActions.stream().map(a -> a.getActionTitle().toLowerCase()).collect(Collectors.toSet());

        List<RiskMitigationAction> newActions = new ArrayList<>();

        for (ProjectRisk r : risks) {
            if (r.getCategory() == RiskCategory.TECHNICAL && !existingTitles.contains("complete technical upskilling module")) {
                RiskMitigationAction act = new RiskMitigationAction();
                act.setProject(project);
                act.setStudentProfile(profile);
                act.setRisk(r);
                act.setActionTitle("Complete Technical Upskilling Module");
                act.setDescription("Dedicate 10-15 hours to focused hands-on tutorials for " + (profile.getTechnology() != null ? profile.getTechnology().getName() : "required stack") + " prior to complex integration.");
                act.setReason(r.getDetectionReason());
                act.setPriority(MitigationPriority.HIGH);
                act.setEstimatedHours(12.0);
                act.setExpectedBenefit("Reduces implementation friction and prevents architecture rework.");
                act.setStatus(MitigationStatus.OPEN);
                newActions.add(mitigationActionRepository.save(act));
                existingTitles.add(act.getActionTitle().toLowerCase());
            }

            if (r.getCategory() == RiskCategory.SCHEDULE && r.getTitle().contains("Delayed") && !existingTitles.contains("recalibrate milestone timeline")) {
                RiskMitigationAction act = new RiskMitigationAction();
                act.setProject(project);
                act.setStudentProfile(profile);
                act.setRisk(r);
                act.setActionTitle("Recalibrate Milestone Timeline");
                act.setDescription("Reorder milestone tasks and push non-critical stretch deliverables past upcoming assessment deadlines.");
                act.setReason(r.getDetectionReason());
                act.setPriority(MitigationPriority.URGENT);
                act.setEstimatedHours(3.0);
                act.setExpectedBenefit("Guarantees timely submission of minimum viable prototype.");
                act.setStatus(MitigationStatus.OPEN);
                newActions.add(mitigationActionRepository.save(act));
                existingTitles.add(act.getActionTitle().toLowerCase());
            }

            if (r.getCategory() == RiskCategory.REQUIREMENT && r.getTitle().contains("Blocked") && !existingTitles.contains("resolve blocked task dependencies")) {
                RiskMitigationAction act = new RiskMitigationAction();
                act.setProject(project);
                act.setStudentProfile(profile);
                act.setRisk(r);
                act.setActionTitle("Resolve Blocked Task Dependencies");
                act.setDescription("Schedule a dedicated mentor consultation or pair-programming session to eliminate blocking environmental issues.");
                act.setReason(r.getDetectionReason());
                act.setPriority(MitigationPriority.URGENT);
                act.setEstimatedHours(4.0);
                act.setExpectedBenefit("Restores sprint momentum and unblocks dependent downstream tasks.");
                act.setStatus(MitigationStatus.OPEN);
                newActions.add(mitigationActionRepository.save(act));
                existingTitles.add(act.getActionTitle().toLowerCase());
            }

            if (r.getCategory() == RiskCategory.QUALITY && !existingTitles.contains("add automated integration testing suite")) {
                RiskMitigationAction act = new RiskMitigationAction();
                act.setProject(project);
                act.setStudentProfile(profile);
                act.setRisk(r);
                act.setActionTitle("Add Automated Integration Testing Suite");
                act.setDescription("Define test cases covering primary happy path and error handling for all core APIs/modules.");
                act.setReason(r.getDetectionReason());
                act.setPriority(MitigationPriority.MEDIUM);
                act.setEstimatedHours(8.0);
                act.setExpectedBenefit("Catches regression defects early and validates project acceptance criteria.");
                act.setStatus(MitigationStatus.OPEN);
                newActions.add(mitigationActionRepository.save(act));
                existingTitles.add(act.getActionTitle().toLowerCase());
            }
        }

        List<RiskMitigationAction> allOpen = new ArrayList<>(existingActions);
        allOpen.addAll(newActions);
        return allOpen;
    }

    // ─── Progress Snapshot Recording ──────────────────────────────────────────

    private void recordProgressSnapshot(Project project, StudentProfile profile, List<ProjectMilestone> milestones, List<ProjectTask> tasks, double riskScore) {
        LocalDate today = LocalDate.now();
        ProjectProgressSnapshot snapshot = (profile != null
                ? snapshotRepository.findByProjectIdAndStudentProfileIdAndSnapshotDate(project.getId(), profile.getId(), today)
                : snapshotRepository.findByProjectIdAndSnapshotDate(project.getId(), today))
                .orElseGet(() -> {
                    ProjectProgressSnapshot s = new ProjectProgressSnapshot();
                    s.setProject(project);
                    s.setStudentProfile(profile);
                    s.setSnapshotDate(today);
                    return s;
                });

        int totalTasks = tasks.size();
        int completedTasks = (int) tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        int pendingTasks = totalTasks - completedTasks;
        int overdueTasks = (int) tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(today)).count();
        int blockedTasks = (int) tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked()) || t.getStatus() == TaskStatus.BLOCKED).count();
        int delayedMilestones = (int) milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.DELAYED || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(today))).count();

        Double plannedEffort = tasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        Double actualEffort = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();

        double completionPct = totalTasks > 0 ? Math.round(((double) completedTasks / totalTasks) * 1000.0) / 10.0 : 0.0;

        snapshot.setCompletionPercentage(completionPct);
        snapshot.setTotalTasks(totalTasks);
        snapshot.setCompletedTasks(completedTasks);
        snapshot.setPendingTasks(pendingTasks);
        snapshot.setOverdueTasks(overdueTasks);
        snapshot.setBlockedTasks(blockedTasks);
        snapshot.setDelayedMilestones(delayedMilestones);
        snapshot.setPlannedEffortHours(Math.round(plannedEffort * 10.0) / 10.0);
        snapshot.setActualEffortHours(Math.round(actualEffort * 10.0) / 10.0);
        snapshot.setCurrentRiskScore(riskScore);

        snapshotRepository.save(snapshot);
    }

    // ─── Query & Mutation APIs ────────────────────────────────────────────────

    @Transactional
    public RiskAssessmentResponse getLatestRiskAssessment(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        Optional<ProjectRiskAssessment> latest = profile != null
                ? assessmentRepository.findFirstByProjectIdAndStudentProfileIdOrderByAssessedAtDesc(project.getId(), profile.getId())
                : assessmentRepository.findFirstByProjectIdOrderByAssessedAtDesc(project.getId());

        if (latest.isPresent()) {
            ProjectRiskAssessment assessment = latest.get();
            List<ProjectRisk> risks = profile != null
                    ? riskRepository.findByProjectIdAndStudentProfileIdOrderByDetectedAtDesc(projectId, profile.getId())
                    : riskRepository.findByProjectIdOrderByDetectedAtDesc(projectId);
            List<EarlyWarning> warnings = profile != null
                    ? earlyWarningRepository.findByProjectIdAndStudentProfileIdAndIsResolvedFalseOrderByDetectedAtDesc(projectId, profile.getId())
                    : earlyWarningRepository.findByProjectIdAndIsResolvedFalseOrderByDetectedAtDesc(projectId);
            List<RiskMitigationAction> mitigations = profile != null
                    ? mitigationActionRepository.findByProjectIdAndStudentProfileIdOrderByPriorityDescCreatedAtDesc(projectId, profile.getId())
                    : mitigationActionRepository.findByProjectIdOrderByPriorityDescCreatedAtDesc(projectId);
            return assembleRiskAssessmentResponse(assessment, risks, warnings, mitigations);
        }

        // Run fresh assessment if none exists yet
        return assessProjectRisk(username, projectId);
    }

    @Transactional(readOnly = true)
    public List<ProjectRiskResponse> getProjectRisks(String username, Long projectId, String status, String category) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<ProjectRisk> risks = profile != null
                ? riskRepository.findByProjectIdAndStudentProfileIdOrderByDetectedAtDesc(project.getId(), profile.getId())
                : riskRepository.findByProjectIdOrderByDetectedAtDesc(project.getId());

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            try {
                RiskStatus riskStatus = RiskStatus.valueOf(status.trim().toUpperCase());
                risks = risks.stream().filter(r -> r.getStatus() == riskStatus).collect(Collectors.toList());
            } catch (IllegalArgumentException ignored) {}
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            try {
                RiskCategory riskCat = RiskCategory.valueOf(category.trim().toUpperCase());
                risks = risks.stream().filter(r -> r.getCategory() == riskCat).collect(Collectors.toList());
            } catch (IllegalArgumentException ignored) {}
        }

        return risks.stream().map(this::mapToRiskResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EarlyWarningResponse> getProjectEarlyWarnings(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<EarlyWarning> warnings = profile != null
                ? earlyWarningRepository.findByProjectIdAndStudentProfileIdOrderByDetectedAtDesc(project.getId(), profile.getId())
                : earlyWarningRepository.findByProjectIdOrderByDetectedAtDesc(project.getId());

        return warnings.stream()
                .map(this::mapToEarlyWarningResponse)
                .collect(Collectors.toList());
    }

    public EarlyWarningResponse acknowledgeEarlyWarning(String username, Long warningId) {
        User user = executionService.getUser(username);
        EarlyWarning warning = earlyWarningRepository.findById(warningId)
                .orElseThrow(() -> new ResourceNotFoundException("Early warning not found with id: " + warningId));

        validateWarningAccess(warning, user);
        warning.setIsAcknowledged(true);
        EarlyWarning saved = earlyWarningRepository.save(warning);
        return mapToEarlyWarningResponse(saved);
    }

    public EarlyWarningResponse resolveEarlyWarning(String username, Long warningId) {
        User user = executionService.getUser(username);
        EarlyWarning warning = earlyWarningRepository.findById(warningId)
                .orElseThrow(() -> new ResourceNotFoundException("Early warning not found with id: " + warningId));

        validateWarningAccess(warning, user);
        warning.setIsResolved(true);
        warning.setResolvedAt(LocalDateTime.now());
        EarlyWarning saved = earlyWarningRepository.save(warning);
        return mapToEarlyWarningResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MitigationActionResponse> getMitigationActions(String username, Long projectId, String status) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<RiskMitigationAction> actions = profile != null
                ? mitigationActionRepository.findByProjectIdAndStudentProfileIdOrderByPriorityDescCreatedAtDesc(project.getId(), profile.getId())
                : mitigationActionRepository.findByProjectIdOrderByPriorityDescCreatedAtDesc(project.getId());
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            try {
                MitigationStatus mitStatus = MitigationStatus.valueOf(status.trim().toUpperCase());
                actions = actions.stream().filter(a -> a.getStatus() == mitStatus).collect(Collectors.toList());
            } catch (IllegalArgumentException ignored) {}
        }

        return actions.stream().map(this::mapToMitigationResponse).collect(Collectors.toList());
    }

    public MitigationActionResponse createCustomMitigationAction(String username, Long riskId, MitigationActionRequest request) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);

        ProjectRisk risk = riskRepository.findById(riskId)
                .orElseThrow(() -> new ResourceNotFoundException("Risk not found with id: " + riskId));

        if (!risk.getStudentProfile().getId().equals(profile.getId()) && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("You do not own risk " + riskId);
        }

        RiskMitigationAction action = new RiskMitigationAction();
        action.setProject(risk.getProject());
        action.setStudentProfile(profile);
        action.setRisk(risk);
        action.setActionTitle(request.getActionTitle().trim());
        action.setDescription(request.getDescription());
        action.setReason(request.getReason() != null ? request.getReason() : risk.getDetectionReason());
        action.setPriority(request.getPriority() != null ? request.getPriority() : MitigationPriority.MEDIUM);
        action.setEstimatedHours(request.getEstimatedHours());
        action.setExpectedBenefit(request.getExpectedBenefit());
        action.setStatus(request.getStatus() != null ? request.getStatus() : MitigationStatus.OPEN);

        RiskMitigationAction saved = mitigationActionRepository.save(action);
        return mapToMitigationResponse(saved);
    }

    public MitigationActionResponse updateMitigationAction(String username, Long actionId, MitigationActionRequest request) {
        User user = executionService.getUser(username);
        RiskMitigationAction action = mitigationActionRepository.findById(actionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mitigation action not found with id: " + actionId));

        if (user.getRole() != Role.ADMIN) {
            StudentProfile profile = executionService.resolveStudentProfile(user);
            if (!action.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("Access denied: You do not own action " + actionId);
            }
        }

        if (request.getActionTitle() != null && !request.getActionTitle().isBlank()) {
            action.setActionTitle(request.getActionTitle().trim());
        }
        if (request.getDescription() != null) {
            action.setDescription(request.getDescription());
        }
        if (request.getPriority() != null) {
            action.setPriority(request.getPriority());
        }
        if (request.getStatus() != null) {
            action.setStatus(request.getStatus());
            if (request.getStatus() == MitigationStatus.COMPLETED) {
                action.setCompletedDate(LocalDate.now());
            }
        }
        if (request.getEstimatedHours() != null) {
            action.setEstimatedHours(request.getEstimatedHours());
        }
        if (request.getExpectedBenefit() != null) {
            action.setExpectedBenefit(request.getExpectedBenefit());
        }

        RiskMitigationAction updated = mitigationActionRepository.save(action);
        return mapToMitigationResponse(updated);
    }

    // ─── Admin Risk Overview ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AdminRiskOverviewResponse getAdminRiskOverview(String username) {
        User user = executionService.getUser(username);
        if (user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Admin authorization required.");
        }

        AdminRiskOverviewResponse res = new AdminRiskOverviewResponse();

        long totalProjects = projectRepository.count();
        long activeRisks = riskRepository.countByProjectIdAndStatus(null, RiskStatus.ACTIVE);
        long criticalWarnings = earlyWarningRepository.countByIsResolvedFalseAndSeverity(RiskSeverity.CRITICAL);
        long delayedMilestones = milestoneRepository.countByProjectIdAndStatus(null, MilestoneStatus.DELAYED);

        LocalDate today = LocalDate.now();
        List<ProjectMilestone> allMilestones = milestoneRepository.findAll();
        List<ProjectTask> allTasks = taskRepository.findAll();

        long globalNoDueMilestones = allMilestones.stream().filter(m -> m.getDueDate() == null).count();
        long globalDelayedMilestones = allMilestones.stream()
                .filter(m -> m.getStatus() == MilestoneStatus.DELAYED
                        || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(today)))
                .count();
        long globalNoDueTasks = allTasks.stream().filter(t -> t.getDueDate() == null).count();
        long globalOverdueTasks = allTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(today))
                .count();

        res.setTotalProjectsTracked(totalProjects);
        res.setTotalActiveRisks(activeRisks);
        res.setTotalCriticalWarnings(criticalWarnings);
        res.setTotalDelayedMilestones(Math.max(delayedMilestones, globalDelayedMilestones));

        // Breakdown by severity
        Map<String, Long> severityCounts = new LinkedHashMap<>();
        severityCounts.put("LOW", riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.LOW));
        severityCounts.put("MEDIUM", riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.MEDIUM));
        severityCounts.put("HIGH", riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.HIGH));
        severityCounts.put("CRITICAL", riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.CRITICAL));
        res.setRisksBySeverity(severityCounts);

        // Breakdown by category
        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        for (Object[] row : riskRepository.countActiveRisksByCategory()) {
            if (row[0] != null) {
                categoryCounts.put(row[0].toString(), (Long) row[1]);
            }
        }
        res.setRisksByCategory(categoryCounts);

        // High Risk Projects Summary
        List<ProjectRiskAssessment> allAssessments = assessmentRepository.findAll();
        Map<Long, ProjectRiskAssessment> latestPerProject = new HashMap<>();
        for (ProjectRiskAssessment a : allAssessments) {
            if (a.getProject() == null) continue;
            Long pid = a.getProject().getId();
            if (!latestPerProject.containsKey(pid)
                    || (a.getAssessedAt() != null && latestPerProject.get(pid).getAssessedAt() != null
                        && a.getAssessedAt().isAfter(latestPerProject.get(pid).getAssessedAt()))) {
                latestPerProject.put(pid, a);
            }
        }

        long perProjectNoDueMilestones = 0;
        long perProjectNoDueTasks = 0;
        long perProjectOverdueTasks = 0;

        List<AdminRiskOverviewResponse.HighRiskProjectSummary> highRiskProjects = new ArrayList<>();
        for (ProjectRiskAssessment a : latestPerProject.values()) {
            if (a.getOverallRiskScore() != null && a.getOverallRiskScore() >= 45.0) {
                AdminRiskOverviewResponse.HighRiskProjectSummary summary = new AdminRiskOverviewResponse.HighRiskProjectSummary();
                Long projectId = a.getProject().getId();
                Long studentProfileId = a.getStudentProfile() != null ? a.getStudentProfile().getId() : null;

                summary.setProjectId(projectId);
                summary.setProjectTitle(a.getProject().getTitle());
                summary.setStudentProfileId(studentProfileId);
                summary.setStudentName(a.getStudentProfile() != null && a.getStudentProfile().getUser() != null
                        ? a.getStudentProfile().getUser().getUsername()
                        : "Unknown");
                summary.setOverallRiskScore(a.getOverallRiskScore());
                summary.setRiskLevel(a.getRiskLevel() != null ? a.getRiskLevel().name() : "UNKNOWN");

                List<ProjectMilestone> projectMilestones = studentProfileId != null
                        ? milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(projectId, studentProfileId)
                        : milestoneRepository.findByProjectIdOrderByOrderIndexAsc(projectId);
                List<ProjectTask> projectTasks = studentProfileId != null
                        ? taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, studentProfileId)
                        : taskRepository.findByProjectIdOrderByDueDateAsc(projectId);

                long delayedFromStatus = milestoneRepository.countByProjectIdAndStatus(projectId, MilestoneStatus.DELAYED);
                long delayedFromList = projectMilestones.stream()
                        .filter(m -> m.getStatus() == MilestoneStatus.DELAYED
                                || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(today)))
                        .count();
                long delayed = Math.max(delayedFromStatus, delayedFromList);

                long overdueFromQuery = taskRepository.findOverdueTasks(projectId, today).size();
                long overdueFromList = projectTasks.stream()
                        .filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(today))
                        .count();
                long overdue = Math.max(overdueFromQuery, overdueFromList);

                long noDueMilestones = projectMilestones.stream().filter(m -> m.getDueDate() == null).count();
                long noDueTasks = projectTasks.stream().filter(t -> t.getDueDate() == null).count();
                long risksCount = riskRepository.countByProjectIdAndStatus(projectId, RiskStatus.ACTIVE);
                double completionPct = projectTasks.isEmpty() ? 0.0
                        : Math.round((projectTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count() * 100.0 / projectTasks.size()) * 10.0) / 10.0;

                perProjectNoDueMilestones += noDueMilestones;
                perProjectNoDueTasks += noDueTasks;
                perProjectOverdueTasks += overdue;

                summary.setCompletionPercentage(completionPct);
                summary.setDelayedMilestonesCount((int) delayed);
                summary.setOverdueTasksCount((int) overdue);
                summary.setNoDueDateMilestonesCount((int) noDueMilestones);
                summary.setNoDueDateTasksCount((int) noDueTasks);
                summary.setActiveRisksCount((int) risksCount);

                highRiskProjects.add(summary);
            }
        }

        long finalNoDueMilestones = Math.max(globalNoDueMilestones, perProjectNoDueMilestones);
        long finalNoDueTasks = Math.max(globalNoDueTasks, perProjectNoDueTasks);
        long finalOverdueTasks = Math.max(globalOverdueTasks, perProjectOverdueTasks);

        res.setTotalOverdueTasks(finalOverdueTasks);
        res.setTotalNoDueDateMilestones(finalNoDueMilestones);
        res.setTotalNoDueDateTasks(finalNoDueTasks);

        if (totalProjects == 0 && activeRisks == 0 && highRiskProjects.isEmpty()) {
            res.setStatusMessage("No tracked projects or risk records found.");
        } else if (activeRisks == 0 && highRiskProjects.isEmpty()) {
            res.setStatusMessage("No active risks or high-risk projects recorded yet.");
        } else if (finalNoDueMilestones > 0 || finalNoDueTasks > 0) {
            res.setStatusMessage(String.format("%d milestone(s) and %d task(s) have no due date assigned.",
                    finalNoDueMilestones, finalNoDueTasks));
        } else {
            res.setStatusMessage("Risk statistics are up to date.");
        }

        highRiskProjects.sort(Comparator.comparing(AdminRiskOverviewResponse.HighRiskProjectSummary::getOverallRiskScore).reversed());
        res.setHighRiskProjects(highRiskProjects);

        return res;
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private StudentProfile resolveProfileForProject(Long projectId, User user) {
        if (user.getRole() == Role.ADMIN) {
            Project p = projectRepository.findById(projectId).orElse(null);
            if (p != null && p.getStudentProfile() != null) {
                return p.getStudentProfile();
            }
            List<StudentProfile> all = studentProfileRepository.findAll();
            if (!all.isEmpty()) return all.get(0);
        }
        return executionService.resolveStudentProfile(user);
    }

    private void validateWarningAccess(EarlyWarning warning, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile profile = executionService.resolveStudentProfile(user);
        if (!warning.getStudentProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("Access denied: You do not own warning " + warning.getId());
        }
    }

    private RiskSeverity scoreToSeverity(double score) {
        if (score >= 75.0) return RiskSeverity.CRITICAL;
        if (score >= 50.0) return RiskSeverity.HIGH;
        if (score >= 25.0) return RiskSeverity.MEDIUM;
        return RiskSeverity.LOW;
    }

    private String buildExplainableReasoning(double schedule, double tech, double resource, double req, double quality,
                                            List<ProjectMilestone> milestones, List<ProjectTask> tasks, Double skillGap, double hoursPerWeek) {
        StringBuilder sb = new StringBuilder();

        sb.append(String.format("Risk Score Breakdown: Schedule (%.1f/100, 30%% wt), Technical (%.1f/100, 25%% wt), Resource (%.1f/100, 15%% wt), Requirement (%.1f/100, 15%% wt), Quality (%.1f/100, 15%% wt). ",
                schedule, tech, resource, req, quality));

        boolean hasExecutionData = (!milestones.isEmpty() || !tasks.isEmpty());
        if (!hasExecutionData) {
            sb.append("⚠️ Insufficient Execution Data: No milestones or tasks defined yet for this project. Schedule, resource velocity, and execution quality reflect baseline profile and complexity assumptions. Establish a work breakdown schedule with milestones and tasks to activate real-time progress tracking and delay detection.");
            return sb.toString();
        }

        long overdue = tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now())).count();
        long blocked = tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked()) || t.getStatus() == TaskStatus.BLOCKED).count();
        long delayed = milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.DELAYED || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(LocalDate.now()))).count();

        List<String> keyDrivers = new ArrayList<>();
        if (delayed > 0) keyDrivers.add(delayed + " delayed milestone(s)");
        if (overdue > 0) keyDrivers.add(overdue + " overdue task(s)");
        if (blocked > 0) keyDrivers.add(blocked + " blocked task(s)");
        if (skillGap != null && skillGap >= 12.0) keyDrivers.add(String.format("significant skill gap (%.1f/25.0)", skillGap));

        if (!keyDrivers.isEmpty()) {
            sb.append("Key risk drivers: ").append(String.join(", ", keyDrivers)).append(". ");
        } else {
            sb.append("Project execution is progressing within normal variance boundaries. ");
        }

        return sb.toString();
    }

    private RiskAssessmentResponse assembleRiskAssessmentResponse(ProjectRiskAssessment a, List<ProjectRisk> risks, List<EarlyWarning> warnings, List<RiskMitigationAction> mitigations) {
        RiskAssessmentResponse res = new RiskAssessmentResponse();
        res.setId(a.getId());
        res.setProjectId(a.getProject().getId());
        res.setProjectTitle(a.getProject().getTitle());
        res.setOverallRiskScore(a.getOverallRiskScore());
        res.setRiskLevel(a.getRiskLevel());
        res.setScheduleRiskScore(a.getScheduleRiskScore());
        res.setTechnicalRiskScore(a.getTechnicalRiskScore());
        res.setResourceRiskScore(a.getResourceRiskScore());
        res.setRequirementRiskScore(a.getRequirementRiskScore());
        res.setQualityRiskScore(a.getQualityRiskScore());
        res.setExplanation(a.getExplanation());
        res.setAssessmentType(a.getAssessmentType());
        res.setMlModelVersion(a.getMlModelVersion());
        res.setAssessedAt(a.getAssessedAt());

        res.setActiveRisksCount(risks.size());
        res.setCriticalWarningsCount((int) warnings.stream().filter(w -> w.getSeverity() == RiskSeverity.CRITICAL && !Boolean.TRUE.equals(w.getIsResolved())).count());

        res.setIdentifiedRisks(risks.stream().filter(Objects::nonNull).map(this::mapToRiskResponse).collect(Collectors.toList()));
        res.setActiveWarnings(warnings.stream().filter(Objects::nonNull).map(this::mapToEarlyWarningResponse).collect(Collectors.toList()));
        res.setRecommendedMitigations(mitigations.stream().filter(Objects::nonNull).map(this::mapToMitigationResponse).collect(Collectors.toList()));

        StudentProfile studentProf = a.getStudentProfile();
        boolean hasExecutionData = a.getProject() != null &&
                ((studentProf != null
                        ? !milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(a.getProject().getId(), studentProf.getId()).isEmpty()
                        : !milestoneRepository.findByProjectIdOrderByOrderIndexAsc(a.getProject().getId()).isEmpty())
                || (studentProf != null
                        ? !taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(a.getProject().getId(), studentProf.getId()).isEmpty()
                        : !taskRepository.findByProjectIdOrderByDueDateAsc(a.getProject().getId()).isEmpty()));

        res.setHasExecutionData(hasExecutionData);

        Map<String, Object> breakdown = new LinkedHashMap<>();
        breakdown.put("scheduleRiskWeight", "30%");
        breakdown.put("technicalRiskWeight", "25%");
        breakdown.put("resourceRiskWeight", "15%");
        breakdown.put("requirementRiskWeight", "15%");
        breakdown.put("qualityRiskWeight", "15%");
        breakdown.put("hasExecutionData", hasExecutionData);
        breakdown.put("dataConfidence", hasExecutionData ? "HIGH" : "INSUFFICIENT_EXECUTION_DATA");
        res.setBreakdown(breakdown);

        return res;
    }

    private ProjectRiskResponse mapToRiskResponse(ProjectRisk r) {
        ProjectRiskResponse res = new ProjectRiskResponse();
        res.setId(r.getId());
        res.setProjectId(r.getProject().getId());
        res.setProjectTitle(r.getProject().getTitle());
        if (r.getMilestone() != null) {
            res.setMilestoneId(r.getMilestone().getId());
            res.setMilestoneTitle(r.getMilestone().getTitle());
        }
        if (r.getTask() != null) {
            res.setTaskId(r.getTask().getId());
            res.setTaskTitle(r.getTask().getTitle());
        }
        res.setTitle(r.getTitle());
        res.setCategory(r.getCategory());
        res.setDescription(r.getDescription());
        res.setSeverity(r.getSeverity());
        res.setLikelihood(r.getLikelihood());
        res.setImpact(r.getImpact());
        res.setDetectionReason(r.getDetectionReason());
        res.setSupportingEvidence(r.getSupportingEvidence());
        res.setRecommendedMitigation(r.getRecommendedMitigation());
        res.setStatus(r.getStatus());
        res.setDetectedAt(r.getDetectedAt());
        res.setResolvedAt(r.getResolvedAt());
        return res;
    }

    private EarlyWarningResponse mapToEarlyWarningResponse(EarlyWarning w) {
        EarlyWarningResponse res = new EarlyWarningResponse();
        res.setId(w.getId());
        if (w.getProject() != null) {
            res.setProjectId(w.getProject().getId());
            res.setProjectTitle(w.getProject().getTitle());
        }
        res.setTitle(w.getTitle());
        res.setCategory(w.getCategory());
        res.setSeverity(w.getSeverity());
        res.setTriggerReason(w.getTriggerReason());
        res.setSupportingData(w.getSupportingData());
        res.setRecommendedAction(w.getRecommendedAction());
        res.setIsResolved(w.getIsResolved());
        res.setIsAcknowledged(w.getIsAcknowledged());
        res.setDetectedAt(w.getDetectedAt());
        res.setResolvedAt(w.getResolvedAt());
        return res;
    }

    private MitigationActionResponse mapToMitigationResponse(RiskMitigationAction a) {
        if (a == null) return null;
        MitigationActionResponse res = new MitigationActionResponse();
        res.setId(a.getId());
        if (a.getProject() != null) {
            res.setProjectId(a.getProject().getId());
            res.setProjectTitle(a.getProject().getTitle());
        }
        if (a.getRisk() != null) {
            res.setRiskId(a.getRisk().getId());
            res.setRiskTitle(a.getRisk().getTitle());
        }
        res.setActionTitle(a.getActionTitle());
        res.setDescription(a.getDescription());
        res.setReason(a.getReason());
        res.setPriority(a.getPriority());
        res.setEstimatedHours(a.getEstimatedHours());
        res.setExpectedBenefit(a.getExpectedBenefit());
        res.setStatus(a.getStatus());
        res.setAssignedDate(a.getAssignedDate());
        res.setCompletedDate(a.getCompletedDate());
        res.setCreatedAt(a.getCreatedAt());
        res.setUpdatedAt(a.getUpdatedAt());
        return res;
    }
}
