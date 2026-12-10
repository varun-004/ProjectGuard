package com.projectguard.service;

import com.projectguard.dto.mldataset.*;
import com.projectguard.dto.mlmodel.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
public class Phase12OutcomeAndPredictionTest {

    @Mock private MlDatasetRepository mlDatasetRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;
    @Mock private AssessmentResultRepository assessmentResultRepository;
    @Mock private ProjectMilestoneRepository milestoneRepository;
    @Mock private TaskEffortLogRepository effortLogRepository;
    @Mock private MlServiceClient mlServiceClient;

    @InjectMocks
    private MlDatasetService mlDatasetService;

    private User studentUserA;
    private User studentUserB;
    private User adminUser;
    private StudentProfile profileA;
    private StudentProfile profileB;
    private Project project1;
    private MlDataset datasetRecord;

    @BeforeEach
    void setUp() {
        studentUserA = new User();
        studentUserA.setId(101L);
        studentUserA.setUsername("studentA");
        studentUserA.setEmail("studentA@test.com");
        studentUserA.setRole(Role.STUDENT);

        studentUserB = new User();
        studentUserB.setId(102L);
        studentUserB.setUsername("studentB");
        studentUserB.setEmail("studentB@test.com");
        studentUserB.setRole(Role.STUDENT);

        adminUser = new User();
        adminUser.setId(999L);
        adminUser.setUsername("admin");
        adminUser.setEmail("admin@test.com");
        adminUser.setRole(Role.ADMIN);

        profileA = new StudentProfile();
        profileA.setId(201L);
        profileA.setUser(studentUserA);
        profileA.setTeamSize(2);
        profileA.setAvailableTimeWeeks(20);

        profileB = new StudentProfile();
        profileB.setId(202L);
        profileB.setUser(studentUserB);
        profileB.setTeamSize(1);
        profileB.setAvailableTimeWeeks(10);

        project1 = new Project();
        project1.setId(301L);
        project1.setTitle("IoT Automated Irrigation");
        project1.setComplexityLevel("INTERMEDIATE");
        project1.setStudentProfile(profileA);

        datasetRecord = new MlDataset();
        datasetRecord.setId(501L);
        datasetRecord.setStudentProfile(profileA);
        datasetRecord.setProject(project1);
        datasetRecord.setStudentSkillLevel(2.8);
        datasetRecord.setSkillGap(4.5);
        datasetRecord.setProjectComplexity(ProjectComplexity.MEDIUM);
        datasetRecord.setTeamSize(2);
        datasetRecord.setAvailableHoursPerWeek(20.0);
        datasetRecord.setTechnologyFamiliarity(3.0);
        datasetRecord.setNumberOfRequirements(6);
        datasetRecord.setNumberOfFeatures(5);
        datasetRecord.setPreviousExperience(1.0);
        datasetRecord.setEstimatedEffort(150.0);
        datasetRecord.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);
        datasetRecord.setValidationStatus(MlValidationStatus.PENDING);
    }

    @Test
    @DisplayName("Student submits project outcome: captures execution evidence and preserves baseline features")
    void testStudentSubmitProjectOutcome_Success() {
        when(userRepository.findByEmail("studentA@test.com")).thenReturn(Optional.of(studentUserA));
        when(studentProfileRepository.findByUserId(101L)).thenReturn(Optional.of(profileA));
        when(projectRepository.findById(301L)).thenReturn(Optional.of(project1));
        when(mlDatasetRepository.findByStudentProfileIdAndProjectId(201L, 301L)).thenReturn(Optional.of(datasetRecord));
        when(mlDatasetRepository.save(any(MlDataset.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectOutcomeSubmissionRequest req = new ProjectOutcomeSubmissionRequest();
        req.setProjectId(301L);
        req.setActualCompletionDate(LocalDate.now());
        req.setActualEffortHours(160.0);
        req.setRequirementsAchieved(5);
        req.setFeaturesCompleted(4);
        req.setTimelineVarianceDays(5);
        req.setFinalCompletionStatus("COMPLETED");
        req.setEvidence("Full functional demo recorded, all integration tests passing with 95% coverage.");
        req.setTechnicalDifficulties("Minor Bluetooth pairing latencies resolved via retry queue.");

        MlDatasetRecordDto result = mlDatasetService.submitProjectOutcome("studentA@test.com", req);

        assertNotNull(result);
        assertEquals("SUBMITTED_FOR_VERIFICATION", result.getValidationStatus());
        assertEquals(160.0, result.getActualEffortHours());
        assertEquals(5, result.getRequirementsAchieved());
        assertEquals(4, result.getFeaturesCompleted());
        // Verify baseline snapshot features were NOT overwritten
        assertEquals(2.8, result.getStudentSkillLevel());
        assertEquals(4.5, result.getSkillGap());
        assertEquals(150.0, result.getEstimatedEffort());
    }

    @Test
    @DisplayName("Outcome submission for non-existent project throws ResourceNotFoundException")
    void testStudentSubmitProjectOutcome_ProjectNotFound() {
        when(userRepository.findByEmail("studentA@test.com")).thenReturn(Optional.of(studentUserA));
        when(studentProfileRepository.findByUserId(101L)).thenReturn(Optional.of(profileA));
        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        ProjectOutcomeSubmissionRequest req = new ProjectOutcomeSubmissionRequest();
        req.setProjectId(999L);
        req.setEvidence("Valid evidence description exceeding min length.");

        assertThrows(Exception.class, () ->
                mlDatasetService.submitProjectOutcome("studentA@test.com", req));
    }

    @Test
    @DisplayName("Admin verifies outcome as FEASIBLE: transitions to VALIDATED with audit trail")
    void testAdminVerifyProjectOutcome_FeasibleSuccess() {
        datasetRecord.setValidationStatus(MlValidationStatus.SUBMITTED_FOR_VERIFICATION);
        datasetRecord.setLabelEvidence("Working hardware demo presented to faculty panel.");
        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));
        when(mlDatasetRepository.save(any(MlDataset.class))).thenAnswer(inv -> inv.getArgument(0));

        OutcomeVerificationRequest req = new OutcomeVerificationRequest();
        req.setApproved(true);
        req.setOutcome("FEASIBLE");
        req.setLabelEvidence("Faculty panel confirmed all functional deliverables.");
        req.setVerificationNotes("All milestone deliverables verified.");

        MlDatasetRecordDto result = mlDatasetService.verifyProjectOutcome(501L, req, adminUser);

        assertNotNull(result);
        assertEquals("VALIDATED", result.getValidationStatus());
        assertEquals("FEASIBLE", result.getActualOutcome());
        assertEquals("admin", result.getVerifiedByUsername());
        assertNotNull(result.getVerifiedAt());
    }

    @Test
    @DisplayName("Conflict of interest: Student cannot self-verify even if possessing ADMIN role")
    void testAdminVerifyProjectOutcome_SelfVerificationRejected() {
        // Suppose studentUserA somehow acquires ADMIN role
        studentUserA.setRole(Role.ADMIN);
        datasetRecord.setValidationStatus(MlValidationStatus.SUBMITTED_FOR_VERIFICATION);
        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));

        OutcomeVerificationRequest req = new OutcomeVerificationRequest();
        req.setApproved(true);
        req.setOutcome("FEASIBLE");
        req.setLabelEvidence("Self verification attempt with valid text.");

        assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(501L, req, studentUserA));
    }

    @Test
    @DisplayName("Non-admin role cannot verify outcomes")
    void testAdminVerifyProjectOutcome_NonAdminRejected() {
        OutcomeVerificationRequest req = new OutcomeVerificationRequest();
        req.setApproved(true);
        req.setOutcome("FEASIBLE");
        req.setLabelEvidence("Valid verification evidence string.");

        assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(501L, req, studentUserB));
    }

    @Test
    @DisplayName("Rejection requires a descriptive rejection reason")
    void testAdminVerifyProjectOutcome_RejectionRequiresReason() {
        datasetRecord.setValidationStatus(MlValidationStatus.SUBMITTED_FOR_VERIFICATION);
        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));

        OutcomeVerificationRequest req = new OutcomeVerificationRequest();
        req.setApproved(false);
        req.setRejectionReason(null); // Missing reason

        assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(501L, req, adminUser));
    }

    @Test
    @DisplayName("Objective evaluation assistance computes realistic criteria checklist")
    void testOutcomeEvaluationAssistance_Calculations() {
        datasetRecord.setNumberOfRequirements(10);
        datasetRecord.setNumberOfFeatures(8);
        datasetRecord.setEstimatedEffort(100.0);
        datasetRecord.setRequirementsAchieved(8);
        datasetRecord.setFeaturesCompleted(7);
        datasetRecord.setActualEffortHours(120.0);
        datasetRecord.setTimelineVarianceDays(7);
        datasetRecord.setFinalCompletionStatus("COMPLETED");
        datasetRecord.setLabelEvidence("GitHub repository tagged v1.0 with CI passing.");

        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));

        OutcomeEvaluationCriteriaDto assistance = mlDatasetService.getOutcomeEvaluationAssistance(501L);

        assertNotNull(assistance);
        assertEquals(80.0, assistance.getRequirementsCompletionRate());
        assertEquals(87.5, assistance.getFeaturesCompletionRate());
        assertEquals(1.2, assistance.getEffortVarianceRatio());
        assertEquals("FEASIBLE", assistance.getSuggestedOutcome());
        assertNotNull(assistance.getCriteriaChecklist());
        assertEquals(5, assistance.getCriteriaChecklist().size());
    }

    @Test
    @DisplayName("Dataset quality governance enforces 50-record training readiness gate")
    void testDatasetQualityGovernance_TrainingGateBlockedWhenUnder50() {
        List<MlDataset> mockList = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            MlDataset d = new MlDataset();
            d.setId((long) (i + 1));
            d.setValidationStatus(MlValidationStatus.PENDING);
            d.setOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME);
            mockList.add(d);
        }
        MlDataset val1 = new MlDataset();
        val1.setId(11L);
        val1.setValidationStatus(MlValidationStatus.VALIDATED);
        val1.setOutcomeStatus(MlOutcomeStatus.FEASIBLE);
        val1.setActualOutcome("FEASIBLE");
        mockList.add(val1);

        MlDataset val2 = new MlDataset();
        val2.setId(12L);
        val2.setValidationStatus(MlValidationStatus.VALIDATED);
        val2.setOutcomeStatus(MlOutcomeStatus.FEASIBLE);
        val2.setActualOutcome("FEASIBLE");
        mockList.add(val2);

        when(mlDatasetRepository.findAll()).thenReturn(mockList);

        DatasetQualityGovernanceDto gov = mlDatasetService.getDatasetQualityGovernance();

        assertNotNull(gov);
        assertEquals(12L, gov.getTotalRecords());
        assertEquals(2L, gov.getValidatedRecords());
        assertFalse(gov.isTrainingEligible());
        assertEquals(48, gov.getRecordsNeededForTraining());
        assertTrue(gov.getMissingReadinessRequirements().stream()
                .anyMatch(r -> r.contains("Insufficient authentic verified records")));
    }

    @Test
    @DisplayName("Incomplete baseline snapshots cannot be approved into VALIDATED or assigned an outcome")
    void testVerifyProjectOutcome_BlocksApprovingIncompleteRecord() {
        datasetRecord.setEstimatedEffort(null); // Incomplete feature snapshot!
        datasetRecord.setValidationStatus(MlValidationStatus.INCOMPLETE);
        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));

        OutcomeVerificationRequest req = new OutcomeVerificationRequest();
        req.setApproved(true);
        req.setOutcome("FEASIBLE");
        req.setLabelEvidence("Valid verification evidence description.");

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                mlDatasetService.verifyProjectOutcome(501L, req, adminUser));
        assertTrue(ex.getMessage().contains("incomplete"));
        assertNull(datasetRecord.getActualOutcome());
    }

    @Test
    @DisplayName("Evaluation assistance does not auto-pass null timeline, missing effort, partial delivery, or low features")
    void testOutcomeEvaluationAssistance_RejectsMissingTimelineEffortAndLowFeatures() {
        datasetRecord.setNumberOfRequirements(10);
        datasetRecord.setNumberOfFeatures(10);
        datasetRecord.setRequirementsAchieved(9);
        datasetRecord.setFeaturesCompleted(2); // Low feature completion (20%)
        datasetRecord.setEstimatedEffort(100.0);
        datasetRecord.setActualEffortHours(null); // Missing!
        datasetRecord.setTimelineVarianceDays(null); // Missing!
        datasetRecord.setFinalCompletionStatus("PARTIALLY_COMPLETED");
        datasetRecord.setLabelEvidence("Detailed evidence string here.");

        when(mlDatasetRepository.findById(501L)).thenReturn(Optional.of(datasetRecord));

        OutcomeEvaluationCriteriaDto assistance = mlDatasetService.getOutcomeEvaluationAssistance(501L);

        assertEquals(5, assistance.getCriteriaChecklist().size());
        assertEquals("NOT_FEASIBLE", assistance.getSuggestedOutcome());
        assertNull(assistance.getEffortVarianceRatio());
    }

    @Test
    @DisplayName("Invalid finalCompletionStatus values are rejected cleanly")
    void testSubmitProjectOutcome_RejectsInvalidCompletionStatus() {
        when(userRepository.findByEmail("studentA@test.com")).thenReturn(Optional.of(studentUserA));
        when(studentProfileRepository.findByUserId(101L)).thenReturn(Optional.of(profileA));
        when(projectRepository.findById(301L)).thenReturn(Optional.of(project1));

        ProjectOutcomeSubmissionRequest req = new ProjectOutcomeSubmissionRequest();
        req.setProjectId(301L);
        req.setFinalCompletionStatus("UNKNOWN_STATE");
        req.setEvidence("Valid evidence description exceeding min length.");

        assertThrows(BadRequestException.class, () ->
                mlDatasetService.submitProjectOutcome("studentA@test.com", req));
    }
}
