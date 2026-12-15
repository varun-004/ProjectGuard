package com.projectguard.service;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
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
class ProjectExecutionServiceTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMilestoneRepository milestoneRepository;
    @Mock private ProjectTaskRepository taskRepository;
    @Mock private TaskEffortLogRepository effortLogRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentProjectRecommendationRepository recommendationRepository;
    @Mock private ProjectProgressSnapshotRepository snapshotRepository;

    @InjectMocks
    private ProjectExecutionService executionService;

    private User testUser;
    private StudentProfile testProfile;
    private Project testProject;
    private ProjectMilestone testMilestone;
    private ProjectTask testTask;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(10L);
        testUser.setEmail("student@example.com");
        testUser.setUsername("student1");
        testUser.setRole(Role.STUDENT);

        testProfile = new StudentProfile();
        testProfile.setId(20L);
        testProfile.setUser(testUser);
        testProfile.setTeamSize(2);
        testProfile.setAvailableTimeWeeks(15);

        testProject = new Project();
        testProject.setId(100L);
        testProject.setTitle("Machine Health Monitoring");
        testProject.setIsCatalog(true);
        testProject.setEstimatedWeeks(12);

        testMilestone = new ProjectMilestone();
        testMilestone.setId(200L);
        testMilestone.setProject(testProject);
        testMilestone.setStudentProfile(testProfile);
        testMilestone.setTitle("Phase 1: Ingestion");
        testMilestone.setDueDate(LocalDate.now().plusDays(10));
        testMilestone.setStatus(MilestoneStatus.UPCOMING);
        testMilestone.setOrderIndex(1);

        testTask = new ProjectTask();
        testTask.setId(300L);
        testTask.setMilestone(testMilestone);
        testTask.setProject(testProject);
        testTask.setStudentProfile(testProfile);
        testTask.setTitle("Setup Kafka broker");
        testTask.setStatus(TaskStatus.NOT_STARTED);
        testTask.setEstimatedHours(10.0);
        testTask.setActualHours(0.0);
    }

    @Test
    void testCreateMilestone_Success() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(testProject));
        when(milestoneRepository.save(any(ProjectMilestone.class))).thenAnswer(i -> {
            ProjectMilestone m = i.getArgument(0);
            m.setId(201L);
            return m;
        });

        MilestoneRequest request = new MilestoneRequest();
        request.setTitle("Architecture Prototype");
        request.setDueDate(LocalDate.now().plusDays(14));

        MilestoneResponse response = executionService.createMilestone("student@example.com", 100L, request);

        assertNotNull(response);
        assertEquals(201L, response.getId());
        assertEquals("Architecture Prototype", response.getTitle());
        verify(milestoneRepository).save(any(ProjectMilestone.class));
    }

    @Test
    void testCreateTask_RecalculatesMilestoneProgress() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));
        when(milestoneRepository.findById(200L)).thenReturn(Optional.of(testMilestone));
        when(taskRepository.save(any(ProjectTask.class))).thenAnswer(i -> {
            ProjectTask t = i.getArgument(0);
            t.setId(301L);
            return t;
        });
        when(taskRepository.findByMilestoneIdOrderByDueDateAsc(200L)).thenReturn(List.of(testTask));

        TaskRequest request = new TaskRequest();
        request.setTitle("Build API endpoints");
        request.setPriority(TaskPriority.HIGH);
        request.setEstimatedHours(8.0);

        TaskResponse response = executionService.createTask("student@example.com", 200L, request);

        assertNotNull(response);
        assertEquals("Build API endpoints", response.getTitle());
        verify(taskRepository).save(any(ProjectTask.class));
        verify(milestoneRepository).save(any(ProjectMilestone.class));
    }

    @Test
    void testLogEffort_UpdatesActualHoursAndStatus() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));
        when(taskRepository.findById(300L)).thenReturn(Optional.of(testTask));
        when(effortLogRepository.save(any(TaskEffortLog.class))).thenAnswer(i -> {
            TaskEffortLog l = i.getArgument(0);
            l.setId(400L);
            return l;
        });
        when(effortLogRepository.sumHoursSpentByTaskId(300L)).thenReturn(4.5);

        TaskEffortLogRequest req = new TaskEffortLogRequest();
        req.setHoursSpent(4.5);
        req.setLogDate(LocalDate.now());
        req.setDescription("Configured cluster connection");

        TaskEffortLogResponse response = executionService.logEffort("student@example.com", 300L, req);

        assertNotNull(response);
        assertEquals(4.5, response.getHoursSpent());
        assertEquals(TaskStatus.IN_PROGRESS, testTask.getStatus());
        assertEquals(4.5, testTask.getActualHours());
        verify(taskRepository).save(testTask);
    }

    @Test
    void testGetProjectProgress_CalculatesCorrectVariance() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(testProject));

        testTask.setEstimatedHours(20.0);
        testTask.setActualHours(25.0); // 5 hrs overrun

        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(100L, 20L)).thenReturn(List.of(testMilestone));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(100L, 20L)).thenReturn(List.of(testTask));

        ProjectProgressResponse progress = executionService.getProjectProgress("student@example.com", 100L);

        assertNotNull(progress);
        assertEquals(100L, progress.getProjectId());
        assertEquals(20.0, progress.getPlannedEffortHours());
        assertEquals(25.0, progress.getActualEffortHours());
        assertEquals(5.0, progress.getEffortVarianceHours());
        assertEquals(25.0, progress.getEffortVariancePercentage());
    }

    @Test
    void testOwnership_DeniedWhenNotOwner() {
        User anotherUser = new User();
        anotherUser.setId(99L);
        anotherUser.setRole(Role.STUDENT);

        StudentProfile anotherProfile = new StudentProfile();
        anotherProfile.setId(999L);

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));

        ProjectMilestone unauthorizedMilestone = new ProjectMilestone();
        unauthorizedMilestone.setId(500L);
        unauthorizedMilestone.setStudentProfile(anotherProfile);

        when(milestoneRepository.findById(500L)).thenReturn(Optional.of(unauthorizedMilestone));

        assertThrows(AccessDeniedException.class, () ->
                executionService.updateMilestone("student@example.com", 500L, new MilestoneRequest())
        );
    }

    @Test
    void testTaskTitleValidation_RejectsTitlesOver200Chars() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        String valid200 = "A".repeat(200);
        String over201 = "B".repeat(201);

        TaskRequest validReq = new TaskRequest();
        validReq.setTitle(valid200);
        assertTrue(validator.validate(validReq).isEmpty());

        TaskRequest invalidReq = new TaskRequest();
        invalidReq.setTitle(over201);
        assertFalse(validator.validate(invalidReq).isEmpty());

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(testUser));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.of(testProfile));
        when(milestoneRepository.findById(200L)).thenReturn(Optional.of(testMilestone));

        assertThrows(BadRequestException.class, () ->
                executionService.createTask("student@example.com", 200L, invalidReq)
        );

        when(taskRepository.findById(300L)).thenReturn(Optional.of(testTask));
        assertThrows(BadRequestException.class, () ->
                executionService.updateTask("student@example.com", 300L, invalidReq)
        );
    }
}

