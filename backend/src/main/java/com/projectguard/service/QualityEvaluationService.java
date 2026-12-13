package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.quality.*;
import com.projectguard.dto.traceability.TraceabilitySummaryResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 22 — Project Quality Evaluation Service.
 * Integrates directly with Phase 18 Quality Audit (automated & manual evidence checks)
 * and Phase 21 Traceability Matrix.
 * Clearly distinguishes AUTOMATED, MANUAL_VERIFIED, PARTIAL, and NOT_AVAILABLE evidence.
 * Never fabricates static source-code analysis results when no code analyzer is configured.
 */
@Service
@Transactional
public class QualityEvaluationService {

    private final QualityScoringConfigRepository configRepository;
    private final ProjectQualityEvaluationRepository evaluationRepository;
    private final ProjectQualityAuditRepository auditRepository;
    private final ProjectQualityCheckItemRepository checkItemRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ProjectRiskRepository riskRepository;
    private final PlatformAuditLogRepository auditLogRepository;
    private final QualityDefenseService qualityDefenseService;
    private final TraceabilityService traceabilityService;
    private final ProjectExecutionService executionService;
    private final ObjectMapper objectMapper;

    public QualityEvaluationService(QualityScoringConfigRepository configRepository,
                                    ProjectQualityEvaluationRepository evaluationRepository,
                                    ProjectQualityAuditRepository auditRepository,
                                    ProjectQualityCheckItemRepository checkItemRepository,
                                    ProjectTechValidationRepository techValidationRepository,
                                    ProjectRiskRepository riskRepository,
                                    PlatformAuditLogRepository auditLogRepository,
                                    QualityDefenseService qualityDefenseService,
                                    TraceabilityService traceabilityService,
                                    ProjectExecutionService executionService,
                                    ObjectMapper objectMapper) {
        this.configRepository = configRepository;
        this.evaluationRepository = evaluationRepository;
        this.auditRepository = auditRepository;
        this.checkItemRepository = checkItemRepository;
        this.techValidationRepository = techValidationRepository;
        this.riskRepository = riskRepository;
        this.auditLogRepository = auditLogRepository;
        this.qualityDefenseService = qualityDefenseService;
        this.traceabilityService = traceabilityService;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    // ─── Admin Scoring Weight Configuration ───────────────────────────────────

    @Transactional(readOnly = true)
    public QualityScoringConfigDto getActiveConfig() {
        return toConfigDto(configRepository.findTopByIsActiveTrueOrderByUpdatedAtDesc()
                .orElseGet(this::buildDefaultConfig));
    }

    public QualityScoringConfigDto updateConfig(String adminUsername, QualityScoringConfigDto dto) {
        double sum = safe(dto.getReqCoverageWeight()) + safe(dto.getTestingWeight())
                + safe(dto.getDocumentationWeight()) + safe(dto.getArchitectureWeight())
                + safe(dto.getSecurityWeight()) + safe(dto.getCodeQualityWeight());
        if (Math.abs(sum - 100.0) > 0.01) {
            throw new BadRequestException("Quality evaluation weights must sum to 100.0 (currently " + sum + ").");
        }

        QualityScoringConfig cfg = getOrSeedDefaultConfig();
        cfg.setReqCoverageWeight(safe(dto.getReqCoverageWeight()));
        cfg.setTestingWeight(safe(dto.getTestingWeight()));
        cfg.setDocumentationWeight(safe(dto.getDocumentationWeight()));
        cfg.setArchitectureWeight(safe(dto.getArchitectureWeight()));
        cfg.setSecurityWeight(safe(dto.getSecurityWeight()));
        cfg.setCodeQualityWeight(safe(dto.getCodeQualityWeight()));
        cfg.setUpdatedByUsername(adminUsername);
        QualityScoringConfig saved = configRepository.save(cfg);

        logAudit(adminUsername, "UPDATE_QUALITY_WEIGHTS", "Updated quality evaluation weights: sum=" + sum);
        return toConfigDto(saved);
    }

    // ─── Quality Evaluation Computation & Persistence ─────────────────────────

    public QualityEvaluationResponseDto evaluateProjectQuality(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        // 1. Refresh Phase 18 Quality Audit & load items
        QualityAuditResponse phase18Audit = qualityDefenseService.evaluateQualityAudit(username, projectId);
        ProjectQualityAudit auditEntity = auditRepository.findById(phase18Audit.getId()).orElse(null);
        Map<String, QualityCheckItemDto> manualItemsByCategory = phase18Audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL)
                .collect(Collectors.toMap(QualityCheckItemDto::getCategory, i -> i, (a, b) -> a));

        // 2. Compute Phase 21 Traceability Summary
        TraceabilitySummaryResponse trace = traceabilityService.computeSummary(project, profile);

        QualityScoringConfig cfg = getOrSeedDefaultConfig();
        List<String> gaps = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // ── Category 1: Requirement Coverage ──────────────────────────────────
        Double reqScore = null;
        String reqMode;
        if (trace.getTotalRequirementsCount() > 0) {
            // 70% weight from full R->D->I->T traceability coverage, 30% from having designs/impls linked
            double tracedRatio = trace.getOverallTraceabilityCoveragePercentage();
            double designedRatio = ((double) (trace.getTotalRequirementsCount() - trace.getMissingDesignLinksCount())
                    / trace.getTotalRequirementsCount()) * 100.0;
            reqScore = round1(tracedRatio * 0.7 + designedRatio * 0.3);
            reqMode = "AUTOMATED";
            if (tracedRatio < 80.0) {
                gaps.add(String.format("Only %d/%d requirements have complete R->D->I->T traceability.",
                        trace.getFullyTracedRequirementsCount(), trace.getTotalRequirementsCount()));
                recommendations.add("Link remaining requirements through Design, Implementation, and Test artifacts in Phase 21.");
            }
        } else {
            reqMode = "NOT_AVAILABLE";
            gaps.add("No requirements recorded in registry/traceability matrix.");
            recommendations.add("Define project requirements in Phase 21 Traceability Matrix to calculate requirement coverage.");
        }

        // ── Category 2: Testing Completeness ──────────────────────────────────
        Double testScore = null;
        String testMode;
        QualityCheckItemDto manualTestingCheck = manualItemsByCategory.get("TESTING_EVIDENCE");
        boolean manualTestVerified = manualTestingCheck != null && manualTestingCheck.getStatus() != QualityCheckStatus.PENDING;
        int totalTests = trace.getTestItems().size();
        if (totalTests > 0 || manualTestVerified) {
            double autoTestRatio = 0.0;
            if (totalTests > 0) {
                long passed = trace.getTestItems().stream().filter(t -> "PASSED".equalsIgnoreCase(t.getExecutionStatus())).count();
                long mapped = totalTests - trace.getUnmappedTestCases().size();
                autoTestRatio = (((double) passed / totalTests) * 0.65 + ((double) mapped / totalTests) * 0.35) * 100.0;
            }
            if (totalTests > 0 && manualTestVerified) {
                testScore = round1(autoTestRatio * 0.65 + manualStatusScore(manualTestingCheck.getStatus()) * 0.35);
                testMode = "PARTIAL";
            } else if (totalTests > 0) {
                testScore = round1(autoTestRatio);
                testMode = "AUTOMATED";
            } else {
                testScore = manualStatusScore(manualTestingCheck.getStatus());
                testMode = "MANUAL_VERIFIED";
            }
            if (testScore < 75.0) {
                gaps.add("Testing completeness is " + testScore + "% (" + trace.getUntestedImplementationComponents().size() + " untested impl component(s)).");
                recommendations.add("Execute and mark test cases PASSED and attach evidence to the Phase 18 Testing check item.");
            }
        } else {
            testMode = "NOT_AVAILABLE";
            gaps.add("No linked test items or verified Phase 18 manual test evidence available.");
            recommendations.add("Register test cases in Phase 21 and verify Phase 18 testing checklist evidence.");
        }

        // ── Category 3: Documentation Completeness ────────────────────────────
        int populatedSpecs = 0;
        if (hasText(project.getProblemStatement())) populatedSpecs++;
        if (hasText(project.getProposedSolution())) populatedSpecs++;
        if (hasText(project.getFunctionalRequirements())) populatedSpecs++;
        if (hasText(project.getNonFunctionalRequirements())) populatedSpecs++;
        if (hasText(project.getTestingValidation())) populatedSpecs++;
        if (hasText(project.getSecurityPrivacySafety())) populatedSpecs++;
        double specCompleteness = round1((populatedSpecs / 6.0) * 100.0);

        QualityCheckItemDto manualDocCheck = manualItemsByCategory.get("DOCUMENTATION");
        boolean manualDocVerified = manualDocCheck != null && manualDocCheck.getStatus() != QualityCheckStatus.PENDING;
        Double docScore;
        String docMode;
        if (manualDocVerified) {
            docScore = round1(specCompleteness * 0.5 + manualStatusScore(manualDocCheck.getStatus()) * 0.5);
            docMode = "PARTIAL";
        } else {
            docScore = round1(specCompleteness * 0.7); // capped until Phase 18 SRS/diagram manual checklist is verified
            docMode = "PARTIAL";
            gaps.add("Phase 18 SRS/Architecture manual documentation checklist is still PENDING verification.");
            recommendations.add("Verify SRS & Architecture Diagrams in Phase 18 Quality Audit with evidence notes.");
        }

        // ── Category 4: Architecture Quality ──────────────────────────────────
        Double archScore = null;
        String archMode;
        Optional<ProjectTechValidation> techVal = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(projectId, profile.getId());
        int totalDesigns = trace.getDesignItems().size();
        if (techVal.isPresent() || totalDesigns > 0) {
            double techScore = techVal.map(ProjectTechValidation::getOverallScore).orElse(0.0);
            double designScore = totalDesigns > 0
                    ? ((double) Math.max(0, trace.getTotalRequirementsCount() - trace.getMissingDesignLinksCount())
                        / Math.max(1, trace.getTotalRequirementsCount())) * 100.0
                    : 0.0;
            if (techVal.isPresent() && totalDesigns > 0) {
                archScore = round1(techScore * 0.6 + designScore * 0.4);
            } else if (techVal.isPresent()) {
                archScore = round1(techScore);
            } else {
                archScore = round1(designScore);
            }
            archMode = "AUTOMATED";
            if (archScore < 75.0) {
                gaps.add("Architecture score is " + archScore + "% (tech validation or design links incomplete).");
                recommendations.add("Resolve Phase 13 tech warnings and link all requirements to Phase 21 Design artifacts.");
            }
        } else {
            archMode = "NOT_AVAILABLE";
            gaps.add("No Phase 13 Tech Stack Validation or Phase 21 Design items recorded.");
            recommendations.add("Run Phase 13 Tech Stack Validation and register architectural design components.");
        }

        // ── Category 5: Security Checklist ────────────────────────────────────
        Double secScore = null;
        String secMode;
        QualityCheckItemDto manualSecCheck = manualItemsByCategory.get("SECURITY_PERFORMANCE");
        boolean manualSecVerified = manualSecCheck != null && manualSecCheck.getStatus() != QualityCheckStatus.PENDING;
        long activeSecurityRisks = riskRepository.findByProjectIdOrderByDetectedAtDesc(projectId).stream()
                .filter(r -> r.getStatus() == RiskStatus.ACTIVE && r.getCategory() == RiskCategory.TECHNICAL)
                .count();
        if (manualSecVerified) {
            double base = manualStatusScore(manualSecCheck.getStatus());
            secScore = round1(Math.max(0.0, base - activeSecurityRisks * 10.0));
            secMode = "MANUAL_VERIFIED";
            if (secScore < 80.0) {
                gaps.add("Security checklist indicates open technical risks or NEEDS_ATTENTION items.");
                recommendations.add("Mitigate open technical risks and complete RBAC/input-validation verification.");
            }
        } else {
            secMode = "NOT_AVAILABLE";
            gaps.add("Security checklist has not been manually verified in Phase 18 yet.");
            recommendations.add("Complete the Phase 18 Security & Performance checklist with verification evidence.");
        }

        // ── Category 6: Code Quality Indicators ───────────────────────────────
        // ProjectGuard does not invoke external static analyzers (SonarQube/Checkstyle/ESLint) against external repos.
        // We strictly distinguish manual peer-review evidence vs NOT_AVAILABLE!
        Double codeScore = null;
        String codeMode;
        QualityCheckItemDto manualCodeCheck = manualItemsByCategory.get("CODE_QUALITY");
        if (manualCodeCheck != null && manualCodeCheck.getStatus() != QualityCheckStatus.PENDING) {
            codeScore = manualStatusScore(manualCodeCheck.getStatus());
            codeMode = "MANUAL_VERIFIED";
            if (codeScore < 80.0) {
                gaps.add("Manual code review flagged maintainability or quality improvements.");
                recommendations.add("Refactor duplicated logic and update Phase 18 Code Quality peer-review item.");
            }
        } else {
            codeMode = "NOT_AVAILABLE";
            gaps.add("Automated source-code static analysis tool is not configured, and manual code review is PENDING.");
            recommendations.add("Perform manual code quality peer review in Phase 18 or configure an external static analyzer.");
        }

        // ── Weighted Overall Score (Renormalized over available categories ONLY)
        double weightedSum = 0.0;
        double availableWeightSum = 0.0;
        List<String> excludedCategories = new ArrayList<>();

        weightedSum += addIfPresent(reqScore, cfg.getReqCoverageWeight(), "Requirement Coverage", excludedCategories);
        availableWeightSum += reqScore != null ? cfg.getReqCoverageWeight() : 0.0;

        weightedSum += addIfPresent(testScore, cfg.getTestingWeight(), "Testing", excludedCategories);
        availableWeightSum += testScore != null ? cfg.getTestingWeight() : 0.0;

        weightedSum += addIfPresent(docScore, cfg.getDocumentationWeight(), "Documentation", excludedCategories);
        availableWeightSum += docScore != null ? cfg.getDocumentationWeight() : 0.0;

        weightedSum += addIfPresent(archScore, cfg.getArchitectureWeight(), "Architecture", excludedCategories);
        availableWeightSum += archScore != null ? cfg.getArchitectureWeight() : 0.0;

        weightedSum += addIfPresent(secScore, cfg.getSecurityWeight(), "Security", excludedCategories);
        availableWeightSum += secScore != null ? cfg.getSecurityWeight() : 0.0;

        weightedSum += addIfPresent(codeScore, cfg.getCodeQualityWeight(), "Code Quality", excludedCategories);
        availableWeightSum += codeScore != null ? cfg.getCodeQualityWeight() : 0.0;

        double overallScore = availableWeightSum > 0.0 ? round1(weightedSum / availableWeightSum) : 0.0;

        Optional<ProjectQualityEvaluation> prevOpt = evaluationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEvaluatedAtDesc(projectId, profile.getId());
        Double scoreDelta = prevOpt.map(prev -> round1(overallScore - prev.getOverallQualityScore())).orElse(null);

        Map<String, Double> weightsSnapshot = new LinkedHashMap<>();
        weightsSnapshot.put("Requirement Coverage", cfg.getReqCoverageWeight());
        weightsSnapshot.put("Testing", cfg.getTestingWeight());
        weightsSnapshot.put("Documentation", cfg.getDocumentationWeight());
        weightsSnapshot.put("Architecture", cfg.getArchitectureWeight());
        weightsSnapshot.put("Security", cfg.getSecurityWeight());
        weightsSnapshot.put("Code Quality", cfg.getCodeQualityWeight());

        String methodology = String.format(
                "Weighted quality formula over available evidence categories (config '%s'). " +
                "Available weight denominator: %.1f%% of 100%%. Unavailable/unverified categories excluded without guessing: %s.",
                cfg.getConfigName(), availableWeightSum,
                excludedCategories.isEmpty() ? "None" : String.join(", ", excludedCategories));

        ProjectQualityEvaluation eval = new ProjectQualityEvaluation();
        eval.setProject(project);
        eval.setStudentProfile(profile);
        eval.setQualityAudit(auditEntity);
        eval.setConfig(cfg);
        eval.setRequirementCoverageScore(reqScore);
        eval.setReqCoverageEvidenceMode(reqMode);
        eval.setTestingCompletenessScore(testScore);
        eval.setTestingEvidenceMode(testMode);
        eval.setDocumentationCompletenessScore(docScore);
        eval.setDocumentationEvidenceMode(docMode);
        eval.setArchitectureQualityScore(archScore);
        eval.setArchitectureEvidenceMode(archMode);
        eval.setSecurityChecklistScore(secScore);
        eval.setSecurityEvidenceMode(secMode);
        eval.setCodeQualityScore(codeScore);
        eval.setCodeQualityEvidenceMode(codeMode);
        eval.setOverallQualityScore(overallScore);
        eval.setScoreDeltaFromPrevious(scoreDelta);
        eval.setWeightsSnapshotJson(toJson(weightsSnapshot));
        eval.setGapsJson(toJson(gaps));
        eval.setRecommendationsJson(toJson(recommendations));
        eval.setMethodologyNotes(methodology);
        eval.setEvaluatedAt(LocalDateTime.now());

        ProjectQualityEvaluation saved = evaluationRepository.save(eval);
        return toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public List<QualityEvaluationResponseDto> getEvaluationHistory(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        return evaluationRepository.findByProjectIdAndStudentProfileIdOrderByEvaluatedAtDesc(project.getId(), profile.getId())
                .stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private QualityScoringConfig getOrSeedDefaultConfig() {
        return configRepository.findTopByIsActiveTrueOrderByUpdatedAtDesc()
                .orElseGet(() -> configRepository.save(buildDefaultConfig()));
    }

    private QualityScoringConfig buildDefaultConfig() {
        QualityScoringConfig c = new QualityScoringConfig();
        c.setConfigName("DEFAULT_QUALITY_WEIGHTS");
        c.setReqCoverageWeight(20.0);
        c.setTestingWeight(20.0);
        c.setDocumentationWeight(15.0);
        c.setArchitectureWeight(20.0);
        c.setSecurityWeight(15.0);
        c.setCodeQualityWeight(10.0);
        c.setIsActive(true);
        c.setUpdatedByUsername("SYSTEM");
        return c;
    }

    private double addIfPresent(Double score, Double weight, String name, List<String> excluded) {
        if (score == null) {
            excluded.add(name);
            return 0.0;
        }
        return score * weight;
    }

    private double manualStatusScore(QualityCheckStatus status) {
        if (status == null) return 0.0;
        return switch (status) {
            case PASSED -> 100.0;
            case NEEDS_ATTENTION -> 55.0;
            case FAILED -> 20.0;
            case PENDING -> 0.0;
        };
    }

    private boolean hasText(String s) { return s != null && !s.isBlank(); }
    private double safe(Double d) { return d != null ? d : 0.0; }
    private double round1(double v) { return Math.round(v * 10.0) / 10.0; }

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

    private QualityScoringConfigDto toConfigDto(QualityScoringConfig c) {
        QualityScoringConfigDto dto = new QualityScoringConfigDto();
        dto.setId(c.getId());
        dto.setConfigName(c.getConfigName());
        dto.setReqCoverageWeight(c.getReqCoverageWeight());
        dto.setTestingWeight(c.getTestingWeight());
        dto.setDocumentationWeight(c.getDocumentationWeight());
        dto.setArchitectureWeight(c.getArchitectureWeight());
        dto.setSecurityWeight(c.getSecurityWeight());
        dto.setCodeQualityWeight(c.getCodeQualityWeight());
        dto.setUpdatedByUsername(c.getUpdatedByUsername());
        dto.setUpdatedAt(c.getUpdatedAt());
        return dto;
    }

    private QualityEvaluationResponseDto toResponseDto(ProjectQualityEvaluation e) {
        QualityEvaluationResponseDto dto = new QualityEvaluationResponseDto();
        dto.setId(e.getId());
        dto.setProjectId(e.getProject().getId());
        dto.setProjectTitle(e.getProject().getTitle());
        dto.setPhase18AuditId(e.getQualityAudit() != null ? e.getQualityAudit().getId() : null);
        dto.setOverallQualityScore(e.getOverallQualityScore());
        dto.setScoreDeltaFromPrevious(e.getScoreDeltaFromPrevious());

        Map<String, Double> weights = fromJsonMap(e.getWeightsSnapshotJson());
        dto.setWeightsSnapshot(weights);

        List<QualityCategoryResultDto> cats = List.of(
                new QualityCategoryResultDto("Requirement Coverage", weights.getOrDefault("Requirement Coverage", 20.0),
                        e.getRequirementCoverageScore(), e.getReqCoverageEvidenceMode(), "Phase 21 Traceability Matrix",
                        e.getRequirementCoverageScore() == null ? "No requirements defined yet" : "Computed from R->D->I->T links"),
                new QualityCategoryResultDto("Testing Completeness", weights.getOrDefault("Testing", 20.0),
                        e.getTestingCompletenessScore(), e.getTestingEvidenceMode(), "Phase 21 Tests + Phase 18 Manual Evidence",
                        e.getTestingCompletenessScore() == null ? "NOT_AVAILABLE: No tests or manual evidence" : "Derived from test execution & Phase 18 checklist"),
                new QualityCategoryResultDto("Documentation Completeness", weights.getOrDefault("Documentation", 15.0),
                        e.getDocumentationCompletenessScore(), e.getDocumentationEvidenceMode(), "Project Spec Fields + Phase 18 Documentation Checklist",
                        "Evaluated from populated project specification sections & Phase 18 verification"),
                new QualityCategoryResultDto("Architecture Quality", weights.getOrDefault("Architecture", 20.0),
                        e.getArchitectureQualityScore(), e.getArchitectureEvidenceMode(), "Phase 13 Tech Validation + Phase 21 Design Links",
                        e.getArchitectureQualityScore() == null ? "NOT_AVAILABLE: No tech validation or design items" : "Derived from tech validation & design coverage"),
                new QualityCategoryResultDto("Security Checklist", weights.getOrDefault("Security", 15.0),
                        e.getSecurityChecklistScore(), e.getSecurityEvidenceMode(), "Phase 18 Security Checklist + Phase 11 Technical Risks",
                        e.getSecurityChecklistScore() == null ? "NOT_AVAILABLE: Pending manual security verification" : "Based on verified Phase 18 security evidence"),
                new QualityCategoryResultDto("Code Quality Indicators", weights.getOrDefault("Code Quality", 10.0),
                        e.getCodeQualityScore(), e.getCodeQualityEvidenceMode(), "Phase 18 Peer Code Review (No external static analyzer configured)",
                        e.getCodeQualityScore() == null ? "NOT_AVAILABLE: No static analyzer configured & peer review pending" : "Based on manual code quality peer review")
        );
        dto.setCategories(cats);
        dto.setGaps(fromJsonList(e.getGapsJson()));
        dto.setRecommendations(fromJsonList(e.getRecommendationsJson()));
        dto.setMethodologyNotes(e.getMethodologyNotes());
        dto.setEvaluatedAt(e.getEvaluatedAt());
        return dto;
    }

    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); }
        catch (Exception e) { return "[]"; }
    }

    private List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); }
        catch (Exception e) { return Collections.emptyList(); }
    }

    private Map<String, Double> fromJsonMap(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); }
        catch (Exception e) { return new LinkedHashMap<>(); }
    }
}

