package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.readiness.*;
import com.projectguard.dto.traceability.TraceabilitySummaryResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 24 — Unified Project Readiness Report Service.
 * Aggregates persisted results from Phases 7, 10, 11, 13, 14, 15, 20, 21, 22, and 23
 * into an auditable readiness verdict (PROJECT_READY, PROJECT_READY_WITH_IMPROVEMENTS,
 * NOT_READY, or INSUFFICIENT_DATA).
 * Missing evidence stays INSUFFICIENT_DATA and is never silently coerced to 0 or 100.
 */
@Service
@Transactional
public class ProjectReadinessReportService {

    private final ReadinessReportConfigRepository configRepository;
    private final ProjectReadinessReportRepository reportRepository;
    private final StudentProjectRecommendationRepository recommendationRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ProjectEffortEstimationRepository effortEstimationRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectRiskAssessmentRepository riskAssessmentRepository;
    private final ProjectRiskRepository riskRepository;
    private final RequirementChangeRequestRepository changeRequestRepository;
    private final ProjectQualityEvaluationRepository qualityEvaluationRepository;
    private final ProjectDefensePrepRepository defensePrepRepository;
    private final MlModelService mlModelService;
    private final TraceabilityService traceabilityService;
    private final ProjectExecutionService executionService;
    private final PlatformAuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public ProjectReadinessReportService(ReadinessReportConfigRepository configRepository,
                                         ProjectReadinessReportRepository reportRepository,
                                         StudentProjectRecommendationRepository recommendationRepository,
                                         ProjectTechValidationRepository techValidationRepository,
                                         ProjectEffortEstimationRepository effortEstimationRepository,
                                         ProjectMilestoneRepository milestoneRepository,
                                         ProjectTaskRepository taskRepository,
                                         ProjectRiskAssessmentRepository riskAssessmentRepository,
                                         ProjectRiskRepository riskRepository,
                                         RequirementChangeRequestRepository changeRequestRepository,
                                         ProjectQualityEvaluationRepository qualityEvaluationRepository,
                                         ProjectDefensePrepRepository defensePrepRepository,
                                         MlModelService mlModelService,
                                         TraceabilityService traceabilityService,
                                         ProjectExecutionService executionService,
                                         PlatformAuditLogRepository auditLogRepository,
                                         ObjectMapper objectMapper) {
        this.configRepository = configRepository;
        this.reportRepository = reportRepository;
        this.recommendationRepository = recommendationRepository;
        this.techValidationRepository = techValidationRepository;
        this.effortEstimationRepository = effortEstimationRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.riskRepository = riskRepository;
        this.changeRequestRepository = changeRequestRepository;
        this.qualityEvaluationRepository = qualityEvaluationRepository;
        this.defensePrepRepository = defensePrepRepository;
        this.mlModelService = mlModelService;
        this.traceabilityService = traceabilityService;
        this.executionService = executionService;
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    // ─── Admin Config Management ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public ReadinessReportConfigDto getActiveConfig() {
        return toConfigDto(configRepository.findTopByIsActiveTrueOrderByUpdatedAtDesc()
                .orElseGet(this::buildDefaultConfig));
    }

    public ReadinessReportConfigDto updateConfig(String adminUsername, ReadinessReportConfigDto dto) {
        double sum = safe(dto.getFeasibilityWeight()) + safe(dto.getSkillReadinessWeight())
                + safe(dto.getTechFitWeight()) + safe(dto.getTimelineReadinessWeight())
                + safe(dto.getRiskStatusWeight()) + safe(dto.getReqCoverageWeight())
                + safe(dto.getTraceabilityWeight()) + safe(dto.getQualityWeight())
                + safe(dto.getDefenseWeight());
        if (Math.abs(sum - 100.0) > 0.01) {
            throw new BadRequestException("Readiness weights must sum to 100.0 (currently " + sum + ").");
        }
        ReadinessReportConfig cfg = getOrSeedDefaultConfig();
        cfg.setFeasibilityWeight(safe(dto.getFeasibilityWeight()));
        cfg.setSkillReadinessWeight(safe(dto.getSkillReadinessWeight()));
        cfg.setTechFitWeight(safe(dto.getTechFitWeight()));
        cfg.setTimelineReadinessWeight(safe(dto.getTimelineReadinessWeight()));
        cfg.setRiskStatusWeight(safe(dto.getRiskStatusWeight()));
        cfg.setReqCoverageWeight(safe(dto.getReqCoverageWeight()));
        cfg.setTraceabilityWeight(safe(dto.getTraceabilityWeight()));
        cfg.setQualityWeight(safe(dto.getQualityWeight()));
        cfg.setDefenseWeight(safe(dto.getDefenseWeight()));
        if (dto.getReadyThreshold() != null) cfg.setReadyThreshold(dto.getReadyThreshold());
        if (dto.getImprovementsThreshold() != null) cfg.setImprovementsThreshold(dto.getImprovementsThreshold());
        if (dto.getMinimumRequiredDimensions() != null) cfg.setMinimumRequiredDimensions(dto.getMinimumRequiredDimensions());
        cfg.setUpdatedByUsername(adminUsername);

        ReadinessReportConfig saved = configRepository.save(cfg);
        logAudit(adminUsername, "UPDATE_READINESS_CONFIG", "Updated readiness report thresholds/weights");
        return toConfigDto(saved);
    }

    // ─── Report Generation & History ──────────────────────────────────────────

    public ProjectReadinessReportDto generateReport(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);
        ReadinessReportConfig cfg = getOrSeedDefaultConfig();

        List<RequirementChangeRequest> changes = changeRequestRepository
                .findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(projectId, profile.getId());
        LocalDateTime latestApprovedChangeAt = changes.stream()
                .filter(c -> c.getStatus() == ChangeRequestStatus.APPROVED || c.getStatus() == ChangeRequestStatus.APPLIED)
                .map(RequirementChangeRequest::getReviewedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo).orElse(null);

        List<ReadinessDimensionDto> dimensions = new ArrayList<>();
        List<String> blockers = new ArrayList<>();
        List<String> missingEvidence = new ArrayList<>();
        List<String> actions = new ArrayList<>();
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();

        // 1. Phase 10: Feasibility Prediction (ML Service gated at >=50 two-class records)
        ReadinessDimensionDto feasDim = buildFeasibilityDimension(username, projectId, cfg.getFeasibilityWeight(), missingEvidence, actions);
        dimensions.add(feasDim);

        // 2. Phase 7 & 8: Skill Readiness
        ReadinessDimensionDto skillDim = buildSkillDimension(profile.getId(), projectId, cfg.getSkillReadinessWeight(), missingEvidence, actions);
        dimensions.add(skillDim);

        // 3. Phase 13: Technology Fit
        ReadinessDimensionDto techDim = buildTechDimension(projectId, profile.getId(), cfg.getTechFitWeight(), latestApprovedChangeAt, missingEvidence, blockers, actions);
        dimensions.add(techDim);

        // 4. Phase 14 & 15: Timeline Readiness
        ReadinessDimensionDto timelineDim = buildTimelineDimension(projectId, profile.getId(), cfg.getTimelineReadinessWeight(), latestApprovedChangeAt, missingEvidence, blockers, actions);
        dimensions.add(timelineDim);

        // 5. Phase 11: Risk Status
        ReadinessDimensionDto riskDim = buildRiskDimension(projectId, profile.getId(), cfg.getRiskStatusWeight(), missingEvidence, blockers, actions);
        dimensions.add(riskDim);

        // 6. Phase 20 & 21: Requirement Coverage + Change Impact Health
        TraceabilitySummaryResponse trace = traceabilityService.computeSummary(project, profile);
        ReadinessDimensionDto reqDim = buildRequirementDimension(trace, changes, cfg.getReqCoverageWeight(), missingEvidence, blockers, actions);
        dimensions.add(reqDim);

        // 7. Phase 21: Traceability Coverage
        ReadinessDimensionDto traceDim = buildTraceabilityDimension(trace, cfg.getTraceabilityWeight(), missingEvidence, actions);
        dimensions.add(traceDim);

        // 8. Phase 22: Overall Quality Evaluation
        ReadinessDimensionDto qualityDim = buildQualityDimension(projectId, profile.getId(), cfg.getQualityWeight(), latestApprovedChangeAt, missingEvidence, blockers, actions);
        dimensions.add(qualityDim);

        // 9. Phase 23/18: Defense Readiness
        ReadinessDimensionDto defenseDim = buildDefenseDimension(projectId, profile.getId(), cfg.getDefenseWeight(), missingEvidence, actions);
        dimensions.add(defenseDim);

        // Categorize strengths & weaknesses from available dimensions ONLY
        double weightedSum = 0.0;
        double availableWeightSum = 0.0;
        int availableCount = 0;
        int staleCount = 0;

        for (ReadinessDimensionDto d : dimensions) {
            if (d.isStale()) staleCount++;
            if (d.getScore() != null && !"INSUFFICIENT_DATA".equals(d.getStatus())) {
                availableCount++;
                weightedSum += d.getScore() * d.getWeight();
                availableWeightSum += d.getWeight();
                if (d.getScore() >= 80.0 && !d.isStale()) {
                    strengths.add(d.getDimensionName() + " (" + d.getScore() + "%) — " + d.getSummary());
                } else if (d.getScore() < 65.0) {
                    weaknesses.add(d.getDimensionName() + " (" + d.getScore() + "%) — " + d.getSummary());
                }
            }
        }

        Double overallScore = availableWeightSum > 0.0 ? round1(weightedSum / availableWeightSum) : null;

        // Strict verdict rules — never mask INSUFFICIENT_DATA!
        ReadinessVerdict verdict;
        String finalExplanation;
        if (availableCount < cfg.getMinimumRequiredDimensions() || overallScore == null) {
            verdict = ReadinessVerdict.INSUFFICIENT_DATA;
            finalExplanation = String.format(
                    "Insufficient persisted evidence: only %d of %d dimensions have data (minimum required: %d). Missing evidence: %s.",
                    availableCount, dimensions.size(), cfg.getMinimumRequiredDimensions(), String.join("; ", missingEvidence));
        } else if (!blockers.isEmpty() || overallScore < cfg.getImprovementsThreshold()) {
            verdict = ReadinessVerdict.NOT_READY;
            finalExplanation = String.format(
                    "Project is NOT READY (weighted score %.1f%%, %d critical blocker(s), %d missing dimension(s)). Resolve blockers before defense.",
                    overallScore, blockers.size(), missingEvidence.size());
        } else if (overallScore >= cfg.getReadyThreshold() && staleCount == 0 && missingEvidence.size() <= 1) {
            verdict = ReadinessVerdict.PROJECT_READY;
            finalExplanation = String.format(
                    "PROJECT READY with weighted readiness score %.1f%% across %d/%d evaluated dimensions and zero critical blockers.",
                    overallScore, availableCount, dimensions.size());
        } else {
            verdict = ReadinessVerdict.PROJECT_READY_WITH_IMPROVEMENTS;
            finalExplanation = String.format(
                    "PROJECT READY WITH IMPROVEMENTS (weighted score %.1f%% across %d/%d dimensions; %d stale, %d missing evidence item(s)). Address weaknesses/stale items for full readiness.",
                    overallScore, availableCount, dimensions.size(), staleCount, missingEvidence.size());
        }

        String methodology = String.format(
                "Documented weighted framework (config '%s'): ready >= %.0f%%, improvements >= %.0f%%, minDimensions=%d. " +
                "Available weight sum = %.1f%%; missing dimensions stay INSUFFICIENT_DATA and are excluded from the denominator.",
                cfg.getConfigName(), cfg.getReadyThreshold(), cfg.getImprovementsThreshold(),
                cfg.getMinimumRequiredDimensions(), availableWeightSum);

        Optional<ProjectReadinessReport> prevOpt = reportRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId());

        ProjectReadinessReport report = new ProjectReadinessReport();
        report.setProject(project);
        report.setStudentProfile(profile);
        report.setReportCode("PG-RPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        report.setFinalVerdict(verdict);
        report.setOverallWeightedScore(overallScore);
        report.setAvailableDimensionsCount(availableCount);
        report.setTotalDimensionsCount(dimensions.size());
        report.setStaleDimensionsCount(staleCount);
        report.setDimensionBreakdownJson(toJson(dimensions));
        report.setCriticalBlockersJson(toJson(blockers));
        report.setMissingEvidenceJson(toJson(missingEvidence));
        report.setRecommendedActionsJson(toJson(actions));
        report.setStrengthsJson(toJson(strengths));
        report.setWeaknessesJson(toJson(weaknesses));
        report.setFinalExplanation(finalExplanation);
        report.setMethodologyNotes(methodology);
        report.setGeneratedAt(LocalDateTime.now());

        ProjectReadinessReport saved = reportRepository.save(report);
        ProjectReadinessReportDto dto = mapToDto(saved, project, profile);
        if (prevOpt.isPresent() && prevOpt.get().getOverallWeightedScore() != null && overallScore != null) {
            dto.setScoreDeltaFromPrevious(round1(overallScore - prevOpt.get().getOverallWeightedScore()));
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public List<ProjectReadinessReportDto> getReportHistory(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        return reportRepository.findByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profile.getId())
                .stream().map(r -> mapToDto(r, project, profile)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProjectReadinessReportDto getReportById(String username, Long reportId) {
        User user = executionService.getUser(username);
        ProjectReadinessReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Readiness report not found: " + reportId));
        if (user.getRole() != Role.ADMIN) {
            StudentProfile profile = executionService.resolveStudentProfile(user);
            if (!report.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("Access denied: Report belongs to another student.");
            }
        }
        return mapToDto(report, report.getProject(), report.getStudentProfile());
    }

    @Transactional(readOnly = true)
    public ReadinessComparisonDto compareReports(String username, Long projectId) {
        List<ProjectReadinessReportDto> history = getReportHistory(username, projectId);
        if (history.isEmpty()) {
            throw new ResourceNotFoundException("No readiness reports generated yet for project " + projectId);
        }
        ReadinessComparisonDto cmp = new ReadinessComparisonDto();
        ProjectReadinessReportDto current = history.get(0);
        cmp.setCurrentReport(current);
        if (history.size() > 1) {
            ProjectReadinessReportDto prev = history.get(1);
            cmp.setPreviousReport(prev);
            if (current.getOverallWeightedScore() != null && prev.getOverallWeightedScore() != null) {
                cmp.setOverallScoreDelta(round1(current.getOverallWeightedScore() - prev.getOverallWeightedScore()));
            }
            Map<String, Double> prevScores = prev.getDimensions().stream()
                    .filter(d -> d.getScore() != null)
                    .collect(Collectors.toMap(ReadinessDimensionDto::getDimensionName, ReadinessDimensionDto::getScore, (a, b) -> a));
            List<String> diffs = new ArrayList<>();
            for (ReadinessDimensionDto d : current.getDimensions()) {
                Double old = prevScores.get(d.getDimensionName());
                if (d.getScore() != null && old != null && Math.abs(d.getScore() - old) >= 0.1) {
                    double delta = round1(d.getScore() - old);
                    diffs.add(d.getDimensionName() + ": " + old + "% -> " + d.getScore() + "% (" + (delta > 0 ? "+" : "") + delta + "%)");
                }
            }
            cmp.setDimensionChanges(diffs);
        }
        return cmp;
    }

    @Transactional(readOnly = true)
    public byte[] exportReportPdf(String username, Long reportId) {
        ProjectReadinessReportDto r = getReportById(username, reportId);
        List<String> lines = new ArrayList<>();
        lines.add("================================================================================");
        lines.add("Report Code: " + r.getReportCode() + "   |   Generated: " + r.getGeneratedAt());
        lines.add("Project: " + r.getProjectTitle() + " (ID #" + r.getProjectId() + ")");
        lines.add("Student: " + r.getStudentName() + " (@" + r.getStudentUsername() + ") | Branch: " + r.getEngineeringBranch());
        lines.add("Domain: " + r.getProjectDomain() + " | Tech Stack: " + String.join(", ", r.getTechnologies()));
        lines.add("--------------------------------------------------------------------------------");
        lines.add("FINAL VERDICT: " + r.getFinalVerdict()
                + (r.getOverallWeightedScore() != null ? "  (Weighted Score: " + r.getOverallWeightedScore() + "%)" : "  (Score: INSUFFICIENT DATA)"));
        lines.add("Dimensions Evaluated: " + r.getAvailableDimensionsCount() + "/" + r.getTotalDimensionsCount()
                + "  |  Stale Assessments: " + r.getStaleDimensionsCount());
        lines.add("Summary: " + r.getFinalExplanation());
        lines.add("");
        lines.add("--- DIMENSION BREAKDOWN ---");
        for (ReadinessDimensionDto d : r.getDimensions()) {
            lines.add(String.format("- %s [%s] | Score: %s | Weight: %.0f%% | Status: %s%s",
                    d.getDimensionName(), d.getPhaseSource(),
                    d.getScore() != null ? d.getScore() + "%" : "INSUFFICIENT_DATA",
                    d.getWeight(), d.getStatus(), d.isStale() ? " (STALE)" : ""));
            lines.add("  " + d.getSummary());
        }
        lines.add("");
        if (!r.getCriticalBlockers().isEmpty()) {
            lines.add("--- CRITICAL BLOCKERS ---");
            r.getCriticalBlockers().forEach(b -> lines.add("  * " + b));
        }
        if (!r.getMissingEvidence().isEmpty()) {
            lines.add("--- MISSING EVIDENCE ---");
            r.getMissingEvidence().forEach(m -> lines.add("  * " + m));
        }
        if (!r.getRecommendedActions().isEmpty()) {
            lines.add("--- RECOMMENDED ACTIONS ---");
            r.getRecommendedActions().forEach(a -> lines.add("  * " + a));
        }
        lines.add("");
        lines.add("--- METHODOLOGY ---");
        lines.add("  " + r.getMethodologyNotes());
        return PdfReportBuilder.buildPdf("PROJECTGUARD UNIFIED READINESS REPORT", lines);
    }

    // ─── Dimension Evaluators (No Fabricated Defaults) ────────────────────────

    private ReadinessDimensionDto buildFeasibilityDimension(String username, Long projectId, Double weight,
                                                            List<String> missing, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Feasibility Prediction");
        d.setPhaseSource("Phase 10 & 12 (ML)");
        d.setWeight(weight);
        try {
            var status = mlModelService.getModelStatus();
            if (status != null && status.isModelAvailable()) {
                var pred = mlModelService.predictProjectFeasibilityForStudent(username, projectId);
                Double prob = pred.getProbability();
                if (prob != null) {
                    double pct = prob <= 1.0 ? round1(prob * 100.0) : round1(prob);
                    d.setScore("FEASIBLE".equalsIgnoreCase(pred.getPrediction()) ? pct : round1(100.0 - pct));
                    d.setStatus("AVAILABLE");
                    d.setLastUpdatedAt(LocalDateTime.now());
                    d.setSummary("ML prediction: " + pred.getPrediction() + " (" + d.getScore() + "% feasibility confidence, " + pred.getAlgorithm() + ").");
                    return d;
                }
            }
        } catch (Exception ignored) {}

        d.setStatus("INSUFFICIENT_DATA");
        d.setScore(null);
        d.setSummary("Active trained ML model unavailable (requires >=50 verified two-class outcome records). Excluded from average without fabrication.");
        missing.add("Phase 10/12 ML Feasibility Prediction unavailable until model is trained.");
        actions.add("Continue collecting verified project outcomes to satisfy the 50-record two-class ML training gate.");
        return d;
    }

    private ReadinessDimensionDto buildSkillDimension(Long profileId, Long projectId, Double weight,
                                                      List<String> missing, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Skill Readiness");
        d.setPhaseSource("Phase 7 & 8");
        d.setWeight(weight);
        Optional<StudentProjectRecommendation> recOpt = recommendationRepository.findByStudentProfileIdAndProjectId(profileId, projectId);
        if (recOpt.isPresent() && (recOpt.get().getSkillFitScore() != null || recOpt.get().getMatchScore() != null)) {
            StudentProjectRecommendation rec = recOpt.get();
            double skillScore = rec.getSkillFitScore() != null ? round1(rec.getSkillFitScore()) : round1(rec.getMatchScore());
            d.setScore(skillScore);
            d.setStatus("AVAILABLE");
            d.setLastUpdatedAt(rec.getUpdatedAt());
            d.setSummary("Skill fit score: " + skillScore + "%. " + (rec.getIdentifiedGaps() != null ? "Gaps: " + rec.getIdentifiedGaps() : "Matched against student assessments."));
            if (skillScore < 65.0) actions.add("Complete Phase 17 Learning Assistant milestones to close identified skill gaps.");
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("No personalized recommendation/skill-gap record found for this project.");
            missing.add("Phase 7 Skill-Gap recommendation record missing for this project.");
            actions.add("Run Project Recommendations / Skill-Gap calculation on your profile.");
        }
        return d;
    }

    private ReadinessDimensionDto buildTechDimension(Long projectId, Long profileId, Double weight,
                                                     LocalDateTime latestChangeAt,
                                                     List<String> missing, List<String> blockers, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Technology Fit");
        d.setPhaseSource("Phase 13");
        d.setWeight(weight);
        Optional<ProjectTechValidation> opt = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(projectId, profileId);
        if (opt.isPresent()) {
            ProjectTechValidation tv = opt.get();
            d.setScore(round1(tv.getOverallScore()));
            d.setLastUpdatedAt(tv.getValidatedAt());
            boolean stale = latestChangeAt != null && tv.getValidatedAt().isBefore(latestChangeAt);
            d.setStale(stale);
            d.setStatus(stale ? "STALE" : "AVAILABLE");
            if (stale) {
                d.setStaleReason("An approved requirement change occurred after this technology validation.");
                actions.add("Re-run Phase 13 Technology Stack Validation after approved requirement changes.");
            }
            if (tv.getStatus() == TechValidationStatus.NEEDS_REVISION) {
                blockers.add("Phase 13 Tech Stack Validation status is NEEDS_REVISION (" + tv.getOverallScore() + "%).");
            }
            d.setSummary("Tech validation score: " + d.getScore() + "% (" + tv.getStatus() + ").");
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("No Phase 13 Technology Stack Validation executed yet.");
            missing.add("Phase 13 Technology Stack Validation missing.");
            actions.add("Run Phase 13 Technology Stack Validation.");
        }
        return d;
    }

    private ReadinessDimensionDto buildTimelineDimension(Long projectId, Long profileId, Double weight,
                                                         LocalDateTime latestChangeAt,
                                                         List<String> missing, List<String> blockers, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Timeline Readiness");
        d.setPhaseSource("Phase 14 & 15");
        d.setWeight(weight);
        Optional<ProjectEffortEstimation> estOpt = effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(projectId, profileId);
        List<ProjectTask> tasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, profileId);
        if (!tasks.isEmpty()) {
            long overdue = tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED
                    && t.getDueDate() != null && t.getDueDate().isBefore(java.time.LocalDate.now())).count();
            long blocked = tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked())).count();
            long completed = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
            double completionPct = ((double) completed / tasks.size()) * 100.0;
            double healthyPct = ((double) Math.max(0, tasks.size() - overdue - blocked) / tasks.size()) * 100.0;
            double score = round1(completionPct * 0.50 + healthyPct * 0.50);
            d.setScore(score);
            LocalDateTime updatedAt = estOpt.map(ProjectEffortEstimation::getEstimatedAt).orElse(LocalDateTime.now());
            d.setLastUpdatedAt(updatedAt);
            boolean stale = estOpt.isPresent() && latestChangeAt != null && estOpt.get().getEstimatedAt().isBefore(latestChangeAt);
            d.setStale(stale);
            d.setStatus(stale ? "STALE" : "AVAILABLE");
            if (stale) {
                d.setStaleReason("Approved change request occurred after latest effort estimation.");
                actions.add("Refresh Phase 14 Effort Estimation and Phase 15 Roadmap after approved requirement changes.");
            }
            if (overdue >= 3) blockers.add(overdue + " overdue roadmap task(s) threatening schedule delivery.");
            d.setSummary(String.format("%d/%d tasks completed, %d overdue, %d blocked.", completed, tasks.size(), overdue, blocked));
        } else {
            boolean stale = estOpt.isPresent() && latestChangeAt != null && estOpt.get().getEstimatedAt().isBefore(latestChangeAt);
            d.setStale(stale);
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            if (estOpt.isPresent()) {
                d.setLastUpdatedAt(estOpt.get().getEstimatedAt());
                d.setSummary("Effort estimation recorded, but no Phase 15 roadmap/execution tasks exist yet.");
                if (stale) d.setStaleReason("Approved change request occurred after latest effort estimation.");
                missing.add("Phase 15 Roadmap execution tasks missing.");
                actions.add("Generate and track Phase 15 Roadmap tasks to evaluate timeline readiness.");
            } else {
                d.setSummary("No Phase 14 Effort Estimation or Phase 15 Roadmap tasks generated.");
                missing.add("Phase 14 Effort Estimation & Phase 15 Roadmap missing.");
                actions.add("Generate Phase 14 Effort Estimation and Phase 15 Engineering Roadmap.");
            }
        }
        return d;
    }

    private ReadinessDimensionDto buildRiskDimension(Long projectId, Long profileId, Double weight,
                                                     List<String> missing, List<String> blockers, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Risk Status");
        d.setPhaseSource("Phase 11");
        d.setWeight(weight);
        Optional<ProjectRiskAssessment> riskOpt = riskAssessmentRepository
                .findFirstByProjectIdAndStudentProfileIdOrderByAssessedAtDesc(projectId, profileId);
        List<ProjectRisk> risks = riskRepository.findByProjectIdOrderByDetectedAtDesc(projectId);
        if (riskOpt.isPresent()) {
            ProjectRiskAssessment ra = riskOpt.get();
            double healthScore = round1(Math.max(0.0, 100.0 - ra.getOverallRiskScore()));
            d.setScore(healthScore);
            d.setStatus("AVAILABLE");
            d.setLastUpdatedAt(ra.getAssessedAt());
            long criticalActive = risks.stream().filter(r -> r.getStatus() == RiskStatus.ACTIVE && r.getSeverity() == RiskSeverity.CRITICAL).count();
            if (criticalActive > 0) {
                blockers.add(criticalActive + " active CRITICAL project risk(s) require mitigation.");
                actions.add("Resolve or mitigate CRITICAL active risks in Phase 11 Risk Dashboard.");
            }
            d.setSummary("Risk health: " + healthScore + "% (risk level=" + ra.getRiskLevel() + ", active CRITICAL risks=" + criticalActive + ").");
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("No Phase 11 Risk Assessment run yet.");
            missing.add("Phase 11 Risk Assessment missing.");
            actions.add("Run Phase 11 Risk Analysis.");
        }
        return d;
    }

    private ReadinessDimensionDto buildRequirementDimension(TraceabilitySummaryResponse trace,
                                                            List<RequirementChangeRequest> changes,
                                                            Double weight,
                                                            List<String> missing, List<String> blockers, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Requirement Coverage");
        d.setPhaseSource("Phase 20 & 21");
        d.setWeight(weight);
        long pendingCriticalChanges = changes.stream()
                .filter(c -> c.getStatus() == ChangeRequestStatus.PENDING_REVIEW
                        && (c.getImpactLevel() == ImpactLevel.CRITICAL || c.getImpactLevel() == ImpactLevel.HIGH))
                .count();
        if (trace.getTotalRequirementsCount() > 0) {
            double reqWithImpl = ((double) (trace.getTotalRequirementsCount() - trace.getMissingImplLinksCount())
                    / trace.getTotalRequirementsCount()) * 100.0;
            d.setScore(round1(reqWithImpl));
            d.setStatus("AVAILABLE");
            d.setLastUpdatedAt(LocalDateTime.now());
            if (pendingCriticalChanges > 0) {
                blockers.add(pendingCriticalChanges + " unapproved HIGH/CRITICAL requirement change request(s) pending review.");
                actions.add("Review pending Phase 20 requirement change requests.");
            }
            d.setSummary(String.format("%d requirements tracked (%d with implementation links; %d pending high-impact changes).",
                    trace.getTotalRequirementsCount(),
                    trace.getTotalRequirementsCount() - trace.getMissingImplLinksCount(),
                    pendingCriticalChanges));
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("No structured requirements registered for this project.");
            missing.add("Project requirements missing in Phase 20/21 registry.");
            actions.add("Define project requirements in Phase 21 Traceability.");
        }
        return d;
    }

    private ReadinessDimensionDto buildTraceabilityDimension(TraceabilitySummaryResponse trace, Double weight,
                                                             List<String> missing, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Traceability Coverage");
        d.setPhaseSource("Phase 21");
        d.setWeight(weight);
        if (!trace.isInsufficientData() && trace.getTotalRequirementsCount() > 0) {
            d.setScore(round1(trace.getOverallTraceabilityCoveragePercentage()));
            d.setStatus("AVAILABLE");
            d.setLastUpdatedAt(LocalDateTime.now());
            d.setSummary(String.format("%d/%d requirements fully traced R->D->I->T (%.1f%%); %d unverified link(s).",
                    trace.getFullyTracedRequirementsCount(), trace.getTotalRequirementsCount(),
                    trace.getOverallTraceabilityCoveragePercentage(), trace.getUnverifiedLinksCount()));
            if (d.getScore() < 80.0) {
                actions.add("Complete missing R->D->I->T links in Phase 21 Traceability Matrix.");
            } else if (trace.getUnverifiedLinksCount() > 0) {
                actions.add("Verify all unverified traceability links in Phase 21 Traceability Matrix.");
            }
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("Insufficient traceability artifacts to measure coverage.");
            missing.add("Phase 21 Traceability artifacts missing.");
        }
        return d;
    }

    private ReadinessDimensionDto buildQualityDimension(Long projectId, Long profileId, Double weight,
                                                        LocalDateTime latestChangeAt,
                                                        List<String> missing, List<String> blockers, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Overall Quality");
        d.setPhaseSource("Phase 18 & 22");
        d.setWeight(weight);
        Optional<ProjectQualityEvaluation> evalOpt = qualityEvaluationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEvaluatedAtDesc(projectId, profileId);
        if (evalOpt.isPresent()) {
            ProjectQualityEvaluation q = evalOpt.get();
            d.setScore(round1(q.getOverallQualityScore()));
            d.setLastUpdatedAt(q.getEvaluatedAt());
            boolean stale = latestChangeAt != null && q.getEvaluatedAt().isBefore(latestChangeAt);
            d.setStale(stale);
            d.setStatus(stale ? "STALE" : "AVAILABLE");
            if (stale) {
                d.setStaleReason("Approved requirement change occurred after last quality evaluation.");
                actions.add("Re-run Phase 22 Quality Evaluation after recent changes.");
            }
            if (q.getOverallQualityScore() < 50.0) {
                blockers.add("Overall quality score (" + q.getOverallQualityScore() + "%) is below acceptable readiness baseline.");
            }
            d.setSummary("Phase 22 quality score: " + q.getOverallQualityScore() + "% (Code Quality mode: " + q.getCodeQualityEvidenceMode() + ").");
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("No Phase 22 Quality Evaluation snapshot generated yet.");
            missing.add("Phase 22 Quality Evaluation missing.");
            actions.add("Run Phase 22 Quality Evaluation.");
        }
        return d;
    }

    private ReadinessDimensionDto buildDefenseDimension(Long projectId, Long profileId, Double weight,
                                                        List<String> missing, List<String> actions) {
        ReadinessDimensionDto d = new ReadinessDimensionDto();
        d.setDimensionName("Defense Readiness");
        d.setPhaseSource("Phase 18 & 23");
        d.setWeight(weight);
        Optional<ProjectDefensePrep> prepOpt = defensePrepRepository
                .findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(projectId, profileId);
        if (prepOpt.isPresent()) {
            ProjectDefensePrep p = prepOpt.get();
            d.setScore(round1(p.getPreparationProgressPercentage()));
            d.setStatus("AVAILABLE");
            d.setLastUpdatedAt(p.getUpdatedAt());
            d.setSummary("Defense prep completion: " + d.getScore() + "% across report sections & Viva Q&A practice.");
            if (d.getScore() < 60.0) actions.add("Practice technical defense questions and mark report sections ready in Phase 23.");
        } else {
            d.setStatus("INSUFFICIENT_DATA");
            d.setScore(null);
            d.setSummary("Phase 18/23 Technical Defense preparation has not been initialized.");
            missing.add("Phase 18/23 Technical Defense preparation missing.");
            actions.add("Initialize Defense Preparation & practice Viva questions.");
        }
        return d;
    }

    // ─── Mapping & Config Helpers ─────────────────────────────────────────────

    private ReadinessReportConfig getOrSeedDefaultConfig() {
        return configRepository.findTopByIsActiveTrueOrderByUpdatedAtDesc()
                .orElseGet(() -> configRepository.save(buildDefaultConfig()));
    }

    private ReadinessReportConfig buildDefaultConfig() {
        ReadinessReportConfig c = new ReadinessReportConfig();
        c.setConfigName("DEFAULT_READINESS_CONFIG");
        c.setIsActive(true);
        c.setUpdatedByUsername("SYSTEM");
        return c;
    }

    private ProjectReadinessReportDto mapToDto(ProjectReadinessReport r, Project project, StudentProfile profile) {
        ProjectReadinessReportDto dto = new ProjectReadinessReportDto();
        dto.setId(r.getId());
        dto.setProjectId(project.getId());
        dto.setReportCode(r.getReportCode());
        dto.setProjectTitle(project.getTitle());
        dto.setStudentName(profile.getUser() != null ? profile.getUser().getName() : "");
        dto.setStudentUsername(profile.getUser() != null ? profile.getUser().getUsername() : "");
        dto.setEngineeringBranch(profile.getBranch() != null ? profile.getBranch().getName() : "N/A");
        dto.setProjectDomain(project.getDomain() != null ? project.getDomain().getName() : "N/A");
        if (project.getProjectTechnologies() != null) {
            dto.setTechnologies(project.getProjectTechnologies().stream()
                    .filter(pt -> pt.getTechnology() != null)
                    .map(pt -> pt.getTechnology().getName()).toList());
        }
        dto.setFinalVerdict(r.getFinalVerdict());
        dto.setOverallWeightedScore(r.getOverallWeightedScore());
        dto.setAvailableDimensionsCount(r.getAvailableDimensionsCount());
        dto.setTotalDimensionsCount(r.getTotalDimensionsCount());
        dto.setStaleDimensionsCount(r.getStaleDimensionsCount());
        dto.setDimensions(fromJsonDimensions(r.getDimensionBreakdownJson()));
        dto.setCriticalBlockers(fromJsonList(r.getCriticalBlockersJson()));
        dto.setMissingEvidence(fromJsonList(r.getMissingEvidenceJson()));
        dto.setRecommendedActions(fromJsonList(r.getRecommendedActionsJson()));
        dto.setStrengths(fromJsonList(r.getStrengthsJson()));
        dto.setWeaknesses(fromJsonList(r.getWeaknessesJson()));
        dto.setFinalExplanation(r.getFinalExplanation());
        dto.setMethodologyNotes(r.getMethodologyNotes());
        dto.setGeneratedAt(r.getGeneratedAt());
        return dto;
    }

    private ReadinessReportConfigDto toConfigDto(ReadinessReportConfig c) {
        ReadinessReportConfigDto dto = new ReadinessReportConfigDto();
        dto.setId(c.getId());
        dto.setConfigName(c.getConfigName());
        dto.setFeasibilityWeight(c.getFeasibilityWeight());
        dto.setSkillReadinessWeight(c.getSkillReadinessWeight());
        dto.setTechFitWeight(c.getTechFitWeight());
        dto.setTimelineReadinessWeight(c.getTimelineReadinessWeight());
        dto.setRiskStatusWeight(c.getRiskStatusWeight());
        dto.setReqCoverageWeight(c.getReqCoverageWeight());
        dto.setTraceabilityWeight(c.getTraceabilityWeight());
        dto.setQualityWeight(c.getQualityWeight());
        dto.setDefenseWeight(c.getDefenseWeight());
        dto.setReadyThreshold(c.getReadyThreshold());
        dto.setImprovementsThreshold(c.getImprovementsThreshold());
        dto.setMinimumRequiredDimensions(c.getMinimumRequiredDimensions());
        dto.setUpdatedByUsername(c.getUpdatedByUsername());
        dto.setUpdatedAt(c.getUpdatedAt());
        return dto;
    }

    private void logAudit(String actor, String action, String details) {
        try {
            PlatformAuditLog log = new PlatformAuditLog();
            log.setActorUsername(actor);
            log.setActorRole("ROLE_ADMIN");
            log.setAction(action);
            log.setOutcome("SUCCESS");
            log.setDetails(details);
            auditLogRepository.save(log);
        } catch (Exception ignored) {}
    }

    private double safe(Double d) { return d != null ? d : 0.0; }
    private double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); } catch (Exception e) { return "[]"; }
    }
    private List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Collections.emptyList(); }
    }
    private List<ReadinessDimensionDto> fromJsonDimensions(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Collections.emptyList(); }
    }
}
