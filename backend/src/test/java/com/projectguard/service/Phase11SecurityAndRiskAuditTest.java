package com.projectguard.service;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Phase11SecurityAndRiskAuditTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMilestoneRepository milestoneRepository;
    @Mock private ProjectTaskRepository taskRepository;
    @Mock private TaskEffortLogRepository effortLogRepository;
    @Mock private ProjectRiskAssessmentRepository assessmentRepository;
    @Mock private ProjectRiskRepository riskRepository;
    @Mock private EarlyWarningRepository earlyWarningRepository;
    @Mock private RiskMitigationActionRepository mitigationActionRepository;
    @Mock private ProjectProgressSnapshotRepository snapshotRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentProjectRecommendationRepository recommendationRepository;
    @Mock private MlDatasetService mlDatasetService;
    @Mock private MlServiceClient mlServiceClient;
    @Mock private ProjectExecutionService executionService;

    @InjectMocks
    private ProjectRiskAnalysisService riskAnalysisService;

    private User studentA;
    private User studentB;
    private User adminUser;
    private StudentProfile profileA;
    private StudentProfile profileB;
    private Project projectA;
    private Project catalogProject;

    @BeforeEach
    void setUp() {
        studentA = new User();
        studentA.setId(101L);
        studentA.setEmail("studentA@test.com");
        studentA.setUsername("studentA");
        studentA.setRole(Role.STUDENT);

        studentB = new User();
        studentB.setId(102L);
        studentB.setEmail("studentB@test.com");
        studentB.setUsername("studentB");
        studentB.setRole(Role.STUDENT);

        adminUser = new User();
        adminUser.setId(999L);
        adminUser.setEmail("admin@test.com");
        adminUser.setUsername("admin");
        adminUser.setRole(Role.ADMIN);

        profileA = new StudentProfile();
        profileA.setId(201L);
        profileA.setUser(studentA);
        profileA.setTeamSize(1);
        profileA.setAvailableTimeWeeks(15);

        profileB = new StudentProfile();
        profileB.setId(202L);
        profileB.setUser(studentB);
        profileB.setTeamSize(2);
        profileB.setAvailableTimeWeeks(20);

        projectA = new Project();
        projectA.setId(501L);
        projectA.setTitle("Student A Customized Project");
        projectA.setIsCatalog(false);
        projectA.setStudentProfile(profileA);
        projectA.setMinTeamSize(1);
        projectA.setComplexityLevel("INTERMEDIATE");

        catalogProject = new Project();
        catalogProject.setId(502L);
        catalogProject.setTitle("Catalog Machine Health Project");
        catalogProject.setIsCatalog(true);
        catalogProject.setMinTeamSize(2);
        catalogProject.setComplexityLevel("HARD");
    }

    // ─── 1. Security & Ownership Tests ─────────────────────────────────────────

    @Test
    @DisplayName("Security: Cross-student access to unowned milestone is rejected")
    void testSecurity_CrossStudentAccess_MilestoneBlocked() {
        ProjectMilestone milestoneB = new ProjectMilestone();
        milestoneB.setId(801L);
        milestoneB.setProject(catalogProject);
        milestoneB.setStudentProfile(profileB); // Owned by Student B

        ProjectExecutionService exec = new ProjectExecutionService(
                projectRepository, milestoneRepository, taskRepository, effortLogRepository,
                studentProfileRepository, userRepository, recommendationRepository, snapshotRepository
        );

        when(userRepository.findByEmail("studentA@test.com")).thenReturn(Optional.of(studentA));
        when(studentProfileRepository.findByUserId(101L)).thenReturn(Optional.of(profileA));
        when(milestoneRepository.findById(801L)).thenReturn(Optional.of(milestoneB));

        MilestoneRequest updateReq = new MilestoneRequest();
        updateReq.setTitle("Malicious Overwrite");

        assertThrows(AccessDeniedException.class, () ->
                exec.updateMilestone("studentA@test.com", 801L, updateReq)
        );
    }

    @Test
    @DisplayName("Security: Cross-student access to unowned task is rejected")
    void testSecurity_CrossStudentAccess_TaskBlocked() {
        ProjectTask taskB = new ProjectTask();
        taskB.setId(901L);
        taskB.setStudentProfile(profileB); // Owned by Student B

        ProjectExecutionService exec = new ProjectExecutionService(
                projectRepository, milestoneRepository, taskRepository, effortLogRepository,
                studentProfileRepository, userRepository, recommendationRepository, snapshotRepository
        );

        when(userRepository.findByEmail("studentA@test.com")).thenReturn(Optional.of(studentA));
        when(studentProfileRepository.findByUserId(101L)).thenReturn(Optional.of(profileA));
        when(taskRepository.findById(901L)).thenReturn(Optional.of(taskB));

        TaskRequest updateReq = new TaskRequest();
        updateReq.setTitle("Malicious Task Update");

        assertThrows(AccessDeniedException.class, () ->
                exec.updateTask("studentA@test.com", 901L, updateReq)
        );
    }

    @Test
    @DisplayName("Security: Admin is authorized to access any project")
    void testSecurity_AdminAccessAuthorized() {
        ProjectExecutionService exec = new ProjectExecutionService(
                projectRepository, milestoneRepository, taskRepository, effortLogRepository,
                studentProfileRepository, userRepository, recommendationRepository, snapshotRepository
        );

        when(projectRepository.findById(501L)).thenReturn(Optional.of(projectA));

        Project result = exec.getAuthorizedProject(501L, null, adminUser);
        assertNotNull(result);
        assertEquals(501L, result.getId());
    }

    // ─── 2. Risk Engine & Missing Data Tests ───────────────────────────────────

    @Test
    @DisplayName("Risk Engine: Insufficient/Empty backlog handles safely with baseline score")
    void testRiskEngine_EmptyProject_HandledSafely() {
        when(executionService.getUser("studentA@test.com")).thenReturn(studentA);
        when(executionService.resolveStudentProfile(studentA)).thenReturn(profileA);
        when(executionService.getAuthorizedProject(501L, profileA, studentA)).thenReturn(projectA);

        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(501L, 201L)).thenReturn(Collections.emptyList());
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(501L, 201L)).thenReturn(Collections.emptyList());

        when(mlDatasetService.calculateSkillGap(profileA, projectA)).thenReturn(0.0);
        when(mlDatasetService.calculateStudentSkillLevel(profileA)).thenReturn(3.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(profileA, projectA)).thenReturn(3.0);
        when(mlDatasetService.calculateNumberOfRequirements(projectA)).thenReturn(3);
        when(mlDatasetService.calculateNumberOfFeatures(projectA)).thenReturn(2);

        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false));

        when(assessmentRepository.save(any(ProjectRiskAssessment.class))).thenAnswer(i -> {
            ProjectRiskAssessment a = i.getArgument(0);
            a.setId(10L);
            return a;
        });
        when(riskRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        RiskAssessmentResponse response = riskAnalysisService.assessProjectRisk("studentA@test.com", 501L);

        assertNotNull(response);
        assertEquals(501L, response.getProjectId());
        assertEquals(RiskSeverity.LOW, response.getRiskLevel());
        assertEquals("RULE_BASED", response.getAssessmentType());
        assertNull(response.getMlModelVersion());
        assertTrue(response.getOverallRiskScore() < 25.0, "Score should be in LOW band when no blockers or delays exist");
    }

    // ─── 3. Early Warning Deduplication & Resolution Tests ────────────────────

    @Test
    @DisplayName("Early Warnings: Deduplication prevents duplicate alerts on repeated assessment")
    void testEarlyWarnings_DeduplicationPreserved() {
        ProjectMilestone imminentMilestone = new ProjectMilestone();
        imminentMilestone.setId(777L);
        imminentMilestone.setTitle("Final Architecture Defense");
        imminentMilestone.setDueDate(LocalDate.now().plusDays(2)); // Due in 2 days
        imminentMilestone.setCompletionPercentage(20.0); // Only 20% complete
        imminentMilestone.setStatus(MilestoneStatus.IN_PROGRESS);

        when(executionService.getUser("studentA@test.com")).thenReturn(studentA);
        when(executionService.resolveStudentProfile(studentA)).thenReturn(profileA);
        when(executionService.getAuthorizedProject(501L, profileA, studentA)).thenReturn(projectA);

        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(501L, 201L)).thenReturn(List.of(imminentMilestone));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(501L, 201L)).thenReturn(Collections.emptyList());

        when(mlDatasetService.calculateSkillGap(profileA, projectA)).thenReturn(2.0);
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false));

        // Existing warning mock for dedup
        EarlyWarning existingWarning = new EarlyWarning();
        existingWarning.setId(333L);
        existingWarning.setDedupKey("MS_IMM_DELAY_777_" + imminentMilestone.getDueDate());
        existingWarning.setIsResolved(false);

        when(earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(eq(501L), eq(201L), anyString()))
                .thenReturn(Optional.of(existingWarning));
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> i.getArgument(0));

        when(mitigationActionRepository.findByProjectIdAndStudentProfileIdAndStatus(501L, 201L, MitigationStatus.OPEN)).thenReturn(Collections.emptyList());
        when(mitigationActionRepository.save(any(RiskMitigationAction.class))).thenAnswer(i -> {
            RiskMitigationAction m = i.getArgument(0);
            m.setId(99L);
            return m;
        });

        when(assessmentRepository.save(any(ProjectRiskAssessment.class))).thenAnswer(i -> {
            ProjectRiskAssessment a = i.getArgument(0);
            a.setId(11L);
            return a;
        });
        when(riskRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        RiskAssessmentResponse response = riskAnalysisService.assessProjectRisk("studentA@test.com", 501L);

        assertNotNull(response);
        assertEquals(1, response.getActiveWarnings().size());
        assertEquals(333L, response.getActiveWarnings().get(0).getId(), "Should update existing warning rather than creating duplicate");
    }

    @Test
    @DisplayName("Early Warnings: Resolution prevents reappearance as active warning")
    void testEarlyWarnings_ResolvedWorkflow() {
        EarlyWarning activeWarning = new EarlyWarning();
        activeWarning.setId(444L);
        activeWarning.setProject(projectA);
        activeWarning.setStudentProfile(profileA);
        activeWarning.setIsAcknowledged(false);
        activeWarning.setIsResolved(false);

        when(executionService.getUser("studentA@test.com")).thenReturn(studentA);
        when(executionService.resolveStudentProfile(studentA)).thenReturn(profileA);
        when(earlyWarningRepository.findById(444L)).thenReturn(Optional.of(activeWarning));
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> i.getArgument(0));

        EarlyWarningResponse resolved = riskAnalysisService.resolveEarlyWarning("studentA@test.com", 444L);

        assertTrue(resolved.getIsResolved());
        assertNotNull(resolved.getResolvedAt());
        verify(earlyWarningRepository).save(argThat(EarlyWarning::getIsResolved));
    }

    // ─── 4. Project-Specific Differentiation Tests (Projects A, B, C) ──────────

    @Test
    @DisplayName("Scenario Verification: Projects A (High), B (Low), and C (Baseline Insufficient) produce distinct scores")
    void testDifferentiatedRiskScores_ThreeProjects() {
        // Setup User & Profile
        when(executionService.getUser("studentA@test.com")).thenReturn(studentA);
        when(executionService.resolveStudentProfile(studentA)).thenReturn(profileA);

        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false));
        when(assessmentRepository.save(any(ProjectRiskAssessment.class))).thenAnswer(i -> i.getArgument(0));
        when(riskRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> i.getArgument(0));
        when(mitigationActionRepository.save(any(RiskMitigationAction.class))).thenAnswer(i -> i.getArgument(0));

        // ── PROJECT A (129): Delayed milestone, blocked task, effort overrun
        Project project129 = new Project();
        project129.setId(129L);
        project129.setTitle("High Risk AI Engine");
        project129.setIsCatalog(true);
        project129.setMinTeamSize(1);
        project129.setComplexityLevel("INTERMEDIATE");
        project129.setQualityScore(80.0);

        ProjectMilestone mDelayed = new ProjectMilestone();
        mDelayed.setId(101L);
        mDelayed.setDueDate(LocalDate.now().minusDays(5));
        mDelayed.setStatus(MilestoneStatus.DELAYED);
        mDelayed.setCompletionPercentage(20.0);

        ProjectTask tBlocked = new ProjectTask();
        tBlocked.setId(201L);
        tBlocked.setTitle("Hardware Sensor Driver Integration");
        tBlocked.setMilestone(mDelayed);
        tBlocked.setStatus(TaskStatus.BLOCKED);
        tBlocked.setIsBlocked(true);
        tBlocked.setBlockerReason("API auth failure");
        tBlocked.setEstimatedHours(10.0);
        tBlocked.setActualHours(20.0); // overrun
        tBlocked.setDueDate(LocalDate.now().minusDays(3));

        when(executionService.getAuthorizedProject(129L, profileA, studentA)).thenReturn(project129);
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(129L, 201L)).thenReturn(List.of(mDelayed));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(129L, 201L)).thenReturn(List.of(tBlocked));
        when(mlDatasetService.calculateSkillGap(profileA, project129)).thenReturn(5.0);
        when(mlDatasetService.calculateStudentSkillLevel(profileA)).thenReturn(3.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(profileA, project129)).thenReturn(2.5);
        when(mlDatasetService.calculateNumberOfRequirements(project129)).thenReturn(5);
        when(mlDatasetService.calculateNumberOfFeatures(project129)).thenReturn(4);

        RiskAssessmentResponse responseA = riskAnalysisService.assessProjectRisk("studentA@test.com", 129L);

        // ── PROJECT B (130): Completed & on-track milestones, no blockers
        Project project130 = new Project();
        project130.setId(130L);
        project130.setTitle("On-Track Low Risk Service");
        project130.setIsCatalog(true);
        project130.setMinTeamSize(1);
        project130.setComplexityLevel("INTERMEDIATE");
        project130.setQualityScore(80.0);

        ProjectMilestone mDone = new ProjectMilestone();
        mDone.setId(102L);
        mDone.setDueDate(LocalDate.now().minusDays(5));
        mDone.setStatus(MilestoneStatus.COMPLETED);
        mDone.setCompletionPercentage(100.0);

        ProjectMilestone mUpcoming = new ProjectMilestone();
        mUpcoming.setId(103L);
        mUpcoming.setDueDate(LocalDate.now().plusDays(20));
        mUpcoming.setStatus(MilestoneStatus.IN_PROGRESS);
        mUpcoming.setCompletionPercentage(60.0);

        ProjectTask tDone = new ProjectTask();
        tDone.setId(202L);
        tDone.setMilestone(mDone);
        tDone.setStatus(TaskStatus.COMPLETED);
        tDone.setIsBlocked(false);
        tDone.setEstimatedHours(10.0);
        tDone.setActualHours(9.5);

        ProjectTask tOnTrack = new ProjectTask();
        tOnTrack.setId(203L);
        tOnTrack.setMilestone(mUpcoming);
        tOnTrack.setStatus(TaskStatus.IN_PROGRESS);
        tOnTrack.setIsBlocked(false);
        tOnTrack.setEstimatedHours(15.0);
        tOnTrack.setActualHours(14.0);
        tOnTrack.setDueDate(LocalDate.now().plusDays(15));

        when(executionService.getAuthorizedProject(130L, profileA, studentA)).thenReturn(project130);
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(130L, 201L)).thenReturn(List.of(mDone, mUpcoming));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(130L, 201L)).thenReturn(List.of(tDone, tOnTrack));
        when(mlDatasetService.calculateSkillGap(profileA, project130)).thenReturn(2.0);
        when(mlDatasetService.calculateStudentSkillLevel(profileA)).thenReturn(3.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(profileA, project130)).thenReturn(3.0);
        when(mlDatasetService.calculateNumberOfRequirements(project130)).thenReturn(5);
        when(mlDatasetService.calculateNumberOfFeatures(project130)).thenReturn(4);

        RiskAssessmentResponse responseB = riskAnalysisService.assessProjectRisk("studentA@test.com", 130L);

        // ── PROJECT C (131): Zero execution records (Baseline Insufficient Data)
        Project project131 = new Project();
        project131.setId(131L);
        project131.setTitle("Unstarted Project C");
        project131.setIsCatalog(true);
        project131.setMinTeamSize(1);
        project131.setComplexityLevel("INTERMEDIATE");
        project131.setQualityScore(80.0);

        when(executionService.getAuthorizedProject(131L, profileA, studentA)).thenReturn(project131);
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(131L, 201L)).thenReturn(Collections.emptyList());
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(131L, 201L)).thenReturn(Collections.emptyList());
        when(mlDatasetService.calculateSkillGap(profileA, project131)).thenReturn(2.0);
        when(mlDatasetService.calculateStudentSkillLevel(profileA)).thenReturn(3.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(profileA, project131)).thenReturn(3.0);
        when(mlDatasetService.calculateNumberOfRequirements(project131)).thenReturn(5);
        when(mlDatasetService.calculateNumberOfFeatures(project131)).thenReturn(4);

        RiskAssessmentResponse responseC = riskAnalysisService.assessProjectRisk("studentA@test.com", 131L);

        // ── ASSERT DIFFERENTIATION & HONEST HANDLING
        assertNotNull(responseA);
        assertNotNull(responseB);
        assertNotNull(responseC);

        // Score differentiation: A (High) > C (Baseline) > B (Low)
        System.out.println("Project A Score: " + responseA.getOverallRiskScore() + " (" + responseA.getRiskLevel() + ")");
        System.out.println("Project B Score: " + responseB.getOverallRiskScore() + " (" + responseB.getRiskLevel() + ")");
        System.out.println("Project C Score: " + responseC.getOverallRiskScore() + " (" + responseC.getRiskLevel() + ")");

        assertTrue(responseA.getOverallRiskScore() > 40.0, "Project A should have high risk score due to delays and blockers");
        assertTrue(responseB.getOverallRiskScore() < 25.0, "Project B should have low risk score due to clean execution");
        assertNotEquals(responseA.getOverallRiskScore(), responseB.getOverallRiskScore(), "Scores must be distinct");
        assertNotEquals(responseB.getOverallRiskScore(), responseC.getOverallRiskScore(), "Scores must be distinct");

        // Execution data flags
        assertTrue(responseA.getHasExecutionData());
        assertTrue(responseB.getHasExecutionData());
        assertFalse(responseC.getHasExecutionData(), "Project C must honestly report hasExecutionData = false");

        // Breakdown confidence
        assertEquals("HIGH", responseA.getBreakdown().get("dataConfidence"));
        assertEquals("HIGH", responseB.getBreakdown().get("dataConfidence"));
        assertEquals("INSUFFICIENT_EXECUTION_DATA", responseC.getBreakdown().get("dataConfidence"));

        // Explainable reasoning for missing data
        assertTrue(responseC.getExplanation().contains("Insufficient Execution Data"),
                "Project C reasoning must explain that no milestones or tasks are defined");

        // Early warnings differentiation
        assertFalse(responseA.getActiveWarnings().isEmpty(), "Project A must have early warnings triggered");
        assertTrue(responseC.getActiveWarnings().isEmpty(), "Project C has no active tasks to trigger delay warnings");
    }
}
