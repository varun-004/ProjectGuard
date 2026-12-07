package com.projectguard.service;

import com.projectguard.dto.mldataset.MlDatasetRecordDto;
import com.projectguard.dto.mlmodel.MlModelStatusDto;
import com.projectguard.dto.mlmodel.MlPredictionRequestDto;
import com.projectguard.dto.mlmodel.MlPredictionResponseDto;
import com.projectguard.dto.mlmodel.MlTrainingStatusDto;
import com.projectguard.dto.mlmodel.ProfileFeasibilityPredictionResponseDto;
import com.projectguard.entity.EngineeringBranch;
import com.projectguard.entity.Project;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.User;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.StudentProfileRepository;
import com.projectguard.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MlModelServiceTest {

    @Mock
    private MlServiceClient mlServiceClient;

    @Mock
    private MlDatasetService mlDatasetService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentProfileRepository studentProfileRepository;

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private MlModelService mlModelService;

    private MlPredictionRequestDto sampleRequest;

    @BeforeEach
    void setUp() {
        sampleRequest = new MlPredictionRequestDto();
        sampleRequest.setStudentSkillLevel(3.0);
        sampleRequest.setSkillGap(5.0);
        sampleRequest.setProjectComplexity("MEDIUM");
        sampleRequest.setTeamSize(2);
        sampleRequest.setAvailableHoursPerWeek(20.0);
        sampleRequest.setTechnologyFamiliarity(3.0);
        sampleRequest.setNumberOfRequirements(4);
        sampleRequest.setNumberOfFeatures(3);
        sampleRequest.setPreviousExperience(1.0);
        sampleRequest.setEstimatedEffort(120.0);
    }

    @Test
    void testGetModelStatus_MapsCorrectly() {
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of(
                "model_available", true,
                "active_version", "v1",
                "algorithm", "GradientBoosting",
                "message", "Active model ready.",
                "all_versions", List.of("v1")
        ));

        MlModelStatusDto status = mlModelService.getModelStatus();

        assertTrue(status.isModelAvailable());
        assertEquals("v1", status.getActiveVersion());
        assertEquals("GradientBoosting", status.getAlgorithm());
        assertEquals(List.of("v1"), status.getAllVersions());
    }

    @Test
    void testTriggerTraining_ChecksDatabaseAndDelegatesToClient() {
        when(mlDatasetService.getTrainingReadyRecords()).thenReturn(Collections.emptyList());
        when(mlServiceClient.triggerModelTraining(anyList(), anyDouble(), any(), any())).thenReturn(Map.of(
                "status", "TRAINING_BLOCKED",
                "message", "Training blocked: Insufficient records: 0 available, 50 required.",
                "available_records", 0,
                "required_records", 50,
                "records_needed", 50
        ));

        MlTrainingStatusDto result = mlModelService.triggerTraining();

        verify(mlDatasetService, times(1)).prepareAndValidateDataset();
        verify(mlDatasetService, times(1)).getTrainingReadyRecords();
        verify(mlServiceClient, times(1)).triggerModelTraining(eq(Collections.emptyList()), eq(0.20), any(), any());

        assertEquals("TRAINING_BLOCKED", result.getStatus());
        assertEquals(0, result.getAvailableRecords());
        assertEquals(50, result.getRequiredRecords());
    }

    @Test
    void testPredict_MapsResponse() {
        when(mlServiceClient.predict(any(MlPredictionRequestDto.class))).thenReturn(Map.of(
                "status", "SUCCESS",
                "prediction", "FEASIBLE",
                "probability", 0.78,
                "model_version", "v1",
                "algorithm", "RandomForest",
                "risk_factors", List.of("Solo project"),
                "disclaimer", "Estimate only."
        ));

        MlPredictionResponseDto response = mlModelService.predict(sampleRequest);

        assertEquals("SUCCESS", response.getStatus());
        assertEquals("FEASIBLE", response.getPrediction());
        assertEquals(0.78, response.getProbability());
        assertEquals("v1", response.getModelVersion());
        assertEquals(List.of("Solo project"), response.getRiskFactors());
    }

    @Test
    void testPredictProjectFeasibilityForStudent_NeverUsesAvailableTimeWeeksAsWeeklyHours() {
        User user = new User();
        user.setId(1L);
        user.setEmail("student@test.com");
        user.setName("Student Test");

        EngineeringBranch branch = new EngineeringBranch();
        branch.setName("CSE");

        StudentProfile profile = new StudentProfile();
        profile.setId(2L);
        profile.setUser(user);
        profile.setBranch(branch);
        profile.setAvailableTimeWeeks(10); // Weeks duration, NOT weekly hours
        profile.setTeamSize(2);

        Project project = new Project();
        project.setId(3L);
        project.setTitle("Test Project");
        project.setComplexityLevel("MEDIUM");
        project.setEstimatedWeeks(12);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(mlDatasetService.calculateStudentSkillLevel(profile)).thenReturn(3.0);
        when(mlDatasetService.calculateSkillGap(profile, project)).thenReturn(4.0);
        when(mlDatasetService.calculateTechnologyFamiliarity(profile, project)).thenReturn(3.2);
        when(mlDatasetService.calculateNumberOfRequirements(project)).thenReturn(5);
        when(mlDatasetService.calculateNumberOfFeatures(project)).thenReturn(4);
        when(mlDatasetService.extractPreviousExperience(profile)).thenReturn(1.0);
        when(mlDatasetService.calculateEstimatedEffort(project, 25.0)).thenReturn(300.0);
        when(mlServiceClient.predict(any(MlPredictionRequestDto.class))).thenReturn(Map.of("status", "NO_MODEL"));

        // Case 1: Complete inputs with committed weekly hours -> uses 25.0, not 10
        when(mlDatasetService.findCommittedHoursPerWeek(2L, 3L)).thenReturn(25.0);
        ProfileFeasibilityPredictionResponseDto withHours =
                mlModelService.predictProjectFeasibilityForStudent("student@test.com", 3L);
        assertEquals(25.0, withHours.getFeatureSnapshot().get("available_hours_per_week"));
        assertTrue(withHours.getMissingFeatures().isEmpty());

        // Case 2: Missing committed weekly hours -> stays null, never copies availableTimeWeeks=10 or 15.0; never calls predict
        when(mlDatasetService.findCommittedHoursPerWeek(2L, 3L)).thenReturn(null);
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of("model_available", false));
        ProfileFeasibilityPredictionResponseDto withoutHours =
                mlModelService.predictProjectFeasibilityForStudent("student@test.com", 3L);
        assertNull(withoutHours.getFeatureSnapshot().get("available_hours_per_week"));
        assertEquals("MODEL_TRAINING_PENDING", withoutHours.getStatus());
        assertTrue(withoutHours.getMissingFeatures().contains("available_hours_per_week"));
        verify(mlServiceClient, times(1)).predict(any(MlPredictionRequestDto.class));
    }

    @Test
    void testPredictProjectFeasibilityForStudent_RemovesSilentDefaultsAndReturnsInsufficientDataWhenModelActive() {
        User user = new User();
        user.setId(11L);
        user.setEmail("sparse@test.com");
        user.setName("Sparse Student");

        StudentProfile profile = new StudentProfile();
        profile.setId(22L);
        profile.setUser(user);
        profile.setTeamSize(null); // Missing!

        Project project = new Project();
        project.setId(33L);
        project.setTitle("Unconfigured Project");
        project.setComplexityLevel(null); // Missing!

        when(userRepository.findByEmail("sparse@test.com")).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUserId(11L)).thenReturn(Optional.of(profile));
        when(projectRepository.findById(33L)).thenReturn(Optional.of(project));
        when(mlDatasetService.calculateStudentSkillLevel(profile)).thenReturn(null);
        when(mlDatasetService.calculateSkillGap(profile, project)).thenReturn(null);
        when(mlDatasetService.findCommittedHoursPerWeek(22L, 33L)).thenReturn(null);
        when(mlDatasetService.calculateTechnologyFamiliarity(profile, project)).thenReturn(null);
        when(mlDatasetService.calculateNumberOfRequirements(project)).thenReturn(null);
        when(mlDatasetService.calculateNumberOfFeatures(project)).thenReturn(null);
        when(mlDatasetService.extractPreviousExperience(profile)).thenReturn(null);
        when(mlDatasetService.calculateEstimatedEffort(project, null)).thenReturn(null);
        when(mlServiceClient.getModelStatus()).thenReturn(Map.of(
                "model_available", true,
                "active_version", "v1",
                "algorithm", "RandomForest"
        ));

        ProfileFeasibilityPredictionResponseDto dto =
                mlModelService.predictProjectFeasibilityForStudent("sparse@test.com", 33L);

        assertEquals("INSUFFICIENT_PROFILE_DATA", dto.getStatus());
        assertNull(dto.getPrediction());
        assertNull(dto.getProbability());
        assertNull(dto.getFeatureSnapshot().get("student_skill_level"));
        assertNull(dto.getFeatureSnapshot().get("skill_gap"));
        assertNull(dto.getFeatureSnapshot().get("project_complexity"));
        assertNull(dto.getFeatureSnapshot().get("team_size"));
        assertNull(dto.getFeatureSnapshot().get("available_hours_per_week"));
        assertNull(dto.getFeatureSnapshot().get("technology_familiarity"));
        assertNull(dto.getFeatureSnapshot().get("number_of_requirements"));
        assertNull(dto.getFeatureSnapshot().get("number_of_features"));
        assertNull(dto.getFeatureSnapshot().get("previous_experience"));
        assertNull(dto.getFeatureSnapshot().get("estimated_effort"));
        assertEquals(10, dto.getMissingFeatures().size());
        verify(mlServiceClient, never()).predict(any());
    }
}

