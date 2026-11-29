package com.projectguard.service;

import com.projectguard.dto.effort.EffortEstimationRequest;
import com.projectguard.dto.effort.EffortEstimationResponse;
import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.RiskAssessmentResponse;
import com.projectguard.dto.risk.TaskEffortLogRequest;
import com.projectguard.dto.risk.TaskResponse;
import com.projectguard.dto.roadmap.RoadmapGenerationRequest;
import com.projectguard.dto.roadmap.RoadmapRecalculationResponse;
import com.projectguard.dto.roadmap.RoadmapResponse;
import com.projectguard.dto.techvalidation.TechItemValidationDto;
import com.projectguard.dto.techvalidation.TechValidationRequest;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Phase13To15IntegratedMilestoneTest {

    @Autowired private TechStackValidationService techStackValidationService;
    @Autowired private EffortEstimationService effortEstimationService;
    @Autowired private PersonalizedRoadmapService roadmapService;
    @Autowired private ProjectExecutionService executionService;
    @Autowired private ProjectRiskAnalysisService riskAnalysisService;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private AssessmentResultRepository assessmentResultRepository;
    @Autowired private PasswordService passwordService;

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 13: Technology Stack Validation Tests
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 13: Validate Tech Stack - Suitable Technologies with Verified Skills")
    void testPhase13_TechValidation_SuitableTechnologies() {
        User user = createTestUser("tech_val_a@test.com", "tech_val_a", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(user, branch, domain, 2, 20);

        Project project = getAnyCatalogProject();

        // Add a technology with verified ADVANCED skill
        Technology tech = technologyRepository.findAll().stream().findFirst().orElseThrow();
        Skill skill = skillRepository.findAll().stream().findFirst().orElseThrow();

        AssessmentResult ar = new AssessmentResult();
        ar.setStudentProfile(profile);
        ar.setSkill(skill);
        ar.setScore(9);
        ar.setPercentage(90.0);
        ar.setLevel(ProficiencyLevel.ADVANCED);
        assessmentResultRepository.save(ar);

        TechValidationRequest req = new TechValidationRequest();
        req.setCustomTechnologyIds(List.of(tech.getId()));

        TechValidationResponse response =
                techStackValidationService.validateProjectTechStack(user.getUsername(), project.getId(), req);

        assertNotNull(response);
        assertEquals(project.getId(), response.getProjectId());
        assertNotNull(response.getOverallScore());
        assertTrue(response.getOverallScore() >= 10.0 && response.getOverallScore() <= 100.0);
        assertNotNull(response.getStatus());
        assertNotNull(response.getSummary());
        assertFalse(response.getTechnologies().isEmpty());

        TechItemValidationDto item = response.getTechnologies().get(0);
        assertEquals(tech.getId(), item.getTechnologyId());
        assertNotNull(item.getSuitability());
        assertNotNull(item.getCompatibilityScore());
        assertNotNull(item.getFitReason());
    }

    @Test
    @DisplayName("Phase 13: Validate Tech Stack - Identifies Missing Skills and Alternatives")
    void testPhase13_TechValidation_IdentifiesMissingSkillsAndAlternatives() {
        User user = createTestUser("tech_val_b@test.com", "tech_val_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(user, branch, domain, 1, 10);

        Project project = getAnyCatalogProject();

        // Student with no skills evaluated against technologies
        TechValidationResponse response =
                techStackValidationService.validateProjectTechStack(user.getUsername(), project.getId(), null);

        assertNotNull(response);
        assertNotNull(response.getArchitecturalCoverage());
        assertNotNull(response.getStackCompatibilityAnalysis());
        assertNotNull(response.getRecommendations());

        // Should detect learning requirements for unassessed technologies
        boolean hasLearningRecs = response.getTechnologies().stream()
                .anyMatch(t -> t.getLearningHoursRequired() > 0.0);
        assertTrue(hasLearningRecs, "Should identify learning hours needed for unfamiliar technologies");
    }

    @Test
    @DisplayName("Phase 13: Tech Stack Validation - Multi-User Access Isolation")
    void testPhase13_MultiUserSecurityIsolation() {
        User studentA = createTestUser("tech_sec_a@test.com", "tech_sec_a", Role.STUDENT);
        User studentB = createTestUser("tech_sec_b@test.com", "tech_sec_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profileA = createProfile(studentA, branch, domain, 2, 20);
        StudentProfile profileB = createProfile(studentB, branch, domain, 1, 15);

        // Project strictly owned by Student A (non-catalog)
        Project projectA = createPrivateProject(studentA, profileA, branch, domain, "Student A Private Project");

        // Student B attempts to validate Student A's project
        assertThrows(AccessDeniedException.class, () ->
                techStackValidationService.validateProjectTechStack(studentB.getUsername(), projectA.getId(), null),
                "Student B must not be allowed to access Student A's private project");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 14: Effort & Time Estimation Tests
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 14: Effort Estimation - Calculation, Duration & 7-Phase Breakdown")
    void testPhase14_EffortEstimation_CalculationAndBreakdown() {
        User user = createTestUser("effort_a@test.com", "effort_a", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(user, branch, domain, 2, 20);

        Project project = getAnyCatalogProject();

        EffortEstimationRequest req = new EffortEstimationRequest();
        req.setStartDate(LocalDate.now());
        req.setWeeklyHoursOverride(20.0);
        req.setTeamSizeOverride(2);

        EffortEstimationResponse response =
                effortEstimationService.calculateEffortEstimation(user.getUsername(), project.getId(), req);

        assertNotNull(response);
        assertTrue(response.getTotalEstimatedHours() >= 80.0, "Total hours must meet baseline floor");
        assertTrue(response.getOptimisticHours() < response.getTotalEstimatedHours());
        assertTrue(response.getPessimisticHours() > response.getTotalEstimatedHours());
        assertTrue(response.getEstimatedDurationWeeks() >= 4.0);
        assertNotNull(response.getEstimatedCompletionDate());
        assertEquals(7, response.getPhases().size(), "Must contain 7 developmental phase breakdowns");

        // Verify phase percentage sum is ~100%
        double totalPct = response.getPhases().stream().mapToDouble(p -> p.getPercentage()).sum();
        assertEquals(100.0, Math.round(totalPct));

        assertNotNull(response.getAssumptions());
    }

    @Test
    @DisplayName("Phase 14: Effort Estimation - Delay Factor Detection")
    void testPhase14_EffortEstimation_IdentifiesDelayFactors() {
        User user = createTestUser("effort_b@test.com", "effort_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        // Constrained profile: 1 person, 10 hrs/week
        StudentProfile profile = createProfile(user, branch, domain, 1, 10);

        Project project = getAnyCatalogProject();

        EffortEstimationRequest req = new EffortEstimationRequest();
        req.setWeeklyHoursOverride(10.0);
        req.setTeamSizeOverride(1);

        EffortEstimationResponse response =
                effortEstimationService.calculateEffortEstimation(user.getUsername(), project.getId(), req);

        assertNotNull(response);
        assertFalse(response.getDelayFactors().isEmpty(), "Constrained solo profile must trigger delay factors");

        boolean hasAvailabilityFactor = response.getDelayFactors().stream()
                .anyMatch(d -> d.getFactorTitle().contains("Availability") || d.getFactorTitle().contains("Hours"));
        assertTrue(hasAvailabilityFactor, "Should identify constrained weekly hours factor");
    }

    @Test
    @DisplayName("Phase 14: Effort Estimation - Multi-User Security Isolation")
    void testPhase14_MultiUserSecurityIsolation() {
        User studentA = createTestUser("eff_sec_a@test.com", "eff_sec_a", Role.STUDENT);
        User studentB = createTestUser("eff_sec_b@test.com", "eff_sec_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profileA = createProfile(studentA, branch, domain, 2, 20);
        StudentProfile profileB = createProfile(studentB, branch, domain, 2, 20);

        Project projectA = createPrivateProject(studentA, profileA, branch, domain, "Private Project For Effort Test");

        assertThrows(AccessDeniedException.class, () ->
                effortEstimationService.calculateEffortEstimation(studentB.getUsername(), projectA.getId(), null),
                "Student B must not be allowed to calculate effort on Student A's project");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 15: Personalized Engineering Roadmap Tests (Integrating Phase 11)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 15: Roadmap Generation - Seamless Integration with Phase 11 Milestones and Tasks")
    void testPhase15_RoadmapGeneration_IntegratesPhase11() {
        User user = createTestUser("road_a@test.com", "road_a", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(user, branch, domain, 2, 20);

        Project project = getAnyCatalogProject();

        RoadmapGenerationRequest req = new RoadmapGenerationRequest();
        req.setStartDate(LocalDate.now());
        req.setRegenerateExisting(true);

        RoadmapResponse response =
                roadmapService.generateOrGetRoadmap(user.getUsername(), project.getId(), req);

        assertNotNull(response);
        assertEquals(project.getId(), response.getProjectId());
        assertEquals(6, response.getTotalMilestones(), "Must generate 6 standardized milestones");
        assertTrue(response.getTotalTasks() >= 12, "Must generate at least 2 granular tasks per milestone");
        assertTrue(response.getTotalEstimatedHours() > 0.0);
        assertNotNull(response.getOverallStatus());
        assertNotNull(response.getNextActionableTask());

        // Verify that real Phase 11 milestones were persisted in database
        List<ProjectMilestone> persistedMs = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), profile.getId());
        assertEquals(6, persistedMs.size(), "Real Phase 11 milestones must exist in database");

        // Verify tasks in database
        List<ProjectTask> persistedTasks = taskRepository
                .findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertFalse(persistedTasks.isEmpty(), "Real Phase 11 tasks must exist in database");

        for (ProjectTask t : persistedTasks) {
            assertNotNull(t.getTitle());
            assertNotNull(t.getPriority());
            assertNotNull(t.getStatus());
            assertNotNull(t.getEstimatedHours());
            assertNotNull(t.getStartDate());
            assertNotNull(t.getDueDate());
            assertNotNull(t.getPhaseCategory());
            assertNotNull(t.getRequiredSkills());
        }
    }

    @Test
    @DisplayName("Phase 15: Roadmap Schedule Recalculation on Overdue or Blocked Tasks")
    void testPhase15_Roadmap_ScheduleRecalculationOnDelay() {
        User user = createTestUser("road_b@test.com", "road_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(user, branch, domain, 2, 20);

        Project project = getAnyCatalogProject();

        // Generate clean roadmap
        roadmapService.generateOrGetRoadmap(user.getUsername(), project.getId(), null);

        // Find a task and simulate blocker + overdue
        List<ProjectTask> tasks = taskRepository
                .findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertFalse(tasks.isEmpty());

        ProjectTask task = tasks.get(0);
        task.setIsBlocked(true);
        task.setBlockerReason("External dependency API key delayed");
        task.setDueDate(LocalDate.now().minusDays(4)); // overdue
        taskRepository.save(task);

        // Recalculate schedule
        RoadmapRecalculationResponse recalc =
                roadmapService.recalculateRoadmapSchedule(user.getUsername(), project.getId());

        assertNotNull(recalc);
        assertTrue(recalc.getScheduleVarianceDays() > 0, "Variance days must be detected when tasks are overdue/blocked");
        assertTrue(recalc.getOverdueTasksCount() >= 1);
        assertTrue(recalc.getBlockedTasksCount() >= 1);
        assertNotNull(recalc.getNewProjectedCompletionDate());
        assertNotNull(recalc.getRecalculationNotes());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Complete Integration Workflow: Phase 13 -> 14 -> 15 -> 11 Execution & Risk
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Complete Integration Workflow: Profile -> Tech Validation -> Effort -> Roadmap -> Phase 11 Effort -> 5D Risk")
    void testCompleteIntegratedWorkflow() {
        User student = createTestUser("integrated_flow@test.com", "integrated_flow", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(student, branch, domain, 2, 25);

        Project project = getAnyCatalogProject();

        // 1. Phase 13: Technology Validation
        TechValidationResponse techVal =
                techStackValidationService.validateProjectTechStack(student.getUsername(), project.getId(), null);
        assertNotNull(techVal);
        assertNotNull(techVal.getStatus());

        // 2. Phase 14: Effort & Time Estimation
        EffortEstimationResponse effortEst =
                effortEstimationService.calculateEffortEstimation(student.getUsername(), project.getId(), null);
        assertNotNull(effortEst);
        assertTrue(effortEst.getTotalEstimatedHours() > 0.0);

        // 3. Phase 15: Personalized Engineering Roadmap (integrated into Phase 11)
        RoadmapResponse roadmap =
                roadmapService.generateOrGetRoadmap(student.getUsername(), project.getId(), null);
        assertNotNull(roadmap);
        assertEquals(6, roadmap.getTotalMilestones());

        // 4. Phase 11: Real Task Effort Logging on generated roadmap task
        List<ProjectTask> tasks = taskRepository
                .findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertFalse(tasks.isEmpty());
        ProjectTask firstTask = tasks.get(0);

        TaskEffortLogRequest effortReq = new TaskEffortLogRequest();
        effortReq.setHoursSpent(4.5);
        effortReq.setLogDate(LocalDate.now());
        effortReq.setDescription("Completed initial requirements decomposition sprint.");

        var logResp = executionService.logEffort(student.getUsername(), firstTask.getId(), effortReq);
        assertNotNull(logResp.getId());

        // 5. Phase 11: Five-Dimensional Risk Scoring
        RiskAssessmentResponse risk =
                riskAnalysisService.assessProjectRisk(student.getUsername(), project.getId());
        assertNotNull(risk);
        assertTrue(risk.getOverallRiskScore() >= 0.0 && risk.getOverallRiskScore() <= 100.0);
        assertNotNull(risk.getScheduleRiskScore());
        assertNotNull(risk.getTechnicalRiskScore());
        assertNotNull(risk.getResourceRiskScore());
        assertNotNull(risk.getRequirementRiskScore());
        assertNotNull(risk.getQualityRiskScore());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helper Methods
    // ─────────────────────────────────────────────────────────────────────────

    private User createTestUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setUsername(username);
            u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(role);
            u.setAuthProvider(AuthProvider.LOCAL);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain, int teamSize, int weeks) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(user);
            p.setBranch(branch);
            p.setDomain(domain);
            p.setAcademicLevel("UG");
            p.setTeamSize(teamSize);
            p.setAvailableTimeWeeks(weeks);
            p.setInterests("Engineering, full stack development, intelligent systems");
            return studentProfileRepository.save(p);
        });
    }

    private EngineeringBranch getAnyBranch() {
        return branchRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No branches in DB"));
    }

    private ProjectDomain getAnyDomain(EngineeringBranch branch) {
        List<ProjectDomain> domains = domainRepository.findByBranches_Id(branch.getId());
        return domains.isEmpty() ? domainRepository.findAll().get(0) : domains.get(0);
    }

    private Project getAnyCatalogProject() {
        return projectRepository.findByIsCatalogTrue().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No catalog projects in DB"));
    }

    private Project createPrivateProject(User owner, StudentProfile profile, EngineeringBranch branch, ProjectDomain domain, String title) {
        Project p = new Project();
        p.setTitle(title);
        p.setDescription("Private test project for ownership verification");
        p.setDomain(domain);
        p.setIsCatalog(false);
        p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM");
        p.setMinTeamSize(1);
        p.setMaxTeamSize(3);
        p.setProblemStatement("Test problem");
        p.setTargetStakeholders("Test users");
        p.setProposedSolution("Test solution");
        p.setExpectedOutcomeKpis("Test KPIs");
        p.setTestingValidation("Automated tests");
        p.setQualityScore(80.0);
        p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

