package com.projectguard.controller;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.enums.MilestoneStatus;
import com.projectguard.entity.enums.TaskPriority;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.service.ProjectExecutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectExecutionControllerTest {

    @Mock private ProjectExecutionService executionService;
    @Mock private Authentication authentication;

    @InjectMocks
    private ProjectExecutionController controller;

    @BeforeEach
    void setUp() {
        when(authentication.getName()).thenReturn("student1@test.com");
    }

    @Test
    void testCreateMilestone_ReturnsCreated() {
        MilestoneResponse res = new MilestoneResponse();
        res.setId(10L);
        res.setTitle("Milestone 1");
        when(executionService.createMilestone(eq("student1@test.com"), eq(100L), any(MilestoneRequest.class))).thenReturn(res);

        MilestoneRequest req = new MilestoneRequest();
        req.setTitle("Milestone 1");
        req.setDueDate(LocalDate.now().plusDays(7));

        ResponseEntity<MilestoneResponse> response = controller.createMilestone(100L, req, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(10L, response.getBody().getId());
    }

    @Test
    void testGetProjectMilestones_ReturnsOk() {
        MilestoneResponse res = new MilestoneResponse();
        res.setId(10L);
        when(executionService.getProjectMilestones("student1@test.com", 100L)).thenReturn(List.of(res));

        ResponseEntity<List<MilestoneResponse>> response = controller.getProjectMilestones(100L, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    void testCreateTask_ReturnsCreated() {
        TaskResponse res = new TaskResponse();
        res.setId(20L);
        res.setTitle("Task 1");
        when(executionService.createTask(eq("student1@test.com"), eq(10L), any(TaskRequest.class))).thenReturn(res);

        TaskRequest req = new TaskRequest();
        req.setTitle("Task 1");

        ResponseEntity<TaskResponse> response = controller.createTask(10L, req, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(20L, response.getBody().getId());
    }

    @Test
    void testLogEffort_ReturnsCreated() {
        TaskEffortLogResponse res = new TaskEffortLogResponse();
        res.setId(30L);
        res.setHoursSpent(3.5);
        when(executionService.logEffort(eq("student1@test.com"), eq(20L), any(TaskEffortLogRequest.class))).thenReturn(res);

        TaskEffortLogRequest req = new TaskEffortLogRequest();
        req.setHoursSpent(3.5);
        req.setLogDate(LocalDate.now());

        ResponseEntity<TaskEffortLogResponse> response = controller.logEffort(20L, req, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(3.5, response.getBody().getHoursSpent());
    }

    @Test
    void testGetProjectProgress_ReturnsOk() {
        ProjectProgressResponse res = new ProjectProgressResponse();
        res.setProjectId(100L);
        res.setCompletionPercentage(45.0);
        when(executionService.getProjectProgress("student1@test.com", 100L)).thenReturn(res);

        ResponseEntity<ProjectProgressResponse> response = controller.getProjectProgress(100L, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(45.0, response.getBody().getCompletionPercentage());
    }
}

