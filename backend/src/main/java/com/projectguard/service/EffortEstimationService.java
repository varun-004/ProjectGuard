package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.effort.*;
import com.projectguard.dto.techvalidation.TechItemValidationDto;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.Role;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class EffortEstimationService {

    private static final Logger log = LoggerFactory.getLogger(EffortEstimationService.class);

    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final ProjectRequirementRepository projectRequirementRepository;
    private final ProjectEffortEstimationRepository effortEstimationRepository;
    private final TechStackValidationService techStackValidationService;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TeamMemberRepository teamMemberRepository;

    public EffortEstimationService(ProjectRepository projectRepository,
                                   StudentProfileRepository studentProfileRepository,
                                   UserRepository userRepository,
                                   ProjectRequirementRepository projectRequirementRepository,
                                   ProjectEffortEstimationRepository effortEstimationRepository,
                                   TechStackValidationService techStackValidationService,
                                   ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.projectRequirementRepository = projectRequirementRepository;
        this.effortEstimationRepository = effortEstimationRepository;
        this.techStackValidationService = techStackValidationService;
        this.objectMapper = objectMapper;
    }

    /**
     * Calculates transparent, configurable effort and duration estimates.
     */
    public EffortEstimationResponse calculateEffortEstimation(String username, Long projectId, EffortEstimationRequest request) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        LocalDate startDate = (request != null && request.getStartDate() != null) ? request.getStartDate() : LocalDate.now();

        // 1. Requirements and Features (never silently invent 6 requirements)
        List<ProjectRequirement> requirements = projectRequirementRepository.findByProjectId(project.getId());
        boolean noRequirements = requirements.isEmpty();
        int actualReqCount = requirements.size();
        int reqCount = actualReqCount;
        int featCount = noRequirements ? 0 : Math.max(1, (int) Math.round(reqCount * 0.75));

        double rawBaseHours = noRequirements ? 0.0 : (reqCount * 8.0) + (featCount * 16.0);
        double baselineHours = Math.max(80.0, rawBaseHours);

        // 2. Complexity Multiplier
        String effectiveComplexity = (request != null && request.getComplexityOverride() != null && !request.getComplexityOverride().isBlank())
                ? request.getComplexityOverride()
                : project.getComplexityLevel();
        double complexityMultiplier = resolveComplexityMultiplier(effectiveComplexity);
        double baselineDevHours = Math.round(baselineHours * complexityMultiplier * 10.0) / 10.0;

        // 3. Technology Learning Buffer (from Phase 13)
        double learningBufferHours = 0.0;
        try {
            TechValidationResponse techVal = techStackValidationService.validateProjectTechStack(username, projectId, null);
            if (techVal != null && techVal.getTechnologies() != null) {
                learningBufferHours = techVal.getTechnologies().stream()
                        .mapToDouble(t -> t.getLearningHoursRequired() != null ? t.getLearningHoursRequired() : 0.0)
                        .sum();
            }
        } catch (Exception e) {
            log.warn("Could not retrieve tech validation for learning buffer calculation: {}", e.getMessage());
            learningBufferHours = 20.0; // conservative default
        }

        double totalRealisticHours = Math.round((baselineDevHours + learningBufferHours) * 10.0) / 10.0;
        double optimisticHours = Math.round((totalRealisticHours * 0.85) * 10.0) / 10.0;
        double pessimisticHours = Math.round((totalRealisticHours * 1.35) * 10.0) / 10.0;

        // 4. Team Capacity & Availability
        int teamSize = (request != null && request.getTeamSizeOverride() != null && request.getTeamSizeOverride() > 0)
                ? request.getTeamSizeOverride()
                : (profile.getTeamSize() != null && profile.getTeamSize() > 0 ? profile.getTeamSize() : 2);

        double weeklyHours = (request != null && request.getWeeklyHoursOverride() != null && request.getWeeklyHoursOverride() > 0)
                ? request.getWeeklyHoursOverride()
                : 20.0;

        double teamCapacityFactor = Math.pow(teamSize, 0.85); // Brooks' Law collaboration overhead
        double effectiveWeeklyHours = Math.max(10.0, teamCapacityFactor * weeklyHours * 0.75); // 75% focus efficiency

        double durationWeeks = Math.max(4.0, Math.ceil(totalRealisticHours / effectiveWeeklyHours));
        LocalDate completionDate = startDate.plusDays((long) (durationWeeks * 7));

        // 5. Phase Breakdown
        List<PhaseEffortItemDto> phases = generatePhaseBreakdown(totalRealisticHours);

        // 6. Delay Factors
        List<DelayFactorDto> delayFactors = identifyDelayFactors(teamSize, weeklyHours, learningBufferHours, effectiveComplexity, featCount);
        if (noRequirements) {
            delayFactors.add(0, new DelayFactorDto(
                    "No Project Requirements Recorded",
                    "HIGH",
                    0.0,
                    "No formal project requirements exist yet (0 recorded). This estimate reflects only the minimum 80h baseline floor and technology learning buffer.",
                    "Record project requirements in Traceability or Project Details for requirement-driven effort estimation."
            ));
        }

        // Assumptions
        String reqPrefix = noRequirements
                ? "No requirements recorded yet (applied minimum 80h baseline floor — no requirement count assumed). "
                : String.format("Based on %d recorded project requirement(s). ", actualReqCount);
        String assumptions = reqPrefix + String.format(
                "Assumes %d team member(s) dedicating %.0f hours/week (effective %.1fh/week after collaboration overhead). Complexity multiplier: %.2fx. Learning buffer: %.0fh.",
                teamSize, weeklyHours, effectiveWeeklyHours, complexityMultiplier, learningBufferHours);

        // Persist Estimation Record
        ProjectEffortEstimation estimation = new ProjectEffortEstimation();
        estimation.setProject(project);
        estimation.setStudentProfile(profile);
        estimation.setTotalEstimatedHours(totalRealisticHours);
        estimation.setOptimisticHours(optimisticHours);
        estimation.setPessimisticHours(pessimisticHours);
        estimation.setEstimatedDurationWeeks(durationWeeks);
        estimation.setEstimatedCompletionDate(completionDate);
        estimation.setBaselineDevelopmentHours(baselineDevHours);
        estimation.setLearningBufferHours(learningBufferHours);
        estimation.setComplexityMultiplier(complexityMultiplier);
        estimation.setTeamCapacityFactor(Math.round(teamCapacityFactor * 100.0) / 100.0);
        estimation.setPhaseBreakdownJson(toJson(phases));
        estimation.setDelayFactorsJson(toJson(delayFactors));
        estimation.setAssumptions(assumptions);
        estimation.setEstimatedAt(LocalDateTime.now());

        ProjectEffortEstimation saved = effortEstimationRepository.save(estimation);

        // Build Response DTO
        EffortEstimationResponse response = new EffortEstimationResponse();
        response.setId(saved.getId());
        response.setProjectId(project.getId());
        response.setProjectTitle(project.getTitle());
        response.setStudentProfileId(profile.getId());
        response.setTotalEstimatedHours(totalRealisticHours);
        response.setOptimisticHours(optimisticHours);
        response.setPessimisticHours(pessimisticHours);
        response.setEstimatedDurationWeeks(durationWeeks);
        response.setEstimatedCompletionDate(completionDate);
        response.setBaselineDevelopmentHours(baselineDevHours);
        response.setLearningBufferHours(learningBufferHours);
        response.setComplexityMultiplier(complexityMultiplier);
        response.setTeamCapacityFactor(saved.getTeamCapacityFactor());
        response.setAssumptions(assumptions);
        response.setNoRequirements(noRequirements);
        response.setRequirementCountFallbackUsed(false);
        response.setAssumedRequirementCount(null);
        response.setActualRequirementCount(actualReqCount); response.setTeamSize(teamSize); response.setWeeklyAvailabilityHours(weeklyHours);
        response.setPhases(phases);
        response.setDelayFactors(delayFactors);
        response.setEstimatedAt(saved.getEstimatedAt());

        return response;
    }

    /**
     * Retrieves the latest effort estimation for a project and student.
     */
    @Transactional(readOnly = true)
    public Optional<EffortEstimationResponse> findLatestEffortEstimation(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        return effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(project.getId(), profile.getId())
                .or(() -> (teamMemberRepository != null && teamMemberRepository.existsByTeamProjectIdAndUserIdAndInvitationStatus(
                        project.getId(), user.getId(), com.projectguard.entity.enums.TeamInviteStatus.ACTIVE))
                        ? effortEstimationRepository.findByProjectIdOrderByEstimatedAtDesc(project.getId()).stream().findFirst()
                        : Optional.empty())
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public EffortEstimationResponse getLatestEffortEstimation(String username, Long projectId) {
        return findLatestEffortEstimation(username, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("No effort estimation found for project " + projectId));
    }

    private double resolveComplexityMultiplier(String complexity) {
        if (complexity == null) return 1.25;
        return switch (complexity.toUpperCase()) {
            case "EASY", "LOW" -> 1.0;
            case "COMPLEX", "HIGH" -> 1.60;
            case "ADVANCED", "VERY_HIGH" -> 2.10;
            default -> 1.25; // MEDIUM
        };
    }

    private List<PhaseEffortItemDto> generatePhaseBreakdown(double totalHours) {
        List<PhaseEffortItemDto> phases = new ArrayList<>();
        phases.add(new PhaseEffortItemDto("Requirements & System Analysis", "REQUIREMENTS", 8.0,
                Math.round(totalHours * 0.08 * 10.0) / 10.0, "Scope decomposition, stakeholder interviews, KPI definition"));
        phases.add(new PhaseEffortItemDto("Architecture & UI/UX Design", "RESEARCH_DESIGN", 12.0,
                Math.round(totalHours * 0.12 * 10.0) / 10.0, "System architecture, component diagrams, wireframes"));
        phases.add(new PhaseEffortItemDto("Database Modeling & Schema", "DATABASE", 10.0,
                Math.round(totalHours * 0.10 * 10.0) / 10.0, "Relational schema, indexing, migrations, seeds"));
        phases.add(new PhaseEffortItemDto("Core Backend Services & APIs", "BACKEND", 26.0,
                Math.round(totalHours * 0.26 * 10.0) / 10.0, "REST controllers, business logic services, security & JWT"));
        phases.add(new PhaseEffortItemDto("Frontend UI & Client Integration", "FRONTEND", 22.0,
                Math.round(totalHours * 0.22 * 10.0) / 10.0, "React views, state management, API integration, responsiveness"));
        phases.add(new PhaseEffortItemDto("Automated Testing & Security QA", "TESTING_QA", 14.0,
                Math.round(totalHours * 0.14 * 10.0) / 10.0, "Unit tests, integration harnesses, regression verification"));
        double phaseSumFirstSix = phases.stream().mapToDouble(PhaseEffortItemDto::getEstimatedHours).sum(); phases.add(new PhaseEffortItemDto("Deployment, CI/CD & Final Presentation", "DEPLOYMENT", 8.0, Math.max(0.0, Math.round((totalHours - phaseSumFirstSix) * 10.0) / 10.0), "Production build, containerization, documentation, demo"));

        return phases;
    }

    private List<DelayFactorDto> identifyDelayFactors(int teamSize, double weeklyHours, double learningHours, String complexity, int featureCount) {
        List<DelayFactorDto> factors = new ArrayList<>();

        if (learningHours >= 25.0) {
            factors.add(new DelayFactorDto("Steep Technology Learning Curve", "HIGH", learningHours,
                    String.format("Identified %.0f hours of preliminary technology learning needed before development velocity stabilizes.", learningHours),
                    "Schedule a dedicated preparation week before commencing core backend and frontend sprints."));
        }

        if (teamSize == 1 && featureCount >= 6) {
            factors.add(new DelayFactorDto("Solo Developer Scope Bottleneck", "MEDIUM", 20.0,
                    String.format("Solo developer handling %d distinct features lacks parallel development capacity.", featureCount),
                    "Prioritize core MVP features first; defer secondary features to post-defense enhancements."));
        }

        if (complexity != null && (complexity.equalsIgnoreCase("COMPLEX") || complexity.equalsIgnoreCase("ADVANCED"))) {
            factors.add(new DelayFactorDto("High Architectural Complexity", "HIGH", 25.0,
                    "Project involves advanced integration or distributed logic requiring extended debugging cycles.",
                    "Adopt automated unit tests early and implement mock integration endpoints to unblock client development."));
        }

        if (weeklyHours < 15.0) {
            factors.add(new DelayFactorDto("Constrained Weekly Working Hours", "HIGH", 15.0,
                    String.format("Available commitment of %.0f hours/week creates schedule vulnerability to unexpected academic demands.", weeklyHours),
                    "Increase weekly allocated project hours to at least 20h or establish weekend sprint buffers."));
        }

        return factors;
    }

    private EffortEstimationResponse mapToResponse(ProjectEffortEstimation est) {
        EffortEstimationResponse res = new EffortEstimationResponse();
        res.setId(est.getId());
        res.setProjectId(est.getProject().getId());
        res.setProjectTitle(est.getProject().getTitle());
        res.setStudentProfileId(est.getStudentProfile().getId());
        res.setTotalEstimatedHours(est.getTotalEstimatedHours());
        res.setOptimisticHours(est.getOptimisticHours());
        res.setPessimisticHours(est.getPessimisticHours());
        res.setEstimatedDurationWeeks(est.getEstimatedDurationWeeks());
        res.setEstimatedCompletionDate(est.getEstimatedCompletionDate());
        res.setBaselineDevelopmentHours(est.getBaselineDevelopmentHours());
        res.setLearningBufferHours(est.getLearningBufferHours());
        res.setComplexityMultiplier(est.getComplexityMultiplier());
        res.setTeamCapacityFactor(est.getTeamCapacityFactor());
        res.setAssumptions(est.getAssumptions());
        int actualCount = est.getProject() != null
                ? projectRequirementRepository.findByProjectId(est.getProject().getId()).size()
                : 0;
        boolean noReqs = actualCount == 0;
        res.setActualRequirementCount(actualCount);
        res.setNoRequirements(noReqs);
        res.setRequirementCountFallbackUsed(false);
        res.setAssumedRequirementCount(null);
        res.setEstimatedAt(est.getEstimatedAt()); res.setTeamSize(extractTeamSize(est)); res.setWeeklyAvailabilityHours(extractWeeklyHours(est));

        try {
            if (est.getPhaseBreakdownJson() != null) {
                res.setPhases(objectMapper.readValue(est.getPhaseBreakdownJson(), new TypeReference<>() {}));
            }
            if (est.getDelayFactorsJson() != null) {
                res.setDelayFactors(objectMapper.readValue(est.getDelayFactorsJson(), new TypeReference<>() {}));
            }
        } catch (Exception e) {
            log.warn("Failed to deserialize effort estimation details: {}", e.getMessage());
        }

        return res;
    }

    private Integer extractTeamSize(ProjectEffortEstimation est) { if (est.getAssumptions() != null) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("Assumes\\s+(\\d+)\\s+team\\s+member").matcher(est.getAssumptions()); if (m.find()) return Integer.parseInt(m.group(1)); } return (est.getStudentProfile() != null && est.getStudentProfile().getTeamSize() != null && est.getStudentProfile().getTeamSize() > 0) ? est.getStudentProfile().getTeamSize() : 2; } private Double extractWeeklyHours(ProjectEffortEstimation est) { if (est.getAssumptions() != null) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("dedicating\\s+(\\d+(?:\\.\\d+)?)\\s+hours/week").matcher(est.getAssumptions()); if (m.find()) return Double.parseDouble(m.group(1)); } return 20.0; } private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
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
}
