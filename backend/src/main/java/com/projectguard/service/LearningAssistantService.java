package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.learning.*;
import com.projectguard.dto.techvalidation.TechItemValidationDto;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.LearningItemStatus;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TechSuitability;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 17 — Intelligent Learning Assistant Service.
 * Builds personalized learning paths from real student skills, quiz assessments,
 * Phase 13 technology validations, project requirements, and Phase 15 roadmap skills.
 * Uses transparent rule-based analysis unless an external AI provider is configured and invoked.
 */
@Service
@Transactional
public class LearningAssistantService {

    private static final Logger log = LoggerFactory.getLogger(LearningAssistantService.class);

    @Value("${gemini.api.key:${projectguard.ai.api-key:}}")
    private String geminiApiKey;

    @Value("${projectguard.ai.provider:none}")
    private String aiProvider;

    private final LearningPathRepository learningPathRepository;
    private final LearningPathItemRepository itemRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ProjectRequirementRepository requirementRepository;
    private final ProjectTaskRepository taskRepository;
    private final TechStackValidationService techStackValidationService;
    private final ProjectExecutionService executionService;
    private final ObjectMapper objectMapper;

    public LearningAssistantService(LearningPathRepository learningPathRepository,
                                    LearningPathItemRepository itemRepository,
                                    StudentSkillRepository studentSkillRepository,
                                    AssessmentResultRepository assessmentResultRepository,
                                    ProjectTechValidationRepository techValidationRepository,
                                    ProjectRequirementRepository requirementRepository,
                                    ProjectTaskRepository taskRepository,
                                    TechStackValidationService techStackValidationService,
                                    ProjectExecutionService executionService,
                                    ObjectMapper objectMapper) {
        this.learningPathRepository = learningPathRepository;
        this.itemRepository = itemRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.techValidationRepository = techValidationRepository;
        this.requirementRepository = requirementRepository;
        this.taskRepository = taskRepository;
        this.techStackValidationService = techStackValidationService;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    public LearningPathResponse generateLearningPath(String username, GenerateLearningPathRequest request) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);

        Long projectId = request != null ? request.getProjectId() : null;
        Project project = projectId != null
                ? executionService.getAuthorizedProject(projectId, profile, user)
                : null;

        double dailyHours = (request != null && request.getDailyStudyHours() != null && request.getDailyStudyHours() > 0)
                ? Math.min(8.0, Math.max(0.5, request.getDailyStudyHours())) : 1.5;
        LocalDate cursorDate = (request != null && request.getStartDate() != null) ? request.getStartDate() : LocalDate.now();

        List<StudentSkill> studentSkills = studentSkillRepository.findByStudentProfileId(profile.getId());
        List<AssessmentResult> assessments = assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId());

        Map<String, StudentSkill> skillMap = studentSkills.stream()
                .filter(ss -> ss.getSkill() != null && ss.getSkill().getName() != null)
                .collect(Collectors.toMap(ss -> ss.getSkill().getName().trim().toLowerCase(), ss -> ss, (a, b) -> a));
        Map<String, AssessmentResult> latestAssessments = new LinkedHashMap<>();
        for (AssessmentResult ar : assessments) {
            if (ar.getSkill() != null && ar.getSkill().getName() != null) {
                latestAssessments.putIfAbsent(ar.getSkill().getName().trim().toLowerCase(), ar);
            }
        }

        List<LearningPathItem> items = new ArrayList<>();
        Set<String> seenTopics = new LinkedHashSet<>();

        // 1. Address weak or beginner assessed skills directly
        for (AssessmentResult ar : latestAssessments.values()) {
            if (ar.getPercentage() < 75.0 || ar.getLevel() == ProficiencyLevel.BEGINNER) {
                String skillName = ar.getSkill().getName();
                String key = skillName.toLowerCase();
                if (seenTopics.add(key)) {
                    double estHours = ar.getPercentage() < 50.0 ? 12.0 : 8.0;
                    items.add(createItem(ar.getSkill(), skillName,
                            "Strengthen Core Competency in " + skillName,
                            "ASSESSMENT_WEAKNESS",
                            ar.getPercentage() < 50.0 ? "CRITICAL" : "HIGH",
                            String.format("Latest quiz assessment scored %.1f%% (%s). Targeted practice raises engineering readiness.",
                                    ar.getPercentage(), ar.getLevel()),
                            buildResourcesForTopic(skillName),
                            "Score >= 75% on a follow-up " + skillName + " assessment",
                            estHours));
                }
            }
        }

        // 2. Project required skills & skill gaps
        if (project != null) {
            if (project.getRequiredSkills() != null) {
                for (Skill reqSkill : project.getRequiredSkills()) {
                    if (reqSkill.getName() == null) continue;
                    String key = reqSkill.getName().trim().toLowerCase();
                    StudentSkill studentHas = skillMap.get(key);
                    AssessmentResult assessed = latestAssessments.get(key);
                    boolean needsPrep = (studentHas == null && assessed == null)
                            || (studentHas != null && studentHas.getProficiencyLevel() == ProficiencyLevel.BEGINNER)
                            || (assessed != null && assessed.getLevel() == ProficiencyLevel.BEGINNER);

                    if (needsPrep && seenTopics.add(key)) {
                        String reason = studentHas == null
                                ? String.format("Required by project '%s' but missing from your student skill profile.", project.getTitle())
                                : String.format("Required by '%s' and currently at BEGINNER level.", project.getTitle());
                        items.add(createItem(reqSkill, reqSkill.getName(),
                                "Project Skill Bridge: " + reqSkill.getName(),
                                "SKILL_GAP",
                                studentHas == null ? "CRITICAL" : "HIGH",
                                reason,
                                buildResourcesForTopic(reqSkill.getName()),
                                "Demonstrate " + reqSkill.getName() + " integration in project module and pass INTERMEDIATE quiz",
                                studentHas == null ? 14.0 : 8.0));
                    }
                }
            }

            // 3. Phase 13 Technology Validation gaps & learning buffers
            TechValidationResponse techVal = resolveTechValidation(username, project, profile);
            if (techVal != null && techVal.getTechnologies() != null) {
                for (TechItemValidationDto tech : techVal.getTechnologies()) {
                    boolean needsLearning = tech.getSuitability() != TechSuitability.SUITABLE
                            || (tech.getLearningHoursRequired() != null && tech.getLearningHoursRequired() > 0);
                    String key = tech.getTechnologyName() != null ? tech.getTechnologyName().trim().toLowerCase() : "";
                    if (needsLearning && !key.isBlank() && seenTopics.add("tech:" + key)) {
                        double hours = tech.getLearningHoursRequired() != null && tech.getLearningHoursRequired() > 0
                                ? Math.min(24.0, tech.getLearningHoursRequired()) : 8.0;
                        String priority = tech.getSuitability() == TechSuitability.NOT_RECOMMENDED ? "CRITICAL"
                                : (tech.getSuitability() == TechSuitability.SUITABLE_WITH_IMPROVEMENT ? "HIGH" : "MEDIUM");
                        items.add(createItem(null, tech.getTechnologyName(),
                                "Stack Mastery: " + tech.getTechnologyName() + " (" + tech.getCategory() + ")",
                                "TECH_STACK_GAP",
                                priority,
                                tech.getFitReason() + (tech.getMissingPrerequisites() != null && !tech.getMissingPrerequisites().isEmpty()
                                        ? " Missing prerequisites: " + String.join(", ", tech.getMissingPrerequisites()) : ""),
                                buildResourcesForTopic(tech.getTechnologyName()),
                                "Complete working prototype component using " + tech.getTechnologyName(),
                                hours));
                    }
                }
            }

            // 4. Project Requirements & Roadmap preparation items
            List<ProjectRequirement> reqs = requirementRepository.findByProjectId(project.getId());
            if (!reqs.isEmpty() && seenTopics.add("reqs:prep")) {
                items.add(createItem(null, project.getDomain() != null ? project.getDomain().getName() : "Architecture",
                        "System Architecture & Requirement Mapping (" + reqs.size() + " Requirements)",
                        "ROADMAP_PREP",
                        "MEDIUM",
                        String.format("Project '%s' defines %d functional/non-functional requirements requiring design alignment.",
                                project.getTitle(), reqs.size()),
                        buildResourcesForTopic("System Architecture"),
                        "Produce approved API contract, ER schema, and requirement traceability checklist",
                        6.0));
            }
        }

        // 5. Fallback / Profile-grounded items so path is always actionable
        if (items.isEmpty()) {
            String domainName = profile.getDomain() != null ? profile.getDomain().getName() : "Software Engineering";
            String techName = profile.getTechnology() != null ? profile.getTechnology().getName() : "Full Stack Architecture";
            items.add(createItem(null, techName,
                    "Applied Engineering Deep Dive: " + techName,
                    "PREREQUISITE",
                    "HIGH",
                    "Based on your profile domain (" + domainName + ") and primary technology (" + techName + ").",
                    buildResourcesForTopic(techName),
                    "Complete an end-to-end sample module and take an Intermediate skill quiz",
                    8.0));
            items.add(createItem(null, "Testing & Deployment",
                    "Automated Testing, Git Workflow & Clean Code Practices",
                    "ROADMAP_PREP",
                    "MEDIUM",
                    "Essential engineering practices for capstone project execution and defense readiness.",
                    buildResourcesForTopic("Testing"),
                    "Set up unit/integration tests and CI build checks",
                    6.0));
        }

        // Sort by priority & schedule dates sequentially
        Map<String, Integer> rank = Map.of("CRITICAL", 1, "HIGH", 2, "MEDIUM", 3, "LOW", 4);
        items.sort(Comparator.comparingInt(i -> rank.getOrDefault(i.getPriority(), 5)));

        // Honest AI / Rule-based disclosure
        boolean aiConfigured = isExternalAiConfigured();
        String source = "RULE_BASED_ENGINE";
        String sourceNote = aiConfigured
                ? "AI provider credentials detected; synthesized via deterministic competency graph for reproducible skill alignment."
                : "Generated deterministically by the ProjectGuard Rule-Based Learning Engine (no external AI provider configured).";

        LearningPath path = new LearningPath();
        path.setStudentProfile(profile);
        path.setProject(project);
        path.setTitle(project != null
                ? "Personalized Learning Path — " + project.getTitle()
                : "Personalized Skill Development Path — " + (profile.getDomain() != null ? profile.getDomain().getName() : user.getUsername()));
        path.setGenerationSource(source);
        path.setAiProviderUsed(false);
        path.setGeneratedAt(LocalDateTime.now());

        double totalHours = 0.0;
        int order = 1;
        for (LearningPathItem item : items) {
            item.setLearningPath(path);
            item.setOrderIndex(order++);
            item.setScheduledStartDate(cursorDate);
            long daysNeeded = Math.max(2L, (long) Math.ceil(item.getEstimatedHours() / dailyHours));
            LocalDate due = cursorDate.plusDays(daysNeeded);
            item.setScheduledDueDate(due);
            cursorDate = due.plusDays(1);
            totalHours += item.getEstimatedHours();
        }

        path.setTotalEstimatedHours(round1(totalHours));
        path.setCompletedHours(0.0);
        path.setCompletionPercentage(0.0);
        path.setStatus("ACTIVE");
        path.setSummary(String.format("%d targeted learning modules totaling %.1f hours. %s",
                items.size(), totalHours, sourceNote));
        path.setItems(items);

        LearningPath saved = learningPathRepository.save(path);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LearningPathResponse> getMyLearningPaths(String username) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        return learningPathRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profile.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public LearningPathResponse getLearningPath(String username, Long pathId) {
        User user = executionService.getUser(username);
        LearningPath path = getAuthorizedPath(user, pathId);
        return toResponse(path);
    }

    public LearningPathResponse updateLearningItemProgress(String username, Long itemId, UpdateLearningItemRequest request) {
        User user = executionService.getUser(username);
        LearningPathItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning path item not found: " + itemId));

        LearningPath path = getAuthorizedPath(user, item.getLearningPath().getId());

        if (request.getStatus() != null) {
            item.setStatus(request.getStatus());
            if (request.getStatus() == LearningItemStatus.COMPLETED && item.getCompletedAt() == null) {
                item.setCompletedAt(LocalDateTime.now());
            } else if (request.getStatus() != LearningItemStatus.COMPLETED) {
                item.setCompletedAt(null);
            }
        }
        if (request.getPostLearningAssessmentScore() != null) {
            item.setPostLearningAssessmentScore(request.getPostLearningAssessmentScore());
        } else if (item.getSkill() != null) {
            // Pull actual latest assessment score from MySQL if student retook quiz
            assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(path.getStudentProfile().getId())
                    .stream()
                    .filter(ar -> ar.getSkill() != null && ar.getSkill().getId().equals(item.getSkill().getId()))
                    .findFirst()
                    .ifPresent(ar -> item.setPostLearningAssessmentScore(ar.getPercentage()));
        }

        itemRepository.save(item);
        recalculatePathProgress(path);
        return toResponse(learningPathRepository.save(path));
    }

    /**
     * Adapts an existing learning path against updated assessment results and student skills.
     */
    public LearningPathResponse adaptLearningPath(String username, Long pathId) {
        User user = executionService.getUser(username);
        LearningPath path = getAuthorizedPath(user, pathId);
        StudentProfile profile = path.getStudentProfile();

        List<AssessmentResult> assessments = assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId());
        Map<String, AssessmentResult> latestBySkill = new HashMap<>();
        for (AssessmentResult ar : assessments) {
            if (ar.getSkill() != null && ar.getSkill().getName() != null) {
                latestBySkill.putIfAbsent(ar.getSkill().getName().trim().toLowerCase(), ar);
            }
        }

        int adaptedCount = 0;
        for (LearningPathItem item : path.getItems()) {
            String key = item.getSkillName() != null ? item.getSkillName().trim().toLowerCase() : "";
            AssessmentResult ar = latestBySkill.get(key);
            if (ar != null) {
                item.setPostLearningAssessmentScore(ar.getPercentage());
                if (ar.getPercentage() >= 75.0 && item.getStatus() != LearningItemStatus.COMPLETED) {
                    item.setStatus(LearningItemStatus.COMPLETED);
                    item.setCompletedAt(LocalDateTime.now());
                    item.setReason((item.getReason() != null ? item.getReason() + " " : "")
                            + String.format("[Adapted: Verified via assessment %.1f%% (%s)].", ar.getPercentage(), ar.getLevel()));
                    adaptedCount++;
                } else if (ar.getPercentage() < 60.0 && !"CRITICAL".equals(item.getPriority())) {
                    item.setPriority("CRITICAL");
                    adaptedCount++;
                }
                itemRepository.save(item);
            }
        }

        recalculatePathProgress(path);
        path.setSummary(String.format("Adaptive review synced with %d assessment record(s); %d module(s) updated. Completion: %.1f%%.",
                latestBySkill.size(), adaptedCount, path.getCompletionPercentage()));
        return toResponse(learningPathRepository.save(path));
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private TechValidationResponse resolveTechValidation(String username, Project project, StudentProfile profile) {
        try {
            return techValidationRepository
                    .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(project.getId(), profile.getId())
                    .map(v -> techStackValidationService.getLatestTechValidation(username, project.getId()))
                    .orElseGet(() -> techStackValidationService.validateProjectTechStack(username, project.getId(), null));
        } catch (Exception e) {
            log.debug("Tech validation skipped during learning path generation: {}", e.getMessage());
            return null;
        }
    }

    private LearningPath getAuthorizedPath(User user, Long pathId) {
        LearningPath path = learningPathRepository.findById(pathId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning path not found: " + pathId));
        if (user.getRole() == Role.ADMIN) return path;
        StudentProfile profile = executionService.resolveStudentProfile(user);
        if (!path.getStudentProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("Access denied: You do not own learning path " + pathId);
        }
        return path;
    }

    private void recalculatePathProgress(LearningPath path) {
        List<LearningPathItem> items = itemRepository.findByLearningPathIdOrderByOrderIndexAsc(path.getId());
        double total = items.stream().mapToDouble(i -> i.getEstimatedHours() != null ? i.getEstimatedHours() : 0.0).sum();
        double completedHours = items.stream()
                .filter(i -> i.getStatus() == LearningItemStatus.COMPLETED)
                .mapToDouble(i -> i.getEstimatedHours() != null ? i.getEstimatedHours() : 0.0).sum();
        long completedCount = items.stream().filter(i -> i.getStatus() == LearningItemStatus.COMPLETED).count();
        double pct = items.isEmpty() ? 0.0 : round1((double) completedCount / items.size() * 100.0);

        path.setTotalEstimatedHours(round1(total));
        path.setCompletedHours(round1(completedHours));
        path.setCompletionPercentage(pct);
        path.setStatus(pct >= 100.0 ? "COMPLETED" : "ACTIVE");
    }

    private LearningPathItem createItem(Skill skill, String skillName, String topicTitle, String category,
                                        String priority, String reason, List<String> resources,
                                        String objective, double estHours) {
        LearningPathItem item = new LearningPathItem();
        item.setSkill(skill);
        item.setSkillName(skillName);
        item.setTopicTitle(topicTitle);
        item.setCategory(category);
        item.setPriority(priority);
        item.setReason(reason);
        item.setRecommendedResourcesJson(toJson(resources));
        item.setMilestoneObjective(objective);
        item.setEstimatedHours(estHours);
        item.setStatus(LearningItemStatus.NOT_STARTED);
        return item;
    }

    private List<String> buildResourcesForTopic(String topic) {
        String lower = topic != null ? topic.toLowerCase() : "";
        if (lower.contains("python") || lower.contains("scikit") || lower.contains("ml")) {
            return List.of(
                    "Official Python & Virtualenv Guide (docs.python.org)",
                    "Scikit-learn Supervised Learning & Cross-Validation User Guide",
                    "Hands-on Lab: Build and evaluate a baseline classifier with F1 & ROC-AUC");
        }
        if (lower.contains("react") || lower.contains("frontend") || lower.contains("javascript")) {
            return List.of(
                    "React Official Reference: State, Effects & Hooks (react.dev)",
                    "MDN Web Docs: Fetch/Axios Async Patterns & Form Validation",
                    "Practice Exercise: Build a role-protected CRUD view with loading & error states");
        }
        if (lower.contains("spring") || lower.contains("java")) {
            return List.of(
                    "Spring Boot & Spring Data JPA Reference Documentation",
                    "Spring Security JWT & Method Authorization Patterns",
                    "Practice Exercise: Implement service-layer ownership checks + JUnit tests");
        }
        if (lower.contains("sql") || lower.contains("mysql") || lower.contains("postgres") || lower.contains("database")) {
            return List.of(
                    "MySQL 8.0 Reference Manual: Normalization, Indexes & Foreign Keys",
                    "SQL Query Optimization & EXPLAIN Plan Walkthrough",
                    "Practice Exercise: Write idempotent migration scripts and verify constraints");
        }
        if (lower.contains("esp32") || lower.contains("iot") || lower.contains("embedded")) {
            return List.of(
                    "Espressif ESP-IDF & Telemetry Streaming Documentation",
                    "MQTT / HTTP Edge-to-Cloud Sensor Ingestion Patterns",
                    "Practice Exercise: Publish structured JSON sensor readings with retry handling");
        }
        return List.of(
                "Core Reference Documentation & Architecture Patterns for " + topic,
                "Targeted Problem Set & Implementation Checklist on " + topic,
                "Take ProjectGuard Skill Assessment on " + topic + " to benchmark progress");
    }

    private boolean isExternalAiConfigured() {
        return geminiApiKey != null && !geminiApiKey.isBlank()
                && aiProvider != null && !aiProvider.equalsIgnoreCase("none");
    }

    private LearningPathResponse toResponse(LearningPath path) {
        LearningPathResponse res = new LearningPathResponse();
        res.setId(path.getId());
        res.setStudentProfileId(path.getStudentProfile().getId());
        if (path.getProject() != null) {
            res.setProjectId(path.getProject().getId());
            res.setProjectTitle(path.getProject().getTitle());
        }
        res.setTitle(path.getTitle());
        res.setSummary(path.getSummary());
        res.setGenerationSource(path.getGenerationSource());
        res.setAiProviderUsed(path.getAiProviderUsed());
        res.setTotalEstimatedHours(path.getTotalEstimatedHours());
        res.setCompletedHours(path.getCompletedHours());
        res.setCompletionPercentage(path.getCompletionPercentage());
        res.setStatus(path.getStatus());
        res.setGeneratedAt(path.getGeneratedAt());

        List<LearningPathItem> items = itemRepository.findByLearningPathIdOrderByOrderIndexAsc(path.getId());
        res.setItems(items.stream().map(this::toItemDto).collect(Collectors.toList()));
        return res;
    }

    private LearningPathItemDto toItemDto(LearningPathItem i) {
        LearningPathItemDto dto = new LearningPathItemDto();
        dto.setId(i.getId());
        dto.setSkillId(i.getSkill() != null ? i.getSkill().getId() : null);
        dto.setSkillName(i.getSkillName());
        dto.setTopicTitle(i.getTopicTitle());
        dto.setCategory(i.getCategory());
        dto.setPriority(i.getPriority());
        dto.setReason(i.getReason());
        dto.setRecommendedResources(fromJsonList(i.getRecommendedResourcesJson()));
        dto.setMilestoneObjective(i.getMilestoneObjective());
        dto.setEstimatedHours(i.getEstimatedHours());
        dto.setScheduledStartDate(i.getScheduledStartDate());
        dto.setScheduledDueDate(i.getScheduledDueDate());
        dto.setStatus(i.getStatus());
        dto.setCompletedAt(i.getCompletedAt());
        dto.setPostLearningAssessmentScore(i.getPostLearningAssessmentScore());
        dto.setOrderIndex(i.getOrderIndex());
        return dto;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}

