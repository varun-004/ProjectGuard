package com.projectguard.service;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectRiskAnalysisServiceTest {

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
    @Mock private MlDatasetService mlDatasetService;
    @Mock private MlServiceClient mlServiceClient;
    @Mock private ProjectExecutionService executionService;

    @InjectMocks
    private ProjectRiskAnalysisService riskAnalysisService;

    private User testUser;
    private StudentProfile testProfile;
    private Project testProject;
    private ProjectMilestone delayedMilestone;
    private ProjectTask blockedTask;
    private ProjectTask overdueTask;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("student@test.com");
        testUser.setUsername("teststudent");
        testUser.setRole(Role.STUDENT);

        testProfile = new StudentProfile();
        testProfile.setId(2L);
        testProfile.setUser(testUser);
        testProfile.setTeamSize(1);
        testProfile.setAvailableTimeWeeks(10); // 10 weeks project duration (not hrs/wk)

        testProject = new Project();
        testProject.setId(10L);
        testProject.setTitle("AI Acoustic Anomaly Detection");
        testProject.setIsCatalog(true);
        testProject.setMinTeamSize(2); // Requires 2, student is solo
        testProject.setComplexityLevel("ADVANCED");
        testProject.setQualityScore(70.0);

        delayedMilestone = new ProjectMilestone();
        delayedMilestone.setId(100L);
        delayedMilestone.setProject(testProject);
        delayedMilestone.setStudentProfile(testProfile);
        delayedMilestone.setTitle("Data Ingestion Pipeline");
        delayedMilestone.setDueDate(LocalDate.now().minusDays(2)); // Overdue / delayed!
        delayedMilestone.setStatus(MilestoneStatus.DELAYED);
        delayedMilestone.setCompletionPercentage(30.0);

        blockedTask = new ProjectTask();
        blockedTask.setId(201L);
        blockedTask.setMilestone(delayedMilestone);
        blockedTask.setProject(testProject);
        blockedTask.setStudentProfile(testProfile);
        blockedTask.setTitle("Hardware Sensor Calibration");
        blockedTask.setStatus(TaskStatus.BLOCKED);
        blockedTask.setIsBlocked(true);
        blockedTask.setBlockerReason("Missing physical accelerometer kit");
        blockedTask.setEstimatedHours(20.0);
        blockedTask.setActualHours(35.0); // Overrun!

        overdueTask = new ProjectTask();
        overdueTask.setId(202L);
        overdueTask.setMilestone(delayedMilestone);
        overdueTask.setProject(testProject);
        overdueTask.setStudentProfile(testProfile);
        overdueTask.setTitle("FFT Preprocessing Module");
        overdueTask.setStatus(TaskStatus.IN_PROGRESS);
        overdueTask.setDueDate(LocalDate.now().minusDays(1)); // Overdue!
        overdueTask.setEstimatedHours(15.0);
        overdueTask.setActualHours(5.0);
    }

    @Test
    void testAssessProjectRisk_HighRiskDetectedWithConcreteReasons() {
        when(executionService.getUser("student@test.com")).thenReturn(testUser);
        when(executionService.resolveStudentProfile(testUser)).thenReturn(testProfile);
        when(executionService.getAuthorizedProject(10L, testProfile, testUser)).thenReturn(testProject);

        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(10L, 2L)).thenReturn(List.of(delayedMilestone));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(10L, 2L)).thenReturn(List.of(blockedTask, overdueTask));

        // High skill gap and low tech familiarity
        when(mlDatasetService.calculateSkillGap(testProfile, testProject)).thenReturn(16.5);
        when(mlDatasetService.calculateStudentSkillLevel(testProfile)).thenReturn(2.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(testProfile, testProject)).thenReturn(1.8);
        when(mlDatasetService.calculateNumberOfRequirements(testProject)).thenReturn(8);
        when(mlDatasetService.calculateNumberOfFeatures(testProject)).thenReturn(6);

        // ML Service reports NO_MODEL
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false, "status", "NO_MODEL"));

        when(assessmentRepository.save(any(ProjectRiskAssessment.class))).thenAnswer(i -> {
            ProjectRiskAssessment a = i.getArgument(0);
            a.setId(50L);
            return a;
        });
        when(riskRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        when(earlyWarningRepository.findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(eq(10L), eq(2L), anyString())).thenReturn(Optional.empty());
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> {
            EarlyWarning w = i.getArgument(0);
            w.setId(60L);
            return w;
        });
        when(mitigationActionRepository.findByProjectIdAndStudentProfileIdAndStatus(10L, 2L, MitigationStatus.OPEN)).thenReturn(Collections.emptyList());
        when(mitigationActionRepository.save(any(RiskMitigationAction.class))).thenAnswer(i -> {
            RiskMitigationAction m = i.getArgument(0);
            m.setId(70L);
            return m;
        });

        RiskAssessmentResponse response = riskAnalysisService.assessProjectRisk("student@test.com", 10L);

        assertNotNull(response);
        assertEquals(10L, response.getProjectId());
        assertTrue(response.getOverallRiskScore() >= 50.0, "Overall score should be high given delayed milestones, blockers, and skill gaps");
        assertTrue(response.getRiskLevel() == RiskSeverity.HIGH || response.getRiskLevel() == RiskSeverity.CRITICAL);
        assertEquals("RULE_BASED", response.getAssessmentType(), "Should preserve Phase 10 honest rule-based label");
        assertNull(response.getMlModelVersion());

        // Check that identified risks include Schedule, Technical, Resource, Quality
        assertFalse(response.getIdentifiedRisks().isEmpty());
        assertTrue(response.getIdentifiedRisks().stream().anyMatch(r -> r.getCategory() == RiskCategory.SCHEDULE));
        assertTrue(response.getIdentifiedRisks().stream().anyMatch(r -> r.getCategory() == RiskCategory.TECHNICAL));
        assertTrue(response.getIdentifiedRisks().stream().anyMatch(r -> r.getCategory() == RiskCategory.RESOURCE));

        // Check Early Warnings generated
        assertFalse(response.getActiveWarnings().isEmpty());
        assertTrue(response.getActiveWarnings().stream().anyMatch(w -> w.getTitle().contains("Blocker")));
        assertTrue(response.getActiveWarnings().stream().anyMatch(w -> w.getTitle().contains("Competency")));

        // Check Recommended Mitigations generated
        assertFalse(response.getRecommendedMitigations().isEmpty());
    }

    @Test
    void testAcknowledgeAndResolveEarlyWarning() {
        EarlyWarning warning = new EarlyWarning();
        warning.setId(88L);
        warning.setProject(testProject);
        warning.setStudentProfile(testProfile);
        warning.setIsAcknowledged(false);
        warning.setIsResolved(false);

        when(executionService.getUser("student@test.com")).thenReturn(testUser);
        when(executionService.resolveStudentProfile(testUser)).thenReturn(testProfile);
        when(earlyWarningRepository.findById(88L)).thenReturn(Optional.of(warning));
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> i.getArgument(0));

        EarlyWarningResponse ackResponse = riskAnalysisService.acknowledgeEarlyWarning("student@test.com", 88L);
        assertTrue(ackResponse.getIsAcknowledged());
        assertFalse(ackResponse.getIsResolved());

        EarlyWarningResponse resolveResponse = riskAnalysisService.resolveEarlyWarning("student@test.com", 88L);
        assertTrue(resolveResponse.getIsResolved());
        assertNotNull(resolveResponse.getResolvedAt());
    }

    @Test
    void testAdminRiskOverview_AggregatesAccurately() {
        User adminUser = new User();
        adminUser.setId(99L);
        adminUser.setEmail("admin@test.com");
        adminUser.setRole(Role.ADMIN);

        when(executionService.getUser("admin@test.com")).thenReturn(adminUser);
        when(projectRepository.count()).thenReturn(5L);
        when(riskRepository.countByProjectIdAndStatus(null, RiskStatus.ACTIVE)).thenReturn(12L);
        when(earlyWarningRepository.countByIsResolvedFalseAndSeverity(RiskSeverity.CRITICAL)).thenReturn(3L);
        when(milestoneRepository.countByProjectIdAndStatus(null, MilestoneStatus.DELAYED)).thenReturn(4L);

        when(riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.LOW)).thenReturn(2L);
        when(riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.MEDIUM)).thenReturn(4L);
        when(riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.HIGH)).thenReturn(4L);
        when(riskRepository.countByStatusAndSeverity(RiskStatus.ACTIVE, RiskSeverity.CRITICAL)).thenReturn(2L);

        when(riskRepository.countActiveRisksByCategory()).thenReturn(List.<Object[]>of(
                new Object[]{"SCHEDULE", 5L},
                new Object[]{"TECHNICAL", 4L},
                new Object[]{"RESOURCE", 3L}
        ));

        when(assessmentRepository.findAll()).thenReturn(Collections.emptyList());

        AdminRiskOverviewResponse overview = riskAnalysisService.getAdminRiskOverview("admin@test.com");

        assertNotNull(overview);
        assertEquals(5L, overview.getTotalProjectsTracked());
        assertEquals(12L, overview.getTotalActiveRisks());
        assertEquals(3L, overview.getTotalCriticalWarnings());
        assertEquals(4L, overview.getTotalDelayedMilestones());
        assertEquals(2L, overview.getRisksBySeverity().get("LOW"));
        assertEquals(5L, overview.getRisksByCategory().get("SCHEDULE"));
    }

    @Test
    void testAssessProjectRisk_UsesCommittedWeeklyHoursNotAvailableTimeWeeks() {
        // Student has generous 40-week project timeline, but only 4 hrs/wk committed for the project
        testProfile.setAvailableTimeWeeks(40);
        testProfile.setTeamSize(2);
        ProjectTask heavyTask = new ProjectTask();
        heavyTask.setId(301L);
        heavyTask.setMilestone(delayedMilestone);
        heavyTask.setProject(testProject);
        heavyTask.setStudentProfile(testProfile);
        heavyTask.setTitle("Core Engine Build");
        heavyTask.setStatus(TaskStatus.IN_PROGRESS);
        heavyTask.setEstimatedHours(80.0);
        heavyTask.setActualHours(0.0);

        when(executionService.getUser("student@test.com")).thenReturn(testUser);
        when(executionService.resolveStudentProfile(testUser)).thenReturn(testProfile);
        when(executionService.getAuthorizedProject(10L, testProfile, testUser)).thenReturn(testProject);
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(10L, 2L))
                .thenReturn(Collections.emptyList());
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(10L, 2L))
                .thenReturn(List.of(heavyTask));
        when(mlDatasetService.findCommittedHoursPerWeek(2L, 10L)).thenReturn(4.0);
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false));
        when(assessmentRepository.save(any(ProjectRiskAssessment.class))).thenAnswer(i -> i.getArgument(0));
        when(riskRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        when(earlyWarningRepository.save(any(EarlyWarning.class))).thenAnswer(i -> i.getArgument(0));

        RiskAssessmentResponse response = riskAnalysisService.assessProjectRisk("student@test.com", 10L);

        assertTrue(response.getIdentifiedRisks().stream()
                .anyMatch(r -> "Weekly Capacity Deficit".equals(r.getTitle())
                        && r.getDetectionReason().contains("4.0 hrs/wk")),
                "Capacity check must use committed 4.0 hrs/wk rather than 40 availableTimeWeeks");
    }
}
