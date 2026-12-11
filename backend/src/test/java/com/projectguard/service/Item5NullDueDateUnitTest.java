package com.projectguard.service;

import com.projectguard.dto.risk.AdminRiskOverviewResponse;
import com.projectguard.dto.risk.ProjectProgressResponse;
import com.projectguard.entity.Project;
import com.projectguard.entity.ProjectMilestone;
import com.projectguard.entity.ProjectRiskAssessment;
import com.projectguard.entity.ProjectTask;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.MilestoneStatus;
import com.projectguard.entity.enums.RiskSeverity;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.repository.EarlyWarningRepository;
import com.projectguard.repository.ProjectMilestoneRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.ProjectRiskAssessmentRepository;
import com.projectguard.repository.ProjectRiskRepository;
import com.projectguard.repository.ProjectTaskRepository;
import com.projectguard.repository.RiskMitigationActionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Item5NullDueDateUnitTest {

    @Mock private ProjectRiskRepository riskRepository;
    @Mock private ProjectRiskAssessmentRepository assessmentRepository;
    @Mock private EarlyWarningRepository earlyWarningRepository;
    @Mock private RiskMitigationActionRepository mitigationActionRepository;
    @Mock private ProjectMilestoneRepository milestoneRepository;
    @Mock private ProjectTaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectExecutionService executionService;
    @Mock private MlDatasetService mlDatasetService;
    @Mock private MlModelService mlModelService;

    @InjectMocks
    private ProjectRiskAnalysisService riskAnalysisService;

    @Mock private com.projectguard.repository.UserRepository userRepository;
    @Mock private com.projectguard.repository.StudentProfileRepository studentProfileRepository;
    @Mock private com.projectguard.repository.TaskEffortLogRepository effortLogRepository;
    @Mock private com.projectguard.repository.ProjectTeamRepository projectTeamRepository;
    @Mock private com.projectguard.repository.TeamMemberRepository teamMemberRepository;

    @InjectMocks
    private ProjectExecutionService executionServiceReal;

    @Test
    void adminRiskOverviewHandlesNullMilestoneDueDateWithoutNpeAndReportsEmptyStateMessage() {
        User admin = new User();
        admin.setId(99L);
        admin.setUsername("admin");
        admin.setRole(Role.ADMIN);

        User student = new User();
        student.setId(10L);
        student.setUsername("test_student");
        student.setRole(Role.STUDENT);

        StudentProfile profile = new StudentProfile();
        profile.setId(20L);
        profile.setUser(student);

        Project project = new Project();
        project.setId(30L);
        project.setTitle("Test Null Due Milestone Project");

        ProjectMilestone nullDueMs = new ProjectMilestone();
        nullDueMs.setId(40L);
        nullDueMs.setProject(project);
        nullDueMs.setStudentProfile(profile);
        nullDueMs.setTitle("Unscheduled Milestone");
        nullDueMs.setStatus(MilestoneStatus.UPCOMING);
        nullDueMs.setDueDate(null);

        ProjectRiskAssessment assessment = new ProjectRiskAssessment();
        assessment.setProject(project);
        assessment.setStudentProfile(profile);
        assessment.setRiskLevel(RiskSeverity.HIGH);
        assessment.setOverallRiskScore(75.0);
        assessment.setAssessedAt(LocalDateTime.now());

        when(executionService.getUser("admin")).thenReturn(admin);
        when(projectRepository.count()).thenReturn(1L);
        when(riskRepository.countByProjectIdAndStatus(null, com.projectguard.entity.enums.RiskStatus.ACTIVE)).thenReturn(0L);
        when(earlyWarningRepository.countByIsResolvedFalseAndSeverity(RiskSeverity.CRITICAL)).thenReturn(0L);
        when(milestoneRepository.countByProjectIdAndStatus(null, MilestoneStatus.DELAYED)).thenReturn(0L);
        when(assessmentRepository.findAll()).thenReturn(List.of(assessment));
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(30L, 20L)).thenReturn(List.of(nullDueMs));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(30L, 20L)).thenReturn(Collections.emptyList());

        AdminRiskOverviewResponse res = riskAnalysisService.getAdminRiskOverview("admin");
        assertEquals(0, res.getHighRiskProjects().get(0).getDelayedMilestonesCount());
        assertEquals(1, res.getHighRiskProjects().get(0).getNoDueDateMilestonesCount());
        assertEquals(1L, res.getTotalNoDueDateMilestones());
    }

    @Test
    void adminRiskOverviewReturnsZeroCountsAndClearStatusMessageWhenEmpty() {
        User admin = new User();
        admin.setId(99L);
        admin.setUsername("admin");
        admin.setRole(Role.ADMIN);

        when(executionService.getUser("admin")).thenReturn(admin);
        when(projectRepository.count()).thenReturn(0L);
        when(assessmentRepository.findAll()).thenReturn(Collections.emptyList());

        AdminRiskOverviewResponse res = riskAnalysisService.getAdminRiskOverview("admin");
        assertEquals(0L, res.getTotalProjectsTracked());
        assertEquals(0L, res.getTotalActiveRisks());
        assertEquals(0L, res.getTotalDelayedMilestones());
        assertEquals(0L, res.getTotalOverdueTasks());
        assertNotNull(res.getStatusMessage());
        assertFalse(res.getStatusMessage().isBlank());
    }

    @Test
    void executionServiceProgressHandlesNullMilestoneAndTaskDueDatesWithExplicitStatus() {
        User student = new User();
        student.setId(1L);
        student.setUsername("test_student");
        student.setRole(Role.STUDENT);

        StudentProfile profile = new StudentProfile();
        profile.setId(2L);
        profile.setUser(student);

        Project project = new Project();
        project.setId(3L);
        project.setTitle("Test Null Dates");

        ProjectMilestone ms = new ProjectMilestone();
        ms.setId(4L);
        ms.setProject(project);
        ms.setStudentProfile(profile);
        ms.setTitle("No Due MS");
        ms.setStatus(MilestoneStatus.UPCOMING);
        ms.setDueDate(null);

        ProjectTask task = new ProjectTask();
        task.setId(5L);
        task.setMilestone(ms);
        task.setProject(project);
        task.setStudentProfile(profile);
        task.setTitle("No Due Task");
        task.setStatus(TaskStatus.NOT_STARTED);
        task.setDueDate(null);

        when(userRepository.findByUsername("test_student")).thenReturn(java.util.Optional.of(student));
        when(studentProfileRepository.findByUserId(1L)).thenReturn(java.util.Optional.of(profile));
        when(projectRepository.findById(3L)).thenReturn(java.util.Optional.of(project));
        when(milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(3L, 2L)).thenReturn(List.of(ms));
        when(taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(3L, 2L)).thenReturn(List.of(task));
        when(taskRepository.findByMilestoneIdOrderByDueDateAsc(4L)).thenReturn(List.of(task));

        ProjectProgressResponse progress = executionServiceReal.getProjectProgress("test_student", 3L);
        assertEquals(0, progress.getDelayedMilestones());
        assertEquals(0, progress.getOverdueTasks());
        assertEquals("no due date", progress.getMilestones().get(0).getDueDateStatus());

        List<com.projectguard.dto.risk.MilestoneResponse> milestonesWithTasks =
                executionServiceReal.getProjectMilestones("test_student", 3L);
        assertEquals("no due date", milestonesWithTasks.get(0).getTasks().get(0).getDueDateStatus());
    }
}

