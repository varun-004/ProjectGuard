package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.techvalidation.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TechSuitability;
import com.projectguard.entity.enums.TechValidationStatus;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class TechStackValidationService {

    private static final Logger log = LoggerFactory.getLogger(TechStackValidationService.class);

    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final TechnologyRepository technologyRepository;
    private final ProjectTechnologyRepository projectTechnologyRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final ProjectTechValidationRepository techValidationRepository;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TeamMemberRepository teamMemberRepository;

    public TechStackValidationService(ProjectRepository projectRepository,
                                      StudentProfileRepository studentProfileRepository,
                                      UserRepository userRepository,
                                      TechnologyRepository technologyRepository,
                                      ProjectTechnologyRepository projectTechnologyRepository,
                                      StudentSkillRepository studentSkillRepository,
                                      AssessmentResultRepository assessmentResultRepository,
                                      ProjectTechValidationRepository techValidationRepository,
                                      ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.technologyRepository = technologyRepository;
        this.projectTechnologyRepository = projectTechnologyRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.techValidationRepository = techValidationRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Validates the technology stack for a given project and authenticated student.
     */
    public TechValidationResponse validateProjectTechStack(String username, Long projectId, TechValidationRequest request) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        // Resolve technologies: either from custom IDs or from project_technologies / project domain
        List<Technology> selectedTechnologies = resolveTechnologies(project, request);

        // Student's assessed skills and profile skills (latest attempt per skill)
        List<StudentSkill> studentSkills = studentSkillRepository.findByStudentProfileId(profile.getId());
        List<AssessmentResult> assessments = assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId());

        Map<String, StudentSkill> skillMap = studentSkills.stream()
                .filter(ss -> ss.getSkill() != null && ss.getSkill().getName() != null)
                .collect(Collectors.toMap(ss -> ss.getSkill().getName().trim().toLowerCase(), ss -> ss, (a, b) -> a));

        Map<String, AssessmentResult> assessmentMap = new HashMap<>();
        for (AssessmentResult ar : assessments) {
            if (ar.getSkill() != null && ar.getSkill().getName() != null) {
                String key = ar.getSkill().getName().trim().toLowerCase();
                AssessmentResult existing = assessmentMap.get(key);
                if (existing == null || isLaterAssessment(existing, ar)) {
                    assessmentMap.put(key, ar);
                }
            }
        }

        // Validate each technology
        List<TechItemValidationDto> itemValidations = new ArrayList<>();
        Map<String, Boolean> layerCoverage = new LinkedHashMap<>();
        layerCoverage.put("FRONTEND", false);
        layerCoverage.put("BACKEND", false);
        layerCoverage.put("DATABASE", false);
        layerCoverage.put("AI_ML", false);
        layerCoverage.put("DEVOPS_CLOUD", false);

        int suitableCount = 0;
        int warningCount = 0;
        int notRecommendedCount = 0;
        double totalItemScore = 0.0;

        for (Technology tech : selectedTechnologies) {
            TechItemValidationDto item = validateSingleTechnology(tech, project, skillMap, assessmentMap);
            itemValidations.add(item);

            String cat = item.getCategory();
            if (layerCoverage.containsKey(cat)) {
                layerCoverage.put(cat, true);
            }

            if (item.getSuitability() == TechSuitability.SUITABLE) {
                suitableCount++;
            } else if (item.getSuitability() == TechSuitability.SUITABLE_WITH_IMPROVEMENT) {
                warningCount++;
            } else {
                notRecommendedCount++;
            }
            totalItemScore += item.getCompatibilityScore();
        }

        // Cross-Technology Stack Compatibility Analysis
        List<String> stackIssues = checkStackConflicts(selectedTechnologies);
        double stackCompatibilityPenalty = stackIssues.size() * 10.0;

        // Architectural Completeness Penalty
        boolean hasBackend = Boolean.TRUE.equals(layerCoverage.get("BACKEND"));
        boolean hasDatabase = Boolean.TRUE.equals(layerCoverage.get("DATABASE"));
        boolean hasFrontend = Boolean.TRUE.equals(layerCoverage.get("FRONTEND"));

        List<String> recommendations = new ArrayList<>();
        if (!hasBackend) {
            recommendations.add("Architectural Gap: No dedicated backend framework detected. Select a backend technology (e.g. Spring Boot, FastAPI, Node.js).");
            stackCompatibilityPenalty += 15.0;
        }
        if (!hasDatabase) {
            recommendations.add("Architectural Gap: No database technology selected. Select a persistent storage solution (e.g. PostgreSQL, MySQL, MongoDB).");
            stackCompatibilityPenalty += 15.0;
        }
        if (!hasFrontend) {
            recommendations.add("Architectural Gap: No client or user interface technology selected. Add a frontend interface (e.g. React, Vite, Tailwind).");
            stackCompatibilityPenalty += 10.0;
        }

        double rawScore = selectedTechnologies.isEmpty() ? 50.0 : (totalItemScore / selectedTechnologies.size());
        double overallScore = Math.max(10.0, Math.min(100.0, Math.round((rawScore - stackCompatibilityPenalty) * 10.0) / 10.0));

        TechValidationStatus overallStatus;
        if (notRecommendedCount > 0 || overallScore < 60.0) {
            overallStatus = TechValidationStatus.NEEDS_REVISION;
        } else if (warningCount > 0 || overallScore < 80.0 || !stackIssues.isEmpty()) {
            overallStatus = TechValidationStatus.WARNING;
        } else {
            overallStatus = TechValidationStatus.VALIDATED;
        }

        String summary = String.format("Tech stack evaluated with %d technologies: %d suitable, %d need skill improvement, %d not recommended. Overall compatibility score: %.1f/100 (%s).",
                selectedTechnologies.size(), suitableCount, warningCount, notRecommendedCount, overallScore, overallStatus);

        StringBuilder stackCompAnalysis = new StringBuilder();
        if (stackIssues.isEmpty()) {
            stackCompAnalysis.append("The selected technologies form a coherent, industry-standard stack with high cross-component interoperability.");
        } else {
            stackCompAnalysis.append("Stack friction detected: ").append(String.join("; ", stackIssues));
        }

        // Add learning and alternative recommendations
        for (TechItemValidationDto item : itemValidations) {
            if (!item.getLearningRecommendations().isEmpty()) {
                recommendations.addAll(item.getLearningRecommendations());
            }
            if (item.getSuitability() == TechSuitability.NOT_RECOMMENDED && !item.getAlternatives().isEmpty()) {
                recommendations.add(String.format("Consider replacing '%s' with '%s' to better align with current student proficiency.",
                        item.getTechnologyName(), String.join(" or ", item.getAlternatives())));
            }
        }

        // Persist validation record
        ProjectTechValidation validation = new ProjectTechValidation();
        validation.setProject(project);
        validation.setStudentProfile(profile);
        validation.setOverallScore(overallScore);
        validation.setStatus(overallStatus);
        validation.setSummary(summary);
        validation.setArchitecturalCoverage(toJson(layerCoverage));
        validation.setValidationDetailsJson(toJson(itemValidations));
        validation.setRecommendationsJson(toJson(recommendations));
        validation.setValidatedAt(LocalDateTime.now());

        ProjectTechValidation saved = techValidationRepository.save(validation);

        // Build Response DTO
        TechValidationResponse response = new TechValidationResponse();
        response.setId(saved.getId());
        response.setProjectId(project.getId());
        response.setProjectTitle(project.getTitle());
        response.setStudentProfileId(profile.getId());
        response.setStudentName(user.getName() != null ? user.getName() : user.getUsername());
        response.setOverallScore(overallScore);
        response.setStatus(overallStatus);
        response.setSummary(summary);
        response.setArchitecturalCoverage(layerCoverage);
        response.setTechnologies(itemValidations);
        response.setStackCompatibilityAnalysis(stackCompAnalysis.toString());
        response.setRecommendations(recommendations);
        response.setValidatedAt(saved.getValidatedAt());

        return response;
    }

    /**
     * Retrieves the latest technology validation report for a project and student.
     */
    @Transactional(readOnly = true)
    public TechValidationResponse getLatestTechValidation(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        ProjectTechValidation val = techValidationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(project.getId(), profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No technology validation found for project " + projectId));

        return mapToResponse(val);
    }

    private TechItemValidationDto validateSingleTechnology(Technology tech,
                                                          Project project,
                                                          Map<String, StudentSkill> skillMap,
                                                          Map<String, AssessmentResult> assessmentMap) {
        TechItemValidationDto dto = new TechItemValidationDto();
        dto.setTechnologyId(tech.getId());
        dto.setTechnologyName(tech.getName());

        String category = categorizeTechnology(tech.getName());
        dto.setCategory(category);

        String techLower = tech.getName().trim().toLowerCase();
        StudentSkill matchingSkill = skillMap.get(techLower);
        AssessmentResult matchingAssessment = assessmentMap.get(techLower);

        // Also check if tech has child skills
        if (matchingSkill == null && tech.getSkills() != null) {
            for (Skill s : tech.getSkills()) {
                if (s.getName() != null && skillMap.containsKey(s.getName().trim().toLowerCase())) {
                    matchingSkill = skillMap.get(s.getName().trim().toLowerCase());
                    break;
                }
            }
        }
        if (matchingAssessment == null && tech.getSkills() != null) {
            for (Skill s : tech.getSkills()) {
                if (s.getName() != null && assessmentMap.containsKey(s.getName().trim().toLowerCase())) {
                    AssessmentResult cand = assessmentMap.get(s.getName().trim().toLowerCase());
                    if (matchingAssessment == null || isLaterAssessment(matchingAssessment, cand)) {
                        matchingAssessment = cand;
                    }
                }
            }
        }

        // Determine suitability based on student's verified assessments and proficiency
        double compScore;
        TechSuitability suitability;
        String fitReason;
        double learningHours;
        List<String> missingPrereqs = new ArrayList<>();
        List<String> alternatives = new ArrayList<>();
        List<String> learningRecs = new ArrayList<>();

        populatePrerequisitesAndAlternatives(techLower, missingPrereqs, alternatives);

        boolean isAdvancedProject = project.getComplexityLevel() != null &&
                (project.getComplexityLevel().equalsIgnoreCase("COMPLEX") || project.getComplexityLevel().equalsIgnoreCase("ADVANCED"));

        if (matchingAssessment != null && matchingAssessment.getLevel() == ProficiencyLevel.ADVANCED) {
            compScore = 95.0;
            suitability = TechSuitability.SUITABLE;
            fitReason = String.format("Verified ADVANCED proficiency (%d%% in assessment) demonstrates full mastery.", Math.round(matchingAssessment.getPercentage()));
            learningHours = 0.0;
        } else if (matchingAssessment != null && matchingAssessment.getLevel() == ProficiencyLevel.INTERMEDIATE) {
            compScore = 85.0;
            suitability = TechSuitability.SUITABLE;
            fitReason = String.format("Verified INTERMEDIATE proficiency (%d%% in assessment). Ready for production implementation.", Math.round(matchingAssessment.getPercentage()));
            learningHours = 5.0;
        } else if (matchingAssessment != null && matchingAssessment.getLevel() == ProficiencyLevel.BEGINNER) {
            compScore = 55.0;
            suitability = TechSuitability.SUITABLE_WITH_IMPROVEMENT;
            fitReason = String.format("Latest formal assessment shows BEGINNER proficiency (%d%%). Requires prerequisite practice before core delivery.", Math.round(matchingAssessment.getPercentage()));
            learningHours = 20.0;
            learningRecs.add(String.format("Complete 20h prerequisite module on %s fundamentals to close recent assessment gap.", tech.getName()));
        } else if (matchingSkill != null && (matchingSkill.getProficiencyLevel() == ProficiencyLevel.ADVANCED || matchingSkill.getProficiencyLevel() == ProficiencyLevel.INTERMEDIATE)) {
            compScore = 80.0;
            suitability = TechSuitability.SUITABLE;
            fitReason = String.format("Documented profile proficiency: %s (%.1f yrs experience). Suitable for project requirements.", matchingSkill.getProficiencyLevel(), matchingSkill.getYearsOfExperience());
            learningHours = 8.0;
        } else if (matchingSkill != null && matchingSkill.getProficiencyLevel() == ProficiencyLevel.BEGINNER) {
            compScore = 65.0;
            suitability = TechSuitability.SUITABLE_WITH_IMPROVEMENT;
            fitReason = "Student has BEGINNER knowledge. Requires preliminary practice tutorials before core sprint delivery.";
            learningHours = 20.0;
            learningRecs.add(String.format("Complete 20h prerequisite module on %s fundamentals and syntax.", tech.getName()));
        } else {
            // Student does not have this skill listed
            if (isAdvancedProject) {
                compScore = 45.0;
                suitability = TechSuitability.NOT_RECOMMENDED;
                fitReason = String.format("No documented experience in %s for an ADVANCED complexity project. Poses significant delivery risk.", tech.getName());
                learningHours = 40.0;
                learningRecs.add(String.format("High learning curve for %s: requires dedicated 40h ramp-up or adoption of a familiar alternative.", tech.getName()));
            } else {
                compScore = 60.0;
                suitability = TechSuitability.SUITABLE_WITH_IMPROVEMENT;
                fitReason = String.format("No prior experience in %s, but manageable within moderate project complexity.", tech.getName());
                learningHours = 25.0;
                learningRecs.add(String.format("Dedicate 25h during Sprint 1 to hands-on exercises in %s.", tech.getName()));
            }
        }

        dto.setCompatibilityScore(compScore);
        dto.setSuitability(suitability);
        dto.setFitReason(fitReason);
        dto.setMissingPrerequisites(missingPrereqs);
        dto.setAlternatives(alternatives);
        dto.setLearningRecommendations(learningRecs);
        dto.setLearningHoursRequired(learningHours);

        return dto;
    }

    private String categorizeTechnology(String name) {
        if (name == null) return "BACKEND";
        String lower = name.toLowerCase();
        if (lower.contains("react") || lower.contains("vue") || lower.contains("angular") || lower.contains("html") ||
                lower.contains("css") || lower.contains("tailwind") || lower.contains("frontend") || lower.contains("ui") ||
                lower.contains("next") || lower.contains("flutter") || lower.contains("android") || lower.contains("ios")) {
            return "FRONTEND";
        }
        if (lower.contains("sql") || lower.contains("mongo") || lower.contains("postgres") || lower.contains("redis") ||
                lower.contains("db") || lower.contains("database") || lower.contains("cassandra") || lower.contains("sqlite")) {
            return "DATABASE";
        }
        if (lower.contains("pytorch") || lower.contains("tensor") || lower.contains("scikit") || lower.contains("ml") ||
                lower.contains("ai") || lower.contains("cv") || lower.contains("opencv") || lower.contains("nlp") ||
                lower.contains("pandas") || lower.contains("keras")) {
            return "AI_ML";
        }
        if (lower.contains("docker") || lower.contains("k8s") || lower.contains("kubernetes") || lower.contains("aws") ||
                lower.contains("gcp") || lower.contains("azure") || lower.contains("cloud") || lower.contains("ci/cd")) {
            return "DEVOPS_CLOUD";
        }
        return "BACKEND";
    }

    private void populatePrerequisitesAndAlternatives(String techLower, List<String> prereqs, List<String> alternatives) {
        if (techLower.contains("spring")) {
            prereqs.add("Core Java OOP & Collections");
            prereqs.add("REST API Design & HTTP Protocols");
            alternatives.add("Node.js / Express");
            alternatives.add("Python FastAPI");
        } else if (techLower.contains("react")) {
            prereqs.add("JavaScript ES6+ (Promises, Closures, Async/Await)");
            prereqs.add("HTML5 DOM Lifecycle & CSS Layouts");
            alternatives.add("Vue.js");
            alternatives.add("HTML5 + Vanilla JS");
        } else if (techLower.contains("pytorch") || techLower.contains("tensor")) {
            prereqs.add("Python Data Structures & NumPy Vectorization");
            prereqs.add("Linear Algebra & Gradient Descent Principles");
            alternatives.add("Scikit-Learn (for classical ML)");
            alternatives.add("FastAPI with Pretrained Model Inference");
        } else if (techLower.contains("mongo")) {
            prereqs.add("JSON Document Modeling");
            prereqs.add("NoSQL Indexing & Aggregation Pipelines");
            alternatives.add("PostgreSQL (with JSONB)");
            alternatives.add("MySQL 8");
        } else if (techLower.contains("docker")) {
            prereqs.add("Linux CLI & Environment Variables");
            prereqs.add("Container Networking & Port Mapping");
            alternatives.add("Direct VM / Local Process Execution");
        }
    }

    private List<String> checkStackConflicts(List<Technology> techs) {
        List<String> conflicts = new ArrayList<>();
        List<String> names = techs.stream().map(t -> t.getName().toLowerCase()).toList();

        boolean hasSpring = names.stream().anyMatch(n -> n.contains("spring"));
        boolean hasDjango = names.stream().anyMatch(n -> n.contains("django"));
        boolean hasExpress = names.stream().anyMatch(n -> n.contains("express") || n.contains("node"));
        boolean hasFastApi = names.stream().anyMatch(n -> n.contains("fastapi"));

        int backendFrameworkCount = 0;
        if (hasSpring) backendFrameworkCount++;
        if (hasDjango) backendFrameworkCount++;
        if (hasExpress) backendFrameworkCount++;
        if (hasFastApi) backendFrameworkCount++;

        if (backendFrameworkCount > 2) {
            conflicts.add("Multiple redundant backend frameworks detected in single student project (adds unnecessary complexity)");
        }

        long dbCount = names.stream().filter(n -> n.contains("sql") || n.contains("mongo") || n.contains("postgres")).count();
        if (dbCount > 2) {
            conflicts.add("Multiple heterogeneous databases detected without distributed architecture requirement");
        }

        return conflicts;
    }

    private List<Technology> resolveTechnologies(Project project, TechValidationRequest request) {
        if (request != null && request.getCustomTechnologyIds() != null && !request.getCustomTechnologyIds().isEmpty()) {
            return technologyRepository.findAllById(request.getCustomTechnologyIds());
        }

        if (request != null && request.getTechnologies() != null && !request.getTechnologies().isEmpty()) {
            List<Technology> allTechs = technologyRepository.findAll();
            List<Technology> matched = new ArrayList<>();
            for (String rawName : request.getTechnologies()) {
                if (rawName == null || rawName.isBlank()) continue;
                String trimmed = rawName.trim();
                Optional<Technology> existing = allTechs.stream()
                        .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(trimmed))
                        .findFirst()
                        .or(() -> allTechs.stream()
                                .filter(t -> t.getName() != null && t.getName().toLowerCase().contains(trimmed.toLowerCase()))
                                .findFirst());
                if (existing.isPresent()) {
                    matched.add(existing.get());
                } else {
                    Technology transientTech = new Technology();
                    transientTech.setName(trimmed);
                    matched.add(transientTech);
                }
            }
            if (!matched.isEmpty()) {
                return matched;
            }
        }

        // Check project_technologies link
        List<ProjectTechnology> projectTechs = projectTechnologyRepository.findByProjectId(project.getId());
        if (!projectTechs.isEmpty()) {
            return projectTechs.stream().map(ProjectTechnology::getTechnology).filter(Objects::nonNull).distinct().toList();
        }

        // Fallback: technologies matching project domain
        if (project.getDomain() != null) {
            List<Technology> domainTechs = technologyRepository.findByDomainId(project.getDomain().getId());
            if (!domainTechs.isEmpty()) {
                return domainTechs;
            }
        }

        // Fallback: all available technologies capped at 4
        return technologyRepository.findAll().stream().limit(4).toList();
    }

    private TechValidationResponse mapToResponse(ProjectTechValidation val) {
        TechValidationResponse res = new TechValidationResponse();
        res.setId(val.getId());
        res.setProjectId(val.getProject().getId());
        res.setProjectTitle(val.getProject().getTitle());
        res.setStudentProfileId(val.getStudentProfile().getId());
        res.setStudentName(val.getStudentProfile().getUser().getName());
        res.setOverallScore(val.getOverallScore());
        res.setStatus(val.getStatus());
        res.setSummary(val.getSummary());
        res.setValidatedAt(val.getValidatedAt());

        try {
            if (val.getArchitecturalCoverage() != null) {
                res.setArchitecturalCoverage(objectMapper.readValue(val.getArchitecturalCoverage(), new TypeReference<>() {}));
            }
            if (val.getValidationDetailsJson() != null) {
                res.setTechnologies(objectMapper.readValue(val.getValidationDetailsJson(), new TypeReference<>() {}));
            }
            if (val.getRecommendationsJson() != null) {
                res.setRecommendations(objectMapper.readValue(val.getRecommendationsJson(), new TypeReference<>() {}));
            }
        } catch (Exception e) {
            log.warn("Failed to deserialize tech validation details: {}", e.getMessage());
        }

        return res;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private StudentProfile resolveStudentProfile(User user) {
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No student profile found for: " + user.getUsername()));
    }

    private Project getAuthorizedProject(Long projectId, StudentProfile profile, User user) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        if (user.getRole() == Role.ADMIN) return project;
        if (Boolean.TRUE.equals(project.getIsCatalog())) return project;
        if (project.getStudentProfile() != null && project.getStudentProfile().getId().equals(profile.getId())) return project;
        if (teamMemberRepository != null && teamMemberRepository
                .existsByTeamProjectIdAndUserIdAndInvitationStatus(projectId, user.getId(), com.projectguard.entity.enums.TeamInviteStatus.ACTIVE)) {
            return project;
        }

        throw new AccessDeniedException("Access denied: You do not own project " + projectId);
    }

    private boolean isLaterAssessment(AssessmentResult current, AssessmentResult candidate) {
        if (candidate == null) return false;
        if (current == null) return true;
        if (candidate.getCreatedAt() != null && current.getCreatedAt() != null) {
            int cmp = candidate.getCreatedAt().compareTo(current.getCreatedAt());
            if (cmp != 0) return cmp > 0;
        } else if (candidate.getCreatedAt() != null) {
            return true;
        } else if (current.getCreatedAt() != null) {
            return false;
        }
        Long candId = candidate.getId();
        Long currId = current.getId();
        return candId != null && currId != null && candId > currId;
    }
}
