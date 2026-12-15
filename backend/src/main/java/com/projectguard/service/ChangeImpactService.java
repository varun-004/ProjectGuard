package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.change.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Phase 20 — Project Change & Impact Analysis Service.
 * Evaluates requirement changes across Complexity, Architecture, Tech Compatibility,
 * Implementation, Skills, Effort, Timeline, and Risks using real persisted project records.
 * Integrates approved changes into Phase 11 (Tasks/Milestones/Risks), Phase 14 (Effort Estimation),
 * and Phase 15 (Roadmap schedule).
 */
@Service
@Transactional
public class ChangeImpactService {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b(\\d[\\d,]*)\\b");

    private final RequirementChangeRequestRepository changeRequestRepository;
    private final RequirementVersionHistoryRepository versionHistoryRepository;
    private final ProjectRequirementRepository requirementRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ProjectEffortEstimationRepository effortEstimationRepository;
    private final ProjectRiskAssessmentRepository riskAssessmentRepository;
    private final ProjectRiskRepository riskRepository;
    private final RiskMitigationActionRepository mitigationActionRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final ProjectTeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final PlatformAuditLogRepository auditLogRepository;
    private final ProjectExecutionService executionService;
    private final ObjectMapper objectMapper;

    @Autowired(required = false)
    private TraceabilityLinkRepository traceabilityLinkRepository;

    public ChangeImpactService(RequirementChangeRequestRepository changeRequestRepository,
                               RequirementVersionHistoryRepository versionHistoryRepository,
                               ProjectRequirementRepository requirementRepository,
                               ProjectMilestoneRepository milestoneRepository,
                               ProjectTaskRepository taskRepository,
                               ProjectTechValidationRepository techValidationRepository,
                               ProjectEffortEstimationRepository effortEstimationRepository,
                               ProjectRiskAssessmentRepository riskAssessmentRepository,
                               ProjectRiskRepository riskRepository,
                               RiskMitigationActionRepository mitigationActionRepository,
                               StudentSkillRepository studentSkillRepository,
                               ProjectTeamRepository teamRepository,
                               TeamMemberRepository teamMemberRepository,
                               PlatformAuditLogRepository auditLogRepository,
                               ProjectExecutionService executionService,
                               ObjectMapper objectMapper) {
        this.changeRequestRepository = changeRequestRepository;
        this.versionHistoryRepository = versionHistoryRepository;
        this.requirementRepository = requirementRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.techValidationRepository = techValidationRepository;
        this.effortEstimationRepository = effortEstimationRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.riskRepository = riskRepository;
        this.mitigationActionRepository = mitigationActionRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.auditLogRepository = auditLogRepository;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    // ─── Effective Requirements Retrieval ─────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ProjectRequirementDto> getEffectiveRequirements(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<ProjectRequirement> raw = profile != null
                ? requirementRepository.findEffectiveRequirements(project.getId(), profile.getId())
                : requirementRepository.findByProjectId(project.getId());

        return raw.stream().map(this::toRequirementDto).collect(Collectors.toList());
    }

    // ─── Submit Change Request + Calculate Impact Analysis ────────────────────

    public ChangeImpactResponseDto submitChangeRequest(String username, SubmitChangeRequestDto dto) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(dto.getProjectId(), profile, user);

        ProjectRequirement existingReq = null;
        if (dto.getRequirementId() != null) {
            existingReq = requirementRepository.findById(dto.getRequirementId())
                    .orElseThrow(() -> new ResourceNotFoundException("Requirement not found: " + dto.getRequirementId()));
            if (!existingReq.getProject().getId().equals(project.getId())) {
                throw new BadRequestException("Requirement does not belong to selected project.");
            }
            if (existingReq.getStudentProfile() != null
                    && !existingReq.getStudentProfile().getId().equals(profile.getId())
                    && user.getRole() != Role.ADMIN) {
                throw new AccessDeniedException("Access denied: Requirement belongs to another student.");
            }
        }

        String beforeTitle = existingReq != null
                ? (existingReq.getTitle() != null ? existingReq.getTitle() : existingReq.getReqCode())
                : "New Requirement Addition";
        String beforeText = existingReq != null ? existingReq.getRequirementText() : "";
        String beforeComplexity = existingReq != null && existingReq.getComplexityLevel() != null
                ? existingReq.getComplexityLevel().toUpperCase() : "LOW";
        String beforePriority = existingReq != null && existingReq.getPriority() != null
                ? existingReq.getPriority().toUpperCase() : "MEDIUM";

        String afterTitle = dto.getRequirementTitleAfter().trim();
        String afterText = dto.getRequirementTextAfter().trim();
        String afterComplexity = normalizeLevel(dto.getComplexityAfter(), "MEDIUM");
        String afterPriority = normalizeLevel(dto.getPriorityAfter(), "HIGH");

        RequirementChangeRequest reqEntity = new RequirementChangeRequest();
        reqEntity.setProject(project);
        reqEntity.setStudentProfile(profile);
        reqEntity.setRequirement(existingReq);
        reqEntity.setChangeCode("CHG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        reqEntity.setRequirementTitleBefore(beforeTitle);
        reqEntity.setRequirementTextBefore(beforeText);
        reqEntity.setComplexityBefore(beforeComplexity);
        reqEntity.setPriorityBefore(beforePriority);
        reqEntity.setRequirementTitleAfter(afterTitle);
        reqEntity.setRequirementTextAfter(afterText);
        reqEntity.setComplexityAfter(afterComplexity);
        reqEntity.setPriorityAfter(afterPriority);
        reqEntity.setChangeReason(dto.getChangeReason().trim());
        reqEntity.setStatus(ChangeRequestStatus.PENDING_REVIEW);
        reqEntity.setRequestedBy(user);

        // Execute transparent impact computation
        computeAndPopulateImpact(reqEntity, project, profile, existingReq);

        RequirementChangeRequest saved = changeRequestRepository.save(reqEntity);

        // Save initial SUBMITTED version history entry
        saveHistoryEntry(saved, existingReq, project, profile,
                existingReq != null ? existingReq.getVersionNumber() : 0,
                afterTitle, afterText, "SUBMITTED", user,
                "Submitted change request " + saved.getChangeCode() + ". Impact: " + saved.getImpactLevel()
                        + " (+" + saved.getAdditionalEffortHours() + "h, +" + saved.getTimelineImpactDays() + " days).");

        logPlatformAudit(user, "SUBMIT_CHANGE_REQUEST", "CHANGE_REQUEST", String.valueOf(saved.getId()),
                "Submitted " + saved.getChangeCode() + " with impact " + saved.getImpactLevel());

        return mapToResponse(saved);
    }

    // ─── Read Endpoints ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ChangeImpactResponseDto> getProjectChanges(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<RequirementChangeRequest> list = profile != null
                ? changeRequestRepository.findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(project.getId(), profile.getId())
                : changeRequestRepository.findByProjectIdOrderByCreatedAtDesc(project.getId());

        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ChangeImpactResponseDto getChangeDetails(String username, Long changeId) {
        User user = executionService.getUser(username);
        RequirementChangeRequest chg = getAuthorizedChangeRequest(changeId, user);
        return mapToResponse(chg);
    }

    @Transactional(readOnly = true)
    public List<RequirementVersionHistoryDto> getProjectChangeHistory(String username, Long projectId) {
        User user = executionService.getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        List<RequirementVersionHistory> list = profile != null
                ? versionHistoryRepository.findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(project.getId(), profile.getId())
                : versionHistoryRepository.findAll().stream()
                    .filter(h -> h.getProject().getId().equals(project.getId()))
                    .sorted(Comparator.comparing(RequirementVersionHistory::getCreatedAt).reversed())
                    .toList();

        return list.stream().map(this::toHistoryDto).collect(Collectors.toList());
    }

    // ─── Review / Approve / Reject (RBAC + No Self-Approval for Students) ─────

    public ChangeImpactResponseDto reviewChangeRequest(String username, Long changeId, ReviewChangeRequestDto dto) {
        User reviewer = executionService.getUser(username);
        RequirementChangeRequest chg = getAuthorizedChangeRequest(changeId, reviewer);

        if (chg.getStatus() == ChangeRequestStatus.APPLIED || chg.getStatus() == ChangeRequestStatus.REJECTED) {
            throw new BadRequestException("Change request has already been finalized (" + chg.getStatus() + ").");
        }

        enforceReviewAuthorization(reviewer, chg);

        String decision = dto.getDecision().trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new BadRequestException("Decision must be APPROVED or REJECTED.");
        }

        chg.setReviewedBy(reviewer);
        chg.setReviewComments(dto.getReviewComments());
        chg.setReviewedAt(LocalDateTime.now());

        if ("REJECTED".equals(decision)) {
            chg.setStatus(ChangeRequestStatus.REJECTED);
            RequirementChangeRequest saved = changeRequestRepository.save(chg);
            saveHistoryEntry(saved, saved.getRequirement(), saved.getProject(), saved.getStudentProfile(),
                    saved.getRequirement() != null ? saved.getRequirement().getVersionNumber() : 1,
                    saved.getRequirementTitleBefore(), saved.getRequirementTextBefore(),
                    "REJECTED", reviewer, dto.getReviewComments());
            logPlatformAudit(reviewer, "REVIEW_CHANGE_REJECTED", "CHANGE_REQUEST", String.valueOf(saved.getId()),
                    "Rejected " + saved.getChangeCode());
            return mapToResponse(saved);
        }

        // Approved
        chg.setStatus(ChangeRequestStatus.APPROVED);
        ProjectRequirement updatedReq = applyRequirementVersionUpdate(chg, reviewer);
        chg.setRequirement(updatedReq);
        RequirementChangeRequest saved = changeRequestRepository.save(chg);

        saveHistoryEntry(saved, updatedReq, saved.getProject(), saved.getStudentProfile(),
                updatedReq.getVersionNumber(),
                updatedReq.getTitle(), updatedReq.getRequirementText(),
                "APPROVED", reviewer,
                dto.getReviewComments() != null ? dto.getReviewComments() : "Approved by " + reviewer.getUsername());

        logPlatformAudit(reviewer, "REVIEW_CHANGE_APPROVED", "CHANGE_REQUEST", String.valueOf(saved.getId()),
                "Approved " + saved.getChangeCode());

        if (Boolean.TRUE.equals(dto.getApplyToPlanning())) {
            applyChangeToPlanningInternal(saved, reviewer);
            saved = changeRequestRepository.save(saved);
        }

        return mapToResponse(saved);
    }

    public ChangeImpactResponseDto applyApprovedChangeToPlanning(String username, Long changeId) {
        User actor = executionService.getUser(username);
        RequirementChangeRequest chg = getAuthorizedChangeRequest(changeId, actor);

        if (chg.getStatus() == ChangeRequestStatus.PENDING_REVIEW || chg.getStatus() == ChangeRequestStatus.REJECTED) {
            throw new BadRequestException("Only APPROVED change requests can be applied to planning.");
        }
        if (Boolean.TRUE.equals(chg.getAppliedToPlanning())) {
            throw new BadRequestException("Change request has already been applied to planning.");
        }

        applyChangeToPlanningInternal(chg, actor);
        RequirementChangeRequest saved = changeRequestRepository.save(chg);
        return mapToResponse(saved);
    }

    // ─── Core Transparent Impact Calculation Engine ───────────────────────────

    private void computeAndPopulateImpact(RequirementChangeRequest chg,
                                          Project project,
                                          StudentProfile profile,
                                          ProjectRequirement existingReq) {
        String beforeLower = Optional.ofNullable(chg.getRequirementTextBefore()).orElse("").toLowerCase();
        String afterLower = chg.getRequirementTextAfter().toLowerCase();

        // 1. Quantitative scale ratio detection (e.g., 100 -> 10,000 users)
        double maxBeforeNum = extractLargestNumber(beforeLower);
        double maxAfterNum = extractLargestNumber(afterLower);
        double scaleRatio = (maxBeforeNum > 0 && maxAfterNum > maxBeforeNum) ? (maxAfterNum / maxBeforeNum) : 1.0;

        double scaleEffortHours = 0.0;
        List<String> newlyDetectedArchConcerns = new ArrayList<>();
        if (scaleRatio >= 50.0) {
            scaleEffortHours = 42.0;
            newlyDetectedArchConcerns.add(String.format("Scale jump detected (%.0f -> %.0f, %.0fx increase): requires horizontal scaling, distributed caching, connection pooling, and load testing.", maxBeforeNum, maxAfterNum, scaleRatio));
        } else if (scaleRatio >= 10.0) {
            scaleEffortHours = 24.0;
            newlyDetectedArchConcerns.add(String.format("Significant throughput increase detected (%.0f -> %.0f, %.0fx): requires query indexing, caching, and async worker queues.", maxBeforeNum, maxAfterNum, scaleRatio));
        } else if (scaleRatio >= 3.0) {
            scaleEffortHours = 12.0;
            newlyDetectedArchConcerns.add(String.format("Moderate capacity expansion detected (%.0f -> %.0f, %.1fx): requires pagination and connection pool tuning.", maxBeforeNum, maxAfterNum, scaleRatio));
        }

        // 2. Keyword/capability delta detection
        Map<String, Double> keywordWeights = new LinkedHashMap<>();
        keywordWeights.put("distributed", 14.0);
        keywordWeights.put("microservice", 16.0);
        keywordWeights.put("cache", 8.0);
        keywordWeights.put("redis", 10.0);
        keywordWeights.put("load balanc", 10.0);
        keywordWeights.put("concurrent", 10.0);
        keywordWeights.put("real-time", 12.0);
        keywordWeights.put("websocket", 10.0);
        keywordWeights.put("kafka", 14.0);
        keywordWeights.put("queue", 8.0);
        keywordWeights.put("encrypt", 8.0);
        keywordWeights.put("oauth", 8.0);
        keywordWeights.put("security", 8.0);
        keywordWeights.put("machine learning", 16.0);
        keywordWeights.put("inference", 10.0);
        keywordWeights.put("iot", 12.0);
        keywordWeights.put("mqtt", 10.0);
        keywordWeights.put("analytics", 10.0);
        keywordWeights.put("cluster", 14.0);

        double keywordEffort = 0.0;
        List<String> newlyAddedCapabilities = new ArrayList<>();
        for (Map.Entry<String, Double> entry : keywordWeights.entrySet()) {
            String kw = entry.getKey();
            if (afterLower.contains(kw) && !beforeLower.contains(kw)) {
                keywordEffort += entry.getValue();
                newlyAddedCapabilities.add(kw);
            }
        }

        // 3. Complexity & Priority delta
        int cBefore = levelRank(chg.getComplexityBefore());
        int cAfter = levelRank(chg.getComplexityAfter());
        int pAfter = levelRank(chg.getPriorityAfter());
        int complexityDelta = Math.max(0, cAfter - cBefore);
        double complexityEffort = (existingReq == null ? cAfter * 10.0 : complexityDelta * 14.0) + (pAfter >= 3 ? 6.0 : 0.0);

        // Text expansion baseline effort
        int wordDiff = Math.max(0, chg.getRequirementTextAfter().split("\\s+").length - beforeLower.split("\\s+").length);
        double scopeEffort = Math.min(12.0, Math.max(4.0, wordDiff * 0.4));

        // 4. Tech compatibility & skills check using real student DB records
        Optional<ProjectTechValidation> techValOpt = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(project.getId(), profile.getId());
        List<StudentSkill> studentSkills = studentSkillRepository.findByStudentProfileId(profile.getId());
        Set<String> ownedSkillLower = studentSkills.stream()
                .filter(s -> s.getSkill() != null && s.getSkill().getName() != null)
                .map(s -> s.getSkill().getName().toLowerCase())
                .collect(Collectors.toSet());

        List<String> additionalSkills = new ArrayList<>();
        if (scaleRatio >= 10.0 || afterLower.contains("concurrent") || afterLower.contains("cache")) {
            for (String candidate : List.of("Distributed Caching (Redis)", "Load Testing (JMeter/k6)", "Database Indexing & Connection Pooling")) {
                if (ownedSkillLower.stream().noneMatch(s -> candidate.toLowerCase().contains(s))) {
                    additionalSkills.add(candidate);
                }
            }
        }
        for (String cap : newlyAddedCapabilities) {
            if (ownedSkillLower.stream().noneMatch(s -> s.contains(cap))) {
                additionalSkills.add("Competency in " + cap.toUpperCase());
            }
        }
        double skillLearningHours = Math.min(20.0, additionalSkills.size() * 4.0);

        double totalAdditionalHours = Math.round((scopeEffort + complexityEffort + scaleEffortHours + keywordEffort + skillLearningHours) * 10.0) / 10.0;

        // 5. Team capacity from Phase 14 estimation or student profile
        Optional<ProjectEffortEstimation> estOpt = effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(project.getId(), profile.getId());
        int teamSize = profile.getTeamSize() != null && profile.getTeamSize() > 0 ? profile.getTeamSize() : 1;
        double effectiveWeeklyHours = Math.max(10.0, Math.pow(teamSize, 0.85) * 18.0 * 0.75);
        if (estOpt.isPresent() && estOpt.get().getEstimatedDurationWeeks() != null && estOpt.get().getEstimatedDurationWeeks() > 0
                && estOpt.get().getTotalEstimatedHours() != null && estOpt.get().getTotalEstimatedHours() > 0) {
            effectiveWeeklyHours = Math.max(10.0,
                    estOpt.get().getTotalEstimatedHours() / estOpt.get().getEstimatedDurationWeeks());
        }

        double impactWeeks = Math.round((totalAdditionalHours / effectiveWeeklyHours) * 10.0) / 10.0;
        int impactDays = Math.max(1, (int) Math.ceil(impactWeeks * 7.0));

        // 6. Determine ImpactLevel & complexity delta score
        double complexityDeltaScore = Math.min(100.0, Math.round((totalAdditionalHours * 1.15 + complexityDelta * 12.0 + (scaleRatio >= 10 ? 20.0 : 0.0)) * 10.0) / 10.0);
        ImpactLevel level;
        if (totalAdditionalHours >= 70.0 || complexityDeltaScore >= 80.0) {
            level = ImpactLevel.CRITICAL;
        } else if (totalAdditionalHours >= 35.0 || scaleRatio >= 10.0 || complexityDelta >= 2) {
            level = ImpactLevel.HIGH;
        } else if (totalAdditionalHours >= 16.0 || complexityDelta >= 1) {
            level = ImpactLevel.MEDIUM;
        } else {
            level = ImpactLevel.LOW;
        }

        // 7. Real affected Milestones & Tasks from Phase 11/15
        List<ProjectMilestone> milestones = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), profile.getId());
        List<ProjectTask> tasks = taskRepository
                .findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());

        List<String> affectedMilestones = milestones.stream()
                .filter(m -> m.getStatus() != MilestoneStatus.COMPLETED)
                .map(m -> "#" + m.getId() + ": " + m.getTitle() + " (" + m.getStatus() + ")")
                .limit(5)
                .toList();

        List<String> affectedTasks = tasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED)
                .map(t -> "#" + t.getId() + ": " + t.getTitle() + " (" + t.getEstimatedHours() + "h)")
                .limit(6)
                .toList();

        // Real affected components (Phase 21 traceability links + architectural layers)
        List<String> affectedComponents = new ArrayList<>();
        if (existingReq != null && traceabilityLinkRepository != null) {
            List<TraceabilityLink> links = traceabilityLinkRepository
                    .findByProjectIdAndStudentProfileIdAndSourceTypeAndSourceId(
                            project.getId(), profile.getId(), "REQUIREMENT", existingReq.getId());
            for (TraceabilityLink link : links) {
                affectedComponents.add(link.getTargetType() + " #" + link.getTargetId());
            }
        }
        if (affectedComponents.isEmpty()) {
            affectedComponents.add("Domain Model & Database Schema");
            affectedComponents.add("Backend API & Service Layer");
            if (scaleRatio >= 10.0 || afterLower.contains("cache") || afterLower.contains("load")) {
                affectedComponents.add("Caching / Connection Pool / Infrastructure Layer");
            }
            affectedComponents.add("Integration & Load Test Suite");
        }

        // Tech compatibility summary
        String techCompat = techValOpt
                .map(v -> String.format("Latest Phase 13 validation score is %.1f%% (%s). %s",
                        v.getOverallScore(), v.getStatus(),
                        scaleRatio >= 10.0
                                ? "Scaling requirement requires verifying caching, DB pool limits, and async execution against current stack."
                                : "Current validated technology layers can absorb requirement changes with targeted refactoring."))
                .orElse("No Phase 13 tech validation found for this project; run Tech Stack Validation to confirm framework readiness.");

        String archSummary = newlyDetectedArchConcerns.isEmpty()
                ? "Modular update to service/schema boundaries; preserve backward-compatible API contracts."
                : String.join(" ", newlyDetectedArchConcerns);

        String implSummary = String.format("Estimated %.1fh across %d active task(s) and %d incomplete milestone(s). %s",
                totalAdditionalHours, affectedTasks.size(), affectedMilestones.size(),
                newlyAddedCapabilities.isEmpty() ? "Core feature extension & regression updates."
                        : "New capabilities introduced: " + String.join(", ", newlyAddedCapabilities) + ".");

        List<String> newRisks = new ArrayList<>();
        if (scaleRatio >= 10.0) {
            newRisks.add("Database lock contention or connection pool exhaustion under " + (long) maxAfterNum + " load.");
        }
        if (impactDays >= 10) {
            newRisks.add("Schedule slippage of +" + impactDays + " days threatens upcoming milestone deadlines.");
        }
        if (!additionalSkills.isEmpty()) {
            newRisks.add("Skill gap risk in " + String.join(", ", additionalSkills.stream().limit(3).toList()) + ".");
        }
        if (newRisks.isEmpty()) {
            newRisks.add("Minor regression risk on existing endpoints/tests tied to modified requirement.");
        }

        List<String> mitigations = new ArrayList<>();
        mitigations.add("Break change scope into tracked Phase 11 tasks and log actual effort against the new estimate.");
        if (scaleRatio >= 10.0) {
            mitigations.add("Add benchmark/load test suite verifying target concurrency before milestone sign-off.");
            mitigations.add("Introduce query indexing, HikariCP pool sizing, and cache/async offloading.");
        }
        if (!additionalSkills.isEmpty()) {
            mitigations.add("Schedule targeted upskilling in Phase 17 Learning Assistant before implementation.");
        }

        String assumptions = String.format(
                "Formula breakdown -> Scope delta: %.1fh + Complexity shift (%s->%s): %.1fh + Scale multiplier (%.1fx): %.1fh + " +
                "Capabilities (%d): %.1fh + Skill learning buffer (%d): %.1fh = %.1fh total. " +
                "Team capacity derived as %.1f effective hrs/week -> %.1f weeks (+%d calendar days).",
                scopeEffort, chg.getComplexityBefore(), chg.getComplexityAfter(), complexityEffort,
                scaleRatio, scaleEffortHours, newlyAddedCapabilities.size(), keywordEffort,
                additionalSkills.size(), skillLearningHours, totalAdditionalHours,
                effectiveWeeklyHours, impactWeeks, impactDays);

        chg.setImpactLevel(level);
        chg.setAdditionalEffortHours(totalAdditionalHours);
        chg.setTimelineImpactDays(impactDays);
        chg.setTimelineImpactWeeks(impactWeeks);
        chg.setComplexityDeltaScore(complexityDeltaScore);
        chg.setTechCompatibilityImpact(techCompat);
        chg.setArchitectureImpactSummary(archSummary);
        chg.setImplementationImpactSummary(implSummary);
        chg.setAdditionalSkillsJson(toJson(additionalSkills));
        chg.setAffectedComponentsJson(toJson(affectedComponents));
        chg.setAffectedMilestonesJson(toJson(affectedMilestones));
        chg.setAffectedTasksJson(toJson(affectedTasks));
        chg.setNewTechnicalRisksJson(toJson(newRisks));
        chg.setRecommendedMitigationsJson(toJson(mitigations));
        chg.setAssumptionsExplanation(assumptions);
    }

    // ─── Apply Approved Change to Phase 11, 14 & 15 Planning Records ──────────

    private ProjectRequirement applyRequirementVersionUpdate(RequirementChangeRequest chg, User reviewer) {
        ProjectRequirement req = chg.getRequirement();
        Project project = chg.getProject();
        StudentProfile studentProfile = chg.getStudentProfile();

        if (req != null && (!Boolean.TRUE.equals(project.getIsCatalog()) || req.getStudentProfile() != null)) {
            // Update owned requirement directly & increment version
            req.setTitle(chg.getRequirementTitleAfter());
            req.setRequirementText(chg.getRequirementTextAfter());
            req.setComplexityLevel(chg.getComplexityAfter());
            req.setPriority(chg.getPriorityAfter());
            req.setVersionNumber((req.getVersionNumber() != null ? req.getVersionNumber() : 1) + 1);
            return requirementRepository.save(req);
        }

        // Create student-scoped revised requirement so global catalog projects remain untouched for other students
        ProjectRequirement revised = new ProjectRequirement();
        revised.setProject(project);
        revised.setStudentProfile(studentProfile);
        revised.setReqCode(req != null && req.getReqCode() != null ? req.getReqCode() : "REQ-" + System.currentTimeMillis() % 10000);
        revised.setTitle(chg.getRequirementTitleAfter());
        revised.setRequirementText(chg.getRequirementTextAfter());
        revised.setCategory(req != null ? req.getCategory() : "FUNCTIONAL");
        revised.setPriority(chg.getPriorityAfter());
        revised.setComplexityLevel(chg.getComplexityAfter());
        revised.setVersionNumber(req != null ? req.getVersionNumber() + 1 : 1);
        revised.setStatus("ACTIVE");
        return requirementRepository.save(revised);
    }

    private void applyChangeToPlanningInternal(RequirementChangeRequest chg, User actor) {
        Project project = chg.getProject();
        StudentProfile profile = chg.getStudentProfile();
        int shiftDays = chg.getTimelineImpactDays() != null ? chg.getTimelineImpactDays() : 0;
        double addedHours = chg.getAdditionalEffortHours() != null ? chg.getAdditionalEffortHours() : 0.0;

        // 1. Phase 11 & 15: Shift future incomplete milestones & tasks + create change engineering task
        List<ProjectMilestone> milestones = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), profile.getId());

        ProjectMilestone targetMilestone = null;
        for (ProjectMilestone m : milestones) {
            if (m.getStatus() != MilestoneStatus.COMPLETED) {
                if (shiftDays > 0 && m.getDueDate() != null) {
                    m.setDueDate(m.getDueDate().plusDays(shiftDays));
                    milestoneRepository.save(m);
                }
                if (targetMilestone == null) {
                    targetMilestone = m;
                }
            }
        }

        if (targetMilestone == null) {
            targetMilestone = new ProjectMilestone();
            targetMilestone.setProject(project);
            targetMilestone.setStudentProfile(profile);
            targetMilestone.setTitle("Scope Change Implementation (" + chg.getChangeCode() + ")");
            targetMilestone.setDescription("Created automatically from approved change request " + chg.getChangeCode());
            targetMilestone.setOrderIndex(milestones.size() + 1);
            targetMilestone.setStartDate(LocalDate.now());
            targetMilestone.setDueDate(LocalDate.now().plusDays(Math.max(7, shiftDays)));
            targetMilestone.setStatus(MilestoneStatus.IN_PROGRESS);
            targetMilestone = milestoneRepository.save(targetMilestone);
        }

        List<ProjectTask> tasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        if (shiftDays > 0) {
            for (ProjectTask t : tasks) {
                if (t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null) {
                    t.setDueDate(t.getDueDate().plusDays(shiftDays));
                    taskRepository.save(t);
                }
            }
        }

        ProjectTask changeTask = new ProjectTask();
        changeTask.setMilestone(targetMilestone);
        changeTask.setProject(project);
        changeTask.setStudentProfile(profile);
        String rawChangeTitle = "[Change " + chg.getChangeCode() + "] "
                + (chg.getRequirementTitleAfter() != null ? chg.getRequirementTitleAfter().trim() : "Requirement Update");
        String changeDesc = chg.getImplementationImpactSummary();
        if (rawChangeTitle.length() > 200) {
            String truncated = rawChangeTitle.substring(0, 197).trim() + "...";
            changeTask.setTitle(truncated);
            changeDesc = (changeDesc == null || changeDesc.isBlank())
                    ? "Full task title: " + rawChangeTitle
                    : "Full task title: " + rawChangeTitle + "\n\n" + changeDesc;
        } else {
            changeTask.setTitle(rawChangeTitle);
        }
        changeTask.setDescription(changeDesc);
        changeTask.setEstimatedHours(addedHours);
        changeTask.setPriority(chg.getImpactLevel() == ImpactLevel.CRITICAL || chg.getImpactLevel() == ImpactLevel.HIGH
                ? TaskPriority.HIGH : TaskPriority.MEDIUM);
        changeTask.setStatus(TaskStatus.NOT_STARTED);
        changeTask.setStartDate(LocalDate.now());
        changeTask.setDueDate(LocalDate.now().plusDays(Math.max(3, shiftDays)));
        taskRepository.save(changeTask);

        // 2. Phase 14: Persist updated effort estimation snapshot
        Optional<ProjectEffortEstimation> prevEstOpt = effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(project.getId(), profile.getId());
        ProjectEffortEstimation updatedEst = new ProjectEffortEstimation();
        updatedEst.setProject(project);
        updatedEst.setStudentProfile(profile);
        double baseTotal = prevEstOpt.map(ProjectEffortEstimation::getTotalEstimatedHours).orElse(80.0);
        double newTotal = Math.round((baseTotal + addedHours) * 10.0) / 10.0;
        updatedEst.setTotalEstimatedHours(newTotal);
        updatedEst.setOptimisticHours(Math.round(newTotal * 0.85 * 10.0) / 10.0);
        updatedEst.setPessimisticHours(Math.round(newTotal * 1.35 * 10.0) / 10.0);
        double prevWeeks = prevEstOpt.map(ProjectEffortEstimation::getEstimatedDurationWeeks).orElse(6.0);
        double newWeeks = Math.round((prevWeeks + (chg.getTimelineImpactWeeks() != null ? chg.getTimelineImpactWeeks() : 1.0)) * 10.0) / 10.0;
        updatedEst.setEstimatedDurationWeeks(newWeeks);
        updatedEst.setEstimatedCompletionDate(LocalDate.now().plusDays((long) Math.ceil(newWeeks * 7.0)));
        updatedEst.setBaselineDevelopmentHours(prevEstOpt.map(ProjectEffortEstimation::getBaselineDevelopmentHours).orElse(80.0) + addedHours);
        updatedEst.setLearningBufferHours(prevEstOpt.map(ProjectEffortEstimation::getLearningBufferHours).orElse(0.0));
        updatedEst.setComplexityMultiplier(prevEstOpt.map(ProjectEffortEstimation::getComplexityMultiplier).orElse(1.0));
        updatedEst.setTeamCapacityFactor(prevEstOpt.map(ProjectEffortEstimation::getTeamCapacityFactor).orElse(1.0));
        updatedEst.setAssumptions("Recalculated after approved change " + chg.getChangeCode() + " (+" + addedHours + "h). " + chg.getAssumptionsExplanation());
        updatedEst.setEstimatedAt(LocalDateTime.now());
        effortEstimationRepository.save(updatedEst);

        // 3. Phase 11 Risk: Record new requirement-change risk + mitigation action
        Optional<ProjectRiskAssessment> latestAssessment = riskAssessmentRepository
                .findFirstByProjectIdAndStudentProfileIdOrderByAssessedAtDesc(project.getId(), profile.getId());
        ProjectRisk risk = new ProjectRisk();
        latestAssessment.ifPresent(risk::setAssessment);
        risk.setProject(project);
        risk.setStudentProfile(profile);
        risk.setMilestone(targetMilestone);
        risk.setTask(changeTask);
        risk.setTitle("Scope & Architecture Impact from " + chg.getChangeCode() + ": " + chg.getRequirementTitleAfter());
        risk.setCategory(RiskCategory.REQUIREMENT);
        risk.setDescription(chg.getArchitectureImpactSummary());
        risk.setSeverity(mapImpactToRiskSeverity(chg.getImpactLevel()));
        risk.setLikelihood(chg.getImpactLevel() == ImpactLevel.LOW ? RiskLikelihood.LOW : RiskLikelihood.HIGH);
        risk.setImpact(chg.getImpactLevel() == ImpactLevel.CRITICAL || chg.getImpactLevel() == ImpactLevel.HIGH
                ? RiskImpact.HIGH : RiskImpact.MEDIUM);
        risk.setDetectionReason("Approved Phase 20 requirement change (" + chg.getChangeCode() + ") increased effort by +" + addedHours + "h.");
        risk.setRecommendedMitigation(String.join(" ", fromJsonList(chg.getRecommendedMitigationsJson())));
        risk.setStatus(RiskStatus.ACTIVE);
        risk = riskRepository.save(risk);

        RiskMitigationAction mitigation = new RiskMitigationAction();
        mitigation.setProject(project);
        mitigation.setStudentProfile(profile);
        mitigation.setRisk(risk);
        mitigation.setActionTitle("Execute & verify change scope for " + chg.getChangeCode());
        mitigation.setDescription(chg.getImplementationImpactSummary());
        mitigation.setReason("Triggered automatically by Phase 20 approved requirement change.");
        mitigation.setPriority(chg.getImpactLevel() == ImpactLevel.CRITICAL || chg.getImpactLevel() == ImpactLevel.HIGH
                ? MitigationPriority.HIGH : MitigationPriority.MEDIUM);
        mitigation.setEstimatedHours(addedHours);
        mitigation.setStatus(MitigationStatus.OPEN);
        mitigationActionRepository.save(mitigation);

        chg.setStatus(ChangeRequestStatus.APPLIED);
        chg.setAppliedToPlanning(true);
        chg.setAppliedAt(LocalDateTime.now());

        saveHistoryEntry(chg, chg.getRequirement(), project, profile,
                chg.getRequirement() != null ? chg.getRequirement().getVersionNumber() : 1,
                chg.getRequirementTitleAfter(), chg.getRequirementTextAfter(),
                "APPLIED", actor,
                String.format("Applied to planning: added task #%d (+%.1fh), shifted %d milestone(s) by +%dd, updated effort estimation & risks.",
                        changeTask.getId(), addedHours, milestones.size(), shiftDays));
    }

    // ─── Authorization & Security Helpers ─────────────────────────────────────

    private RequirementChangeRequest getAuthorizedChangeRequest(Long changeId, User user) {
        RequirementChangeRequest chg = changeRequestRepository.findById(changeId)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found: " + changeId));
        if (user.getRole() == Role.ADMIN) {
            return chg;
        }
        StudentProfile profile = executionService.resolveStudentProfile(user);
        executionService.getAuthorizedProject(chg.getProject().getId(), profile, user);
        if (!chg.getStudentProfile().getId().equals(profile.getId()) && !isActiveTeamMember(chg.getProject().getId(), user.getId())) {
            throw new AccessDeniedException("Access denied: You do not own this change request.");
        }
        return chg;
    }

    /**
     * Enforces review permission:
     * - ADMIN may approve/reject any change request.
     * - Active Phase 16 team LEAD or REVIEWER on a linked team may approve/reject changes submitted by OTHER teammates.
     * - A student CANNOT approve their own change request.
     */
    private void enforceReviewAuthorization(User reviewer, RequirementChangeRequest chg) {
        if (reviewer.getRole() == Role.ADMIN) {
            return;
        }
        if (chg.getRequestedBy() != null && chg.getRequestedBy().getId().equals(reviewer.getId())) {
            throw new AccessDeniedException("Students cannot approve or reject their own requirement change requests.");
        }
        List<ProjectTeam> teams = teamRepository.findByProjectId(chg.getProject().getId());
        boolean authorizedTeamReviewer = false;
        for (ProjectTeam team : teams) {
            Optional<TeamMember> tm = teamMemberRepository.findByTeamIdAndUserId(team.getId(), reviewer.getId());
            if (tm.isPresent() && tm.get().getInvitationStatus() == TeamInviteStatus.ACTIVE
                    && (tm.get().getTeamRole() == TeamRole.LEAD || tm.get().getTeamRole() == TeamRole.REVIEWER)) {
                authorizedTeamReviewer = true;
                break;
            }
        }
        if (!authorizedTeamReviewer) {
            throw new AccessDeniedException("Only an ADMIN or an authorized team LEAD/REVIEWER (other than the requester) can review change requests.");
        }
    }

    private boolean isActiveTeamMember(Long projectId, Long userId) {
        for (ProjectTeam team : teamRepository.findByProjectId(projectId)) {
            Optional<TeamMember> tm = teamMemberRepository.findByTeamIdAndUserId(team.getId(), userId);
            if (tm.isPresent() && tm.get().getInvitationStatus() == TeamInviteStatus.ACTIVE) {
                return true;
            }
        }
        return false;
    }

    // ─── Utility & Mapping Helpers ────────────────────────────────────────────

    private double extractLargestNumber(String text) {
        if (text == null || text.isBlank()) return 0.0;
        Matcher m = NUMBER_PATTERN.matcher(text);
        double max = 0.0;
        while (m.find()) {
            try {
                double val = Double.parseDouble(m.group(1).replace(",", ""));
                if (val > max) max = val;
            } catch (NumberFormatException ignored) {}
        }
        return max;
    }

    private int levelRank(String level) {
        if (level == null) return 2;
        return switch (level.trim().toUpperCase()) {
            case "LOW", "EASY", "BEGINNER" -> 1;
            case "HIGH", "ADVANCED" -> 3;
            case "CRITICAL" -> 4;
            default -> 2;
        };
    }

    private String normalizeLevel(String val, String fallback) {
        if (val == null || val.isBlank()) return fallback;
        String upper = val.trim().toUpperCase();
        return switch (upper) {
            case "LOW", "MEDIUM", "HIGH", "CRITICAL" -> upper;
            case "EASY", "BEGINNER" -> "LOW";
            case "ADVANCED" -> "CRITICAL";
            default -> fallback;
        };
    }

    private RiskSeverity mapImpactToRiskSeverity(ImpactLevel level) {
        return switch (level) {
            case CRITICAL -> RiskSeverity.CRITICAL;
            case HIGH -> RiskSeverity.HIGH;
            case MEDIUM -> RiskSeverity.MEDIUM;
            case LOW -> RiskSeverity.LOW;
        };
    }

    private void saveHistoryEntry(RequirementChangeRequest chg, ProjectRequirement req, Project proj,
                                  StudentProfile profile, Integer ver, String title, String text,
                                  String action, User actor, String notes) {
        RequirementVersionHistory h = new RequirementVersionHistory();
        h.setChangeRequest(chg);
        h.setRequirement(req);
        h.setProject(proj);
        h.setStudentProfile(profile);
        h.setVersionNumber(ver != null ? ver : 1);
        h.setRequirementTitle(title);
        h.setRequirementText(text != null ? text : "");
        h.setActionType(action);
        h.setActorUsername(actor.getUsername());
        h.setActorRole("ROLE_" + actor.getRole().name());
        h.setNotes(notes);
        versionHistoryRepository.save(h);
    }

    private void logPlatformAudit(User actor, String action, String resourceType, String resourceId, String details) {
        try {
            PlatformAuditLog log = new PlatformAuditLog();
            log.setActorUsername(actor.getUsername());
            log.setActorRole("ROLE_" + actor.getRole().name());
            log.setAction(action);
            log.setResourceType(resourceType);
            log.setResourceId(resourceId);
            log.setOutcome("SUCCESS");
            log.setDetails(details);
            auditLogRepository.save(log);
        } catch (Exception ignored) {}
    }

    private ProjectRequirementDto toRequirementDto(ProjectRequirement r) {
        ProjectRequirementDto dto = new ProjectRequirementDto();
        dto.setId(r.getId());
        dto.setProjectId(r.getProject().getId());
        dto.setReqCode(r.getReqCode() != null ? r.getReqCode() : "REQ-" + r.getId());
        dto.setTitle(r.getTitle() != null ? r.getTitle()
                : (r.getRequirementText().length() > 70 ? r.getRequirementText().substring(0, 70) + "..." : r.getRequirementText()));
        dto.setRequirementText(r.getRequirementText());
        dto.setCategory(r.getCategory());
        dto.setPriority(r.getPriority());
        dto.setComplexityLevel(r.getComplexityLevel());
        dto.setVersionNumber(r.getVersionNumber());
        dto.setStatus(r.getStatus());
        dto.setStudentCustomized(r.getStudentProfile() != null);
        dto.setUpdatedAt(r.getUpdatedAt());
        return dto;
    }

    private ChangeImpactResponseDto mapToResponse(RequirementChangeRequest chg) {
        ChangeImpactResponseDto dto = new ChangeImpactResponseDto();
        dto.setId(chg.getId());
        dto.setProjectId(chg.getProject().getId());
        dto.setProjectTitle(chg.getProject().getTitle());
        dto.setRequirementId(chg.getRequirement() != null ? chg.getRequirement().getId() : null);
        dto.setChangeCode(chg.getChangeCode());
        dto.setRequirementTitleBefore(chg.getRequirementTitleBefore());
        dto.setRequirementTextBefore(chg.getRequirementTextBefore());
        dto.setComplexityBefore(chg.getComplexityBefore());
        dto.setPriorityBefore(chg.getPriorityBefore());
        dto.setRequirementTitleAfter(chg.getRequirementTitleAfter());
        dto.setRequirementTextAfter(chg.getRequirementTextAfter());
        dto.setComplexityAfter(chg.getComplexityAfter());
        dto.setPriorityAfter(chg.getPriorityAfter());
        dto.setChangeReason(chg.getChangeReason());
        dto.setStatus(chg.getStatus());
        dto.setImpactLevel(chg.getImpactLevel());
        dto.setAdditionalEffortHours(chg.getAdditionalEffortHours());
        dto.setTimelineImpactDays(chg.getTimelineImpactDays());
        dto.setTimelineImpactWeeks(chg.getTimelineImpactWeeks());
        dto.setComplexityDeltaScore(chg.getComplexityDeltaScore());
        dto.setTechCompatibilityImpact(chg.getTechCompatibilityImpact());
        dto.setArchitectureImpactSummary(chg.getArchitectureImpactSummary());
        dto.setImplementationImpactSummary(chg.getImplementationImpactSummary());
        dto.setAdditionalSkills(fromJsonList(chg.getAdditionalSkillsJson()));
        dto.setAffectedComponents(fromJsonList(chg.getAffectedComponentsJson()));
        dto.setAffectedMilestones(fromJsonList(chg.getAffectedMilestonesJson()));
        dto.setAffectedTasks(fromJsonList(chg.getAffectedTasksJson()));
        dto.setNewTechnicalRisks(fromJsonList(chg.getNewTechnicalRisksJson()));
        dto.setRecommendedMitigations(fromJsonList(chg.getRecommendedMitigationsJson()));
        dto.setAssumptionsExplanation(chg.getAssumptionsExplanation());
        dto.setRequestedByUsername(chg.getRequestedBy() != null ? chg.getRequestedBy().getUsername() : null);
        dto.setReviewedByUsername(chg.getReviewedBy() != null ? chg.getReviewedBy().getUsername() : null);
        dto.setReviewComments(chg.getReviewComments());
        dto.setReviewedAt(chg.getReviewedAt());
        dto.setAppliedToPlanning(chg.getAppliedToPlanning());
        dto.setAppliedAt(chg.getAppliedAt());
        dto.setCreatedAt(chg.getCreatedAt());
        dto.setHistory(versionHistoryRepository.findByChangeRequestIdOrderByCreatedAtAsc(chg.getId())
                .stream().map(this::toHistoryDto).collect(Collectors.toList()));
        return dto;
    }

    private RequirementVersionHistoryDto toHistoryDto(RequirementVersionHistory h) {
        RequirementVersionHistoryDto dto = new RequirementVersionHistoryDto();
        dto.setId(h.getId());
        dto.setChangeRequestId(h.getChangeRequest() != null ? h.getChangeRequest().getId() : null);
        dto.setRequirementId(h.getRequirement() != null ? h.getRequirement().getId() : null);
        dto.setVersionNumber(h.getVersionNumber());
        dto.setRequirementTitle(h.getRequirementTitle());
        dto.setRequirementText(h.getRequirementText());
        dto.setActionType(h.getActionType());
        dto.setActorUsername(h.getActorUsername());
        dto.setActorRole(h.getActorRole());
        dto.setNotes(h.getNotes());
        dto.setCreatedAt(h.getCreatedAt());
        return dto;
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); }
        catch (Exception e) { return "[]"; }
    }

    private List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); }
        catch (Exception e) { return Collections.emptyList(); }
    }
}
