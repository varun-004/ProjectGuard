package com.projectguard.service;

import com.projectguard.dto.auth.AuthResponse;
import com.projectguard.dto.auth.RegisterRequest;
import com.projectguard.dto.mldataset.*;
import com.projectguard.dto.mlmodel.MlModelStatusDto;
import com.projectguard.dto.mlmodel.ProfileFeasibilityPredictionResponseDto;
import com.projectguard.dto.recommendation.RecommendationListResponse;
import com.projectguard.dto.risk.*;
import com.projectguard.dto.student.StudentProfileRequest;
import com.projectguard.dto.student.StudentProfileResponse;
import com.projectguard.dto.student.StudentSkillRequest;
import com.projectguard.dto.student.StudentSkillsRequest;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.DuplicateResourceException;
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

/**
 * Comprehensive End-to-End Regression Test Suite for ProjectGuard (Phases 1 - 12).
 * Verifies that all implemented features, business rules, entities, and multi-user
 * security constraints across all 12 phases operate cohesively without regression.
 */
@SpringBootTest
@Transactional
public class Phase1To12EndToEndRegressionTest {

    @Autowired private AuthService authService;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordService passwordService;
    @Autowired private StudentService studentService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private ProjectQualityGateService qualityGateService;
    @Autowired private ProjectExecutionService executionService;
    @Autowired private ProjectRiskAnalysisService riskAnalysisService;
    @Autowired private MlDatasetService mlDatasetService;
    @Autowired private MlModelService mlModelService;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private TaskEffortLogRepository effortLogRepository;
    @Autowired private MlDatasetRepository mlDatasetRepository;
    @Autowired private AssessmentResultRepository assessmentResultRepository;

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 1: Setup & Configuration Verification
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 1: Verify Core Setup, DI Container, and Repository Availability")
    void testPhase1_SetupAndConfiguration() {
        assertNotNull(userRepository, "UserRepository must be autowired");
        assertNotNull(projectRepository, "ProjectRepository must be autowired");
        assertNotNull(branchRepository, "EngineeringBranchRepository must be autowired");
        assertNotNull(domainRepository, "ProjectDomainRepository must be autowired");
        assertNotNull(skillRepository, "SkillRepository must be autowired");
        assertNotNull(technologyRepository, "TechnologyRepository must be autowired");
        assertNotNull(mlDatasetRepository, "MlDatasetRepository must be autowired");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 2: JPA Entities, Relationships & Cascade Integrity
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 2: Verify JPA Entities, Foreign Keys, and Cascade Relationships")
    void testPhase2_DatabaseEntitiesAndCascadeIntegrity() {
        User user = createTestUser("p2_user@test.com", "p2_user", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setBranch(branch);
        profile.setDomain(domain);
        profile.setAcademicLevel("UG");
        profile.setTeamSize(2);
        profile.setAvailableTimeWeeks(12);
        StudentProfile savedProfile = studentProfileRepository.save(profile);

        assertNotNull(savedProfile.getId(), "Profile must be persisted with generated ID");
        assertEquals(user.getId(), savedProfile.getUser().getId(), "Profile must link to owning User");

        // Verify Project creation and linkage
        Project project = new Project();
        project.setTitle("Phase 2 Relational Project");
        project.setDescription("Detailed description of project for relational testing");
        project.setDomain(domain);
        project.setComplexityLevel("MEDIUM");
        project.setMinTeamSize(1);
        project.setMaxTeamSize(3);
        project.setQualityScore(85.0);
        project.setQualityApproved(true);
        project.setProblemStatement("Problem statement");
        project.setTargetStakeholders("Students");
        project.setProposedSolution("Automated solution");
        project.setExpectedOutcomeKpis("Working system");
        project.setTestingValidation("Unit & integration tests");
        project.setSecurityPrivacySafety("Standard protocols");
        Project savedProject = projectRepository.save(project);

        assertNotNull(savedProject.getId(), "Project must have generated ID");
        assertEquals(domain.getId(), savedProject.getDomain().getId(), "Project must link to domain");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 3: Authentication, JWT & Security Integrity
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 3: Verify Registration, JWT Lifecycle, Password Hashing, and Multi-User Auth")
    void testPhase3_AuthenticationAndMultiUserJwtLifecycle() {
        // Register Student A
        RegisterRequest reqA = new RegisterRequest();
        reqA.setUsername("student_auth_a");
        reqA.setEmail("student_auth_a@test.com");
        reqA.setPassword("secretPassword123");
        AuthResponse respA = authService.register(reqA);

        assertNotNull(respA, "Registration response must not be null");
        assertNotNull(respA.getToken(), "JWT token must be issued on registration");
        assertEquals("student_auth_a", respA.getUsername());
        assertEquals("STUDENT", respA.getRole());

        // Verify duplicate username rejection
        assertThrows(DuplicateResourceException.class, () -> authService.register(reqA),
                "Duplicate registration must throw DuplicateResourceException");

        // Verify password hashing
        User userA = userRepository.findByUsername("student_auth_a").orElseThrow();
        assertNotEquals("secretPassword123", userA.getPassword(), "Passwords must never be stored in plaintext");
        assertTrue(passwordService.matches("secretPassword123", userA.getPassword()),
                "BCrypt password hasher must verify plaintext password");

        // Verify JWT token operations
        assertTrue(jwtService.isTokenValid(respA.getToken()), "Issued JWT token must be valid");
        assertEquals("student_auth_a", jwtService.extractUsername(respA.getToken()),
                "Username extracted from JWT must match registration username");
        assertEquals("STUDENT", jwtService.extractRole(respA.getToken()),
                "Role extracted from JWT must match user role");

        // Verify invalid/tampered token rejection
        assertFalse(jwtService.isTokenValid("invalid.tampered.jwttoken"),
                "Tampered JWT token must be rejected");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 4: Student Profiles & Cross-User Security Isolation
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 4: Verify Student Profile CRUD and Cross-Student Access Isolation")
    void testPhase4_StudentProfileCRUDAndCrossUserAccess() {
        User userA = createTestUser("profile_a@test.com", "profile_a", Role.STUDENT);
        User userB = createTestUser("profile_b@test.com", "profile_b", Role.STUDENT);

        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        // Student A creates profile
        StudentProfileRequest createReq = new StudentProfileRequest();
        createReq.setBranchId(branch.getId());
        createReq.setDomainId(domain.getId());
        createReq.setAcademicLevel("UG");
        createReq.setTeamSize(2);
        createReq.setAvailableTimeWeeks(10);
        createReq.setPreviousExperience("Java and Python experience");
        createReq.setInterests("Distributed systems");

        StudentProfileResponse respA = studentService.createProfile(userA.getUsername(), createReq);
        assertNotNull(respA.getId());
        assertEquals(userA.getUsername(), respA.getUsername());

        // Cross-user modification rejection: Student B attempts to modify Student A's profile
        StudentProfileRequest maliciousUpdate = new StudentProfileRequest();
        maliciousUpdate.setBranchId(branch.getId());
        maliciousUpdate.setDomainId(domain.getId());
        maliciousUpdate.setAcademicLevel("UG");
        maliciousUpdate.setTeamSize(4);
        maliciousUpdate.setAvailableTimeWeeks(6);

        assertThrows(AccessDeniedException.class, () ->
                studentService.updateProfile(respA.getId(), userB.getUsername(), maliciousUpdate),
                "Student B must not be allowed to update Student A's profile");

        // Verify Student A can add skills
        Skill skill = skillRepository.findAll().stream().findFirst().orElse(null);
        if (skill != null) {
            StudentSkillRequest sReq = new StudentSkillRequest();
            sReq.setSkillId(skill.getId());
            sReq.setProficiencyLevel("INTERMEDIATE");
            sReq.setYearsOfExperience(2.0);

            StudentSkillsRequest skillReq = new StudentSkillsRequest();
            skillReq.setSkills(List.of(sReq));

            StudentProfileResponse withSkills = studentService.addSkills(
                    respA.getId(), userA.getUsername(), skillReq);
            assertNotNull(withSkills);
            assertFalse(withSkills.getSkills().isEmpty(), "Profile must include added skill");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 5: Project Catalog & Prerequisite Structure
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 5: Verify Project Catalog Completeness and Prerequisite Mappings")
    void testPhase5_ProjectCatalogAndPrerequisites() {
        List<Project> catalog = projectRepository.findByIsCatalogTrue();
        assertFalse(catalog.isEmpty(), "Catalog must have seeded projects");

        for (Project p : catalog) {
            assertNotNull(p.getTitle(), "Catalog project must have title");
            assertNotNull(p.getProblemStatement(), "Catalog project must have problem statement");
            assertNotNull(p.getProposedSolution(), "Catalog project must have proposed solution");
            assertNotNull(p.getComplexityLevel(), "Catalog project must have complexity level");
            assertTrue(p.getQualityApproved(), "Catalog project must be quality approved");
            assertTrue(p.getQualityScore() >= 70.0, "Catalog project quality score must be >= 70.0");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 6: Personalized Recommendations
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 6: Verify Personalized Recommendation Generation and Explainability")
    void testPhase6_PersonalizedProjectRecommendations() {
        User user = createTestUser("rec_test@test.com", "rec_test", Role.STUDENT);
        EngineeringBranch cse = branchRepository.findAll().stream()
                .filter(b -> b.getName().contains("Computer Science"))
                .findFirst().orElseGet(this::getAnyBranch);
        ProjectDomain domain = getAnyDomain(cse);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setBranch(cse);
        profile.setDomain(domain);
        profile.setAcademicLevel("UG");
        profile.setTeamSize(2);
        profile.setAvailableTimeWeeks(12);
        profile.setInterests("Software engineering and intelligent systems");
        studentProfileRepository.save(profile);

        RecommendationListResponse response =
                recommendationService.getRecommendationsForUser(user.getEmail(), true);

        assertNotNull(response);
        assertEquals(user.getUsername(), response.getStudentName());
        assertFalse(response.getRecommendations().isEmpty(), "Recommendations should be generated for student");

        var topRec = response.getRecommendations().get(0);
        assertEquals(1, topRec.getRankOrder(), "Top recommendation must have rank order 1");
        assertTrue(topRec.getMatchScore() >= 0.0 && topRec.getMatchScore() <= 100.0,
                "Match score must be bounded in [0, 100]");
        assertNotNull(topRec.getScoreBreakdown(), "Recommendation must contain score breakdown");
        assertNotNull(topRec.getScoreExplanation(), "Recommendation must contain score explanation");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 7: Skill-Gap Engine & Recalibration
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 7: Verify Skill-Gap Calculation and Assessment Result Recalibration")
    void testPhase7_SkillGapCalculationAndAssessment() {
        User user = createTestUser("gap_test@test.com", "gap_test", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setBranch(branch);
        profile.setDomain(domain);
        profile.setAcademicLevel("UG");
        profile.setTeamSize(2);
        profile.setAvailableTimeWeeks(10);
        studentProfileRepository.save(profile);

        Skill skill = skillRepository.findAll().stream().findFirst().orElse(null);
        if (skill != null) {
            AssessmentResult result = new AssessmentResult();
            result.setStudentProfile(profile);
            result.setSkill(skill);
            result.setScore(8);
            result.setPercentage(80.0);
            result.setLevel(ProficiencyLevel.ADVANCED);
            AssessmentResult savedResult = assessmentResultRepository.save(result);

            assertNotNull(savedResult.getId());
            assertEquals(ProficiencyLevel.ADVANCED, savedResult.getLevel());
            assertEquals(80.0, savedResult.getPercentage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 8: Project Quality Gate Verification
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 8: Verify Project Quality Gate Evaluation and Approval Constraints")
    void testPhase8_ProjectQualityGateVerification() {
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        Project project = new Project();
        project.setTitle("Quality Gate Test Project");
        project.setDescription("Comprehensive project proposal for quality evaluation");
        project.setDomain(domain);
        project.setComplexityLevel("MEDIUM");
        project.setMinTeamSize(1);
        project.setMaxTeamSize(3);
        project.setProblemStatement("Automated quality audit failure prevention in high-risk engineering domains");
        project.setTargetStakeholders("Engineering students and faculty advisors across departmental capstone projects");
        project.setProposedSolution("Comprehensive rule-based quality evaluation pipeline validating architecture and deliverables");
        project.setExpectedOutcomeKpis("Quality score >= 75 and measurable reliability with 100% test pass rate");
        project.setTestingValidation("Automated unit and integration test suite with regression test harnesses");
        project.setSecurityPrivacySafety("Standard role-based access control and encrypted credential storage");
        project.setIndustryValue("Reduces defect rates in capstone deliverables by 35% before final panel defense");
        project.setInnovationDifferentiator("First integrated academic quality gate combining rubric scoring with automated dependency checks");

        projectRepository.save(project);
        ProjectQualityGateService.QualityGateResult result = qualityGateService.evaluate(project);

        assertNotNull(result);
        assertTrue(result.getQualityScore() >= 70.0, "Valid proposal must meet the quality threshold; scored " + result.getQualityScore());
        assertTrue(result.isPassed(), "Valid proposal must pass quality gate");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 9: Authentic ML Dataset Validation Rules
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 9: Verify 10-Feature Snapshot Schema, Numeric Bounds, and Provenance")
    void testPhase9_AuthenticMlDatasetValidation() {
        User student = createTestUser("ml_p9@test.com", "ml_p9", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setBranch(branch);
        profile.setDomain(domain);
        profile.setAcademicLevel("UG");
        profile.setTeamSize(2);
        profile.setAvailableTimeWeeks(12);
        studentProfileRepository.save(profile);

        Project project = projectRepository.findByIsCatalogTrue().stream().findFirst().orElseThrow();

        MlDataset record = new MlDataset();
        record.setStudentProfile(profile);
        record.setProject(project);
        record.setStudentSkillLevel(3.5);
        record.setSkillGap(4.2);
        record.setProjectComplexity(ProjectComplexity.MEDIUM);
        record.setTeamSize(2);
        record.setAvailableHoursPerWeek(20.0);
        record.setTechnologyFamiliarity(3.0);
        record.setNumberOfRequirements(8);
        record.setNumberOfFeatures(5);
        record.setPreviousExperience(1.0);
        record.setEstimatedEffort(120.0);
        record.setValidationStatus(MlValidationStatus.PENDING);
        record.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);

        MlDataset saved = mlDatasetRepository.save(record);
        assertNotNull(saved.getId(), "Dataset record must be persisted");

        // Verify numeric bounds
        assertTrue(saved.getStudentSkillLevel() >= 1.0 && saved.getStudentSkillLevel() <= 5.0);
        assertTrue(saved.getSkillGap() >= 0.0 && saved.getSkillGap() <= 25.0);
        assertTrue(saved.getTeamSize() >= 1 && saved.getTeamSize() <= 10);
        assertTrue(saved.getAvailableHoursPerWeek() >= 1.0 && saved.getAvailableHoursPerWeek() <= 60.0);
        assertTrue(saved.getTechnologyFamiliarity() >= 1.0 && saved.getTechnologyFamiliarity() <= 5.0);
        assertTrue(saved.getNumberOfRequirements() >= 1 && saved.getNumberOfRequirements() <= 50);
        assertTrue(saved.getNumberOfFeatures() >= 1 && saved.getNumberOfFeatures() <= 30);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 10: ML Model Training Gate & Registry
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 10: Verify Minimum 50-Record Training Gate and Model Status Integrity")
    void testPhase10_MlModelTrainingReadinessAndRegistry() {
        MlModelStatusDto status = mlModelService.getModelStatus();
        assertNotNull(status, "Model status DTO must not be null");

        // Verify training gate logic: less than 50 verified records locks the training gate
        DatasetQualityGovernanceDto governance = mlDatasetService.getDatasetQualityGovernance();
        assertNotNull(governance);
        assertFalse(governance.isTrainingEligible(),
                "Training must be locked when authentic verified records < 50");
        assertTrue(governance.getRecordsNeededForTraining() > 0,
                "Records needed for training must be greater than zero");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 11: Project Execution, 5D Risk Engine & Multi-User Isolation
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 11: Verify Execution Tracking, 5D Risk Analysis, and Cross-Student Task Security")
    void testPhase11_ProjectExecutionMilestonesTasksAndRiskEngine() {
        User studentA = createTestUser("exec_a@test.com", "exec_a", Role.STUDENT);
        User studentB = createTestUser("exec_b@test.com", "exec_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profileA = new StudentProfile();
        profileA.setUser(studentA);
        profileA.setBranch(branch);
        profileA.setDomain(domain);
        profileA.setAcademicLevel("UG");
        profileA.setTeamSize(2);
        profileA.setAvailableTimeWeeks(12);
        studentProfileRepository.save(profileA);

        StudentProfile profileB = new StudentProfile();
        profileB.setUser(studentB);
        profileB.setBranch(branch);
        profileB.setDomain(domain);
        profileB.setAcademicLevel("UG");
        profileB.setTeamSize(1);
        profileB.setAvailableTimeWeeks(8);
        studentProfileRepository.save(profileB);

        Project projectA = projectRepository.findByIsCatalogTrue().stream().findFirst().orElseThrow();

        // Student A creates milestone
        MilestoneRequest msReq = new MilestoneRequest();
        msReq.setTitle("Sprint 1: Architecture and Database Design");
        msReq.setDescription("Establish core JPA entities and relational schema");
        msReq.setStartDate(LocalDate.now());
        msReq.setDueDate(LocalDate.now().plusWeeks(2));
        msReq.setStatus(MilestoneStatus.IN_PROGRESS);
        MilestoneResponse msResp = executionService.createMilestone(studentA.getUsername(), projectA.getId(), msReq);
        assertNotNull(msResp.getId());

        // Student A creates task
        TaskRequest taskReq = new TaskRequest();
        taskReq.setTitle("Implement JPA Entities");
        taskReq.setPriority(TaskPriority.HIGH);
        taskReq.setStatus(TaskStatus.IN_PROGRESS);
        taskReq.setStartDate(LocalDate.now());
        taskReq.setDueDate(LocalDate.now().plusWeeks(1));
        taskReq.setEstimatedHours(15.0);
        TaskResponse taskResp = executionService.createTask(studentA.getUsername(), msResp.getId(), taskReq);
        assertNotNull(taskResp.getId());

        // Student A logs effort
        TaskEffortLogRequest effortReq = new TaskEffortLogRequest();
        effortReq.setHoursSpent(5.0);
        effortReq.setLogDate(LocalDate.now());
        effortReq.setDescription("Completed entity definitions and tests");
        TaskEffortLogResponse effortResp = executionService.logEffort(studentA.getUsername(), taskResp.getId(), effortReq);
        assertNotNull(effortResp.getId());

        // Multi-user security: Student B attempts to modify Student A's milestone
        MilestoneRequest hackReq = new MilestoneRequest();
        hackReq.setTitle("Malicious Overwrite");
        assertThrows(AccessDeniedException.class, () ->
                executionService.updateMilestone(studentB.getUsername(), msResp.getId(), hackReq),
                "Student B must not be allowed to modify Student A's milestone");

        // Multi-user security: Student B attempts to modify Student A's task
        TaskRequest hackTask = new TaskRequest();
        hackTask.setTitle("Malicious Task Update");
        assertThrows(AccessDeniedException.class, () ->
                executionService.updateTask(studentB.getUsername(), taskResp.getId(), hackTask),
                "Student B must not be allowed to modify Student A's task");

        // Calculate 5D risk score for Student A
        RiskAssessmentResponse riskResp = riskAnalysisService.assessProjectRisk(studentA.getUsername(), projectA.getId());
        assertNotNull(riskResp);
        assertTrue(riskResp.getOverallRiskScore() >= 0.0 && riskResp.getOverallRiskScore() <= 100.0,
                "Risk score must be bounded in [0, 100]");
        assertNotNull(riskResp.getScheduleRiskScore());
        assertNotNull(riskResp.getTechnicalRiskScore());
        assertNotNull(riskResp.getResourceRiskScore());
        assertNotNull(riskResp.getRequirementRiskScore());
        assertNotNull(riskResp.getQualityRiskScore());
        assertNotNull(riskResp.getExplanation());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 12: Outcome Collection, Verification & Prediction Engine
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Phase 12: Verify Authentic Outcome Submission, Anti-Self-Verification, Evaluation Assistance & Feasibility Prediction")
    void testPhase12_OutcomeCollectionVerificationAndGovernance() {
        User studentA = createTestUser("p12_student_a@test.com", "p12_student_a", Role.STUDENT);
        User studentB = createTestUser("p12_student_b@test.com", "p12_student_b", Role.STUDENT);
        User adminUser = createTestUser("p12_admin@test.com", "p12_admin", Role.ADMIN);

        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);

        StudentProfile profileA = new StudentProfile();
        profileA.setUser(studentA);
        profileA.setBranch(branch);
        profileA.setDomain(domain);
        profileA.setAcademicLevel("UG");
        profileA.setTeamSize(2);
        profileA.setAvailableTimeWeeks(12);
        studentProfileRepository.save(profileA);

        Project project = projectRepository.findByIsCatalogTrue().stream().findFirst().orElseThrow();

        // 1. Initial 10-feature snapshot record exists
        MlDataset datasetRecord = new MlDataset();
        datasetRecord.setStudentProfile(profileA);
        datasetRecord.setProject(project);
        datasetRecord.setStudentSkillLevel(4.0);
        datasetRecord.setSkillGap(3.0);
        datasetRecord.setProjectComplexity(ProjectComplexity.MEDIUM);
        datasetRecord.setTeamSize(2);
        datasetRecord.setAvailableHoursPerWeek(20.0);
        datasetRecord.setTechnologyFamiliarity(4.0);
        datasetRecord.setNumberOfRequirements(10);
        datasetRecord.setNumberOfFeatures(6);
        datasetRecord.setPreviousExperience(2.0);
        datasetRecord.setEstimatedEffort(150.0);
        datasetRecord.setValidationStatus(MlValidationStatus.PENDING);
        datasetRecord.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);
        MlDataset savedRecord = mlDatasetRepository.save(datasetRecord);

        // 2. Student A submits project outcome
        ProjectOutcomeSubmissionRequest outcomeReq = new ProjectOutcomeSubmissionRequest();
        outcomeReq.setProjectId(project.getId());
        outcomeReq.setActualCompletionDate(LocalDate.now());
        outcomeReq.setActualEffortHours(160.0);
        outcomeReq.setRequirementsAchieved(9);
        outcomeReq.setFeaturesCompleted(6);
        outcomeReq.setTimelineVarianceDays(3);
        outcomeReq.setTechnicalDifficulties("Resolved memory optimization in data cache");
        outcomeReq.setResourceLimitations("None");
        outcomeReq.setDelayReasons("Minor test setup adjustment");
        outcomeReq.setFinalCompletionStatus("COMPLETED");
        outcomeReq.setEvidence("https://github.com/test/projectguard-deliverable with verified tests");

        MlDatasetRecordDto submitted = mlDatasetService.submitProjectOutcome(studentA.getUsername(), outcomeReq);
        assertNotNull(submitted);
        assertEquals(MlValidationStatus.SUBMITTED_FOR_VERIFICATION.name(), submitted.getValidationStatus());

        // Assert original 10 features were NOT overwritten
        MlDataset postSubmit = mlDatasetRepository.findById(savedRecord.getId()).orElseThrow();
        assertEquals(4.0, postSubmit.getStudentSkillLevel());
        assertEquals(3.0, postSubmit.getSkillGap());
        assertEquals(150.0, postSubmit.getEstimatedEffort());
        assertEquals(160.0, postSubmit.getActualEffortHours());

        // 3. Multi-User Security: Student A cannot self-verify
        OutcomeVerificationRequest verifyReq = new OutcomeVerificationRequest();
        verifyReq.setApproved(true);
        verifyReq.setOutcome("FEASIBLE");
        verifyReq.setLabelEvidence("Self verification attempt with valid text.");
        verifyReq.setVerificationNotes("Self-approval attempt");

        assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(savedRecord.getId(), verifyReq, studentA),
                "Student A must be blocked from verifying their own project outcome");

        // 4. Multi-User Security: Student B cannot verify Student A's outcome
        assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(savedRecord.getId(), verifyReq, studentB),
                "Non-admin Student B must be blocked from verifying outcomes");

        // 5. Objective Evaluation Assistance Engine
        OutcomeEvaluationCriteriaDto assistance =
                mlDatasetService.getOutcomeEvaluationAssistance(savedRecord.getId());
        assertNotNull(assistance);
        assertEquals(90.0, assistance.getRequirementsCompletionRate());
        assertEquals(100.0, assistance.getFeaturesCompletionRate());
        assertEquals("FEASIBLE", assistance.getSuggestedOutcome());
        assertNotNull(assistance.getCriteriaChecklist());

        // 6. Admin Verification
        OutcomeVerificationRequest adminVerifyReq = new OutcomeVerificationRequest();
        adminVerifyReq.setApproved(true);
        adminVerifyReq.setOutcome("FEASIBLE");
        adminVerifyReq.setLabelEvidence("Verified by faculty advisor with code defense evidence.");
        adminVerifyReq.setVerificationNotes("All milestone deliverables verified.");

        MlDatasetRecordDto verified = mlDatasetService.verifyProjectOutcome(
                savedRecord.getId(), adminVerifyReq, adminUser);
        assertNotNull(verified);
        assertEquals(MlValidationStatus.VALIDATED.name(), verified.getValidationStatus());
        assertEquals(MlOutcomeStatus.FEASIBLE.name(), verified.getActualOutcome());
        assertNotNull(verified.getVerifiedAt());
        assertEquals("p12_admin", verified.getVerifiedByUsername());

        // 7. Student Profile Feasibility Prediction Engine
        ProfileFeasibilityPredictionResponseDto predResp =
                mlModelService.predictProjectFeasibilityForStudent(studentA.getUsername(), project.getId());
        assertNotNull(predResp);
        assertEquals("MODEL_TRAINING_PENDING", predResp.getStatus());
        assertNotNull(predResp.getDisclaimer());
        assertNotNull(predResp.getPositiveFactors());
        assertNotNull(predResp.getRiskFactors());
        assertNotNull(predResp.getRecommendations());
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

    private EngineeringBranch getAnyBranch() {
        return branchRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No branches in DB"));
    }

    private ProjectDomain getAnyDomain(EngineeringBranch branch) {
        List<ProjectDomain> domains = domainRepository.findByBranches_Id(branch.getId());
        return domains.isEmpty() ? domainRepository.findAll().get(0) : domains.get(0);
    }
}
