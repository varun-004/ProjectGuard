package com.projectguard.controller;

import com.projectguard.dto.risk.*;
import com.projectguard.service.ProjectExecutionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProjectExecutionController {

    private final ProjectExecutionService executionService;

    public ProjectExecutionController(ProjectExecutionService executionService) {
        this.executionService = executionService;
    }

    // ─── Milestones ────────────────────────────────────────────────────────────

    @PostMapping("/projects/{projectId}/milestones")
    public ResponseEntity<MilestoneResponse> createMilestone(
            @PathVariable Long projectId,
            @Valid @RequestBody MilestoneRequest request,
            Authentication authentication) {
        MilestoneResponse response = executionService.createMilestone(authentication.getName(), projectId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/projects/{projectId}/milestones")
    public ResponseEntity<List<MilestoneResponse>> getProjectMilestones(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getProjectMilestones(authentication.getName(), projectId));
    }

    @PutMapping("/milestones/{milestoneId}")
    public ResponseEntity<MilestoneResponse> updateMilestone(
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.updateMilestone(authentication.getName(), milestoneId, request));
    }

    @DeleteMapping("/milestones/{milestoneId}")
    public ResponseEntity<Void> deleteMilestone(
            @PathVariable Long milestoneId,
            Authentication authentication) {
        executionService.deleteMilestone(authentication.getName(), milestoneId);
        return ResponseEntity.noContent().build();
    }

    // ─── Tasks ─────────────────────────────────────────────────────────────────

    @PostMapping("/milestones/{milestoneId}/tasks")
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long milestoneId,
            @Valid @RequestBody TaskRequest request,
            Authentication authentication) {
        TaskResponse response = executionService.createTask(authentication.getName(), milestoneId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/milestones/{milestoneId}/tasks")
    public ResponseEntity<List<TaskResponse>> getMilestoneTasks(
            @PathVariable Long milestoneId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getMilestoneTasks(authentication.getName(), milestoneId));
    }

    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<List<TaskResponse>> getProjectTasks(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getProjectTasks(authentication.getName(), projectId));
    }

    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.updateTask(authentication.getName(), taskId, request));
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long taskId,
            Authentication authentication) {
        executionService.deleteTask(authentication.getName(), taskId);
        return ResponseEntity.noContent().build();
    }

    // ─── Effort Logs ───────────────────────────────────────────────────────────

    @PostMapping("/tasks/{taskId}/effort-logs")
    public ResponseEntity<TaskEffortLogResponse> logEffort(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskEffortLogRequest request,
            Authentication authentication) {
        TaskEffortLogResponse response = executionService.logEffort(authentication.getName(), taskId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/tasks/{taskId}/effort-logs")
    public ResponseEntity<List<TaskEffortLogResponse>> getTaskEffortLogs(
            @PathVariable Long taskId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getTaskEffortLogs(authentication.getName(), taskId));
    }

    // ─── Progress & Timeline ───────────────────────────────────────────────────

    @GetMapping("/projects/{projectId}/progress")
    public ResponseEntity<ProjectProgressResponse> getProjectProgress(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getProjectProgress(authentication.getName(), projectId));
    }

    @GetMapping("/projects/{projectId}/timeline")
    public ResponseEntity<List<TimelineItemResponse>> getProjectTimeline(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(executionService.getProjectTimeline(authentication.getName(), projectId));
    }
}

