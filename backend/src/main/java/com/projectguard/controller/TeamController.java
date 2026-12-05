package com.projectguard.controller;

import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.TaskRequest;
import com.projectguard.dto.risk.TaskResponse;
import com.projectguard.dto.team.*;
import com.projectguard.entity.enums.TeamRole;
import com.projectguard.service.TeamCollaborationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Phase 16 — Team Collaboration Controller.
 */
@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamCollaborationService teamService;

    public TeamController(TeamCollaborationService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    public ResponseEntity<TeamDto> createTeam(
            @Valid @RequestBody CreateTeamRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.createTeam(authentication.getName(), request));
    }

    @GetMapping
    public ResponseEntity<List<TeamDto>> getMyTeams(Authentication authentication) {
        return ResponseEntity.ok(teamService.getMyTeams(authentication.getName()));
    }

    @GetMapping("/{teamId}/dashboard")
    public ResponseEntity<TeamDashboardDto> getTeamDashboard(
            @PathVariable Long teamId,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.getTeamDashboard(authentication.getName(), teamId));
    }

    @PostMapping("/{teamId}/invite")
    public ResponseEntity<TeamMemberDto> inviteMember(
            @PathVariable Long teamId,
            @Valid @RequestBody InviteMemberRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.inviteMember(authentication.getName(), teamId, request));
    }

    @PostMapping("/{teamId}/accept")
    public ResponseEntity<TeamDto> acceptInvitation(
            @PathVariable Long teamId,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.acceptInvitation(authentication.getName(), teamId));
    }

    @PostMapping("/join")
    public ResponseEntity<TeamDto> joinByCode(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.joinByInviteCode(authentication.getName(), payload.get("inviteCode")));
    }

    @PutMapping("/{teamId}/members/{memberId}/role")
    public ResponseEntity<TeamMemberDto> updateMemberRole(
            @PathVariable Long teamId,
            @PathVariable Long memberId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        TeamRole role = TeamRole.valueOf(payload.get("role").trim().toUpperCase());
        return ResponseEntity.ok(teamService.updateMemberRole(authentication.getName(), teamId, memberId, role));
    }

    @DeleteMapping("/{teamId}/members/{memberId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long teamId,
            @PathVariable Long memberId,
            Authentication authentication) {
        teamService.removeMember(authentication.getName(), teamId, memberId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{teamId}/project")
    public ResponseEntity<TeamDto> assignProject(
            @PathVariable Long teamId,
            @RequestBody Map<String, Long> payload,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.assignProject(authentication.getName(), teamId, payload.get("projectId")));
    }

    @PutMapping("/{teamId}/milestones/{milestoneId}/assign")
    public ResponseEntity<MilestoneResponse> assignMilestone(
            @PathVariable Long teamId,
            @PathVariable Long milestoneId,
            @RequestBody Map<String, Long> payload,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.assignMilestone(
                authentication.getName(), teamId, milestoneId, payload.get("assigneeUserId")));
    }

    @PutMapping("/{teamId}/tasks/{taskId}/assign")
    public ResponseEntity<TaskResponse> assignTask(
            @PathVariable Long teamId,
            @PathVariable Long taskId,
            @RequestBody Map<String, Long> payload,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.assignTask(
                authentication.getName(), teamId, taskId, payload.get("assigneeUserId")));
    }

    @PutMapping("/{teamId}/tasks/{taskId}/progress")
    public ResponseEntity<TaskResponse> updateTeamTaskProgress(
            @PathVariable Long teamId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(teamService.updateTeamTaskProgress(
                authentication.getName(), teamId, taskId, request));
    }

    @PostMapping("/{teamId}/discussions")
    public ResponseEntity<TeamDiscussionDto> postDiscussion(
            @PathVariable Long teamId,
            @Valid @RequestBody TeamDiscussionRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.postDiscussion(authentication.getName(), teamId, request));
    }
}

