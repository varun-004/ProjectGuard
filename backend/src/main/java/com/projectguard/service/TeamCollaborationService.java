package com.projectguard.service;

import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.TaskRequest;
import com.projectguard.dto.risk.TaskResponse;
import com.projectguard.dto.team.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.TeamInviteStatus;
import com.projectguard.entity.enums.TeamRole;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 16 — Team Collaboration Service.
 * Manages project teams, role-based invitations, milestone/task ownership,
 * shared discussions, activity timelines, and team dashboards integrated with Phases 11 and 15.
 */
@Service
@Transactional
public class TeamCollaborationService {

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TaskEffortLogRepository effortLogRepository;

    private final ProjectTeamRepository teamRepository;
    private final TeamMemberRepository memberRepository;
    private final TeamDiscussionRepository discussionRepository;
    private final TeamActivityLogRepository activityLogRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectExecutionService executionService;

    public TeamCollaborationService(ProjectTeamRepository teamRepository,
                                    TeamMemberRepository memberRepository,
                                    TeamDiscussionRepository discussionRepository,
                                    TeamActivityLogRepository activityLogRepository,
                                    ProjectRepository projectRepository,
                                    ProjectMilestoneRepository milestoneRepository,
                                    ProjectTaskRepository taskRepository,
                                    UserRepository userRepository,
                                    StudentProfileRepository studentProfileRepository,
                                    ProjectExecutionService executionService) {
        this.teamRepository = teamRepository;
        this.memberRepository = memberRepository;
        this.discussionRepository = discussionRepository;
        this.activityLogRepository = activityLogRepository;
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.executionService = executionService;
    }

    public TeamDto createTeam(String username, CreateTeamRequest request) {
        User creator = executionService.getUser(username);
        StudentProfile profile = studentProfileRepository.findByUserId(creator.getId()).orElse(null);

        Project project = null;
        if (request.getProjectId() != null) {
            project = executionService.getAuthorizedProject(request.getProjectId(), profile, creator);
        }

        ProjectTeam team = new ProjectTeam();
        team.setName(request.getName().trim());
        team.setDescription(request.getDescription());
        team.setProject(project);
        team.setCreatedBy(creator);
        team.setInviteCode("PG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        team.setStatus("ACTIVE");
        ProjectTeam savedTeam = teamRepository.save(team);

        TeamMember leadMember = new TeamMember();
        leadMember.setTeam(savedTeam);
        leadMember.setUser(creator);
        leadMember.setStudentProfile(profile);
        leadMember.setTeamRole(TeamRole.LEAD);
        leadMember.setInvitationStatus(TeamInviteStatus.ACTIVE);
        leadMember.setInvitedBy(creator);
        leadMember.setJoinedAt(LocalDateTime.now());
        memberRepository.save(leadMember);

        if (project != null && profile != null) {
            linkExistingWorkToTeam(savedTeam, project, profile, creator);
        }

        logActivity(savedTeam, creator, "TEAM_CREATED", "TEAM", savedTeam.getId(),
                String.format("%s created team '%s'%s.", creator.getUsername(), savedTeam.getName(),
                        project != null ? " linked to project '" + project.getTitle() + "'" : ""));

        return buildTeamDto(savedTeam, creator);
    }

    @Transactional(readOnly = true)
    public List<TeamDto> getMyTeams(String username) {
        User user = executionService.getUser(username);
        List<ProjectTeam> teams = user.getRole() == Role.ADMIN
                ? teamRepository.findAll()
                : teamRepository.findTeamsForUser(user.getId());

        return teams.stream()
                .map(t -> buildTeamDto(t, user))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TeamDashboardDto getTeamDashboard(String username, Long teamId) {
        User user = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireActiveMemberOrAdmin(team, user);

        TeamDto teamDto = buildTeamDto(team, user);
        List<ProjectMilestone> milestones = resolveTeamMilestones(team);
        List<ProjectTask> tasks = resolveTeamTasks(team);

        List<MilestoneResponse> milestoneResponses = milestones.stream()
                .map(m -> toMilestoneResponse(m, tasks))
                .collect(Collectors.toList());
        List<TaskResponse> taskResponses = tasks.stream()
                .map(this::toTaskResponse)
                .collect(Collectors.toList());

        List<TeamDiscussionDto> discussions = discussionRepository.findByTeamIdOrderByCreatedAtDesc(teamId).stream()
                .map(this::toDiscussionDto)
                .collect(Collectors.toList());
        List<TeamActivityLogDto> logs = activityLogRepository.findTop50ByTeamIdOrderByCreatedAtDesc(teamId).stream()
                .map(this::toActivityLogDto)
                .collect(Collectors.toList());

        TeamDashboardDto dashboard = new TeamDashboardDto();
        dashboard.setTeam(teamDto);
        dashboard.setTotalMilestones(milestones.size());
        dashboard.setCompletedMilestones(milestones.stream()
                .filter(m -> m.getCompletionPercentage() != null && m.getCompletionPercentage() >= 100.0).count());
        dashboard.setTotalTasks(tasks.size());
        dashboard.setCompletedTasks(tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count());
        dashboard.setBlockedTasks(tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked())).count());
        dashboard.setTotalEstimatedHours(round1(tasks.stream()
                .mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum()));
        dashboard.setTotalLoggedHours(round1(tasks.stream()
                .mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum()));
        dashboard.setMilestones(milestoneResponses);
        dashboard.setTasks(taskResponses);
        dashboard.setDiscussions(discussions);
        dashboard.setActivityLogs(logs);
        return dashboard;
    }

    public TeamMemberDto inviteMember(String username, Long teamId, InviteMemberRequest request) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireLeadOrAdmin(team, actor);

        String identifier = request.getIdentifier().trim();
        User invitee = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("No user found matching: " + identifier));

        Optional<TeamMember> existingOpt = memberRepository.findByTeamIdAndUserId(teamId, invitee.getId());
        if (existingOpt.isPresent()) {
            TeamMember existing = existingOpt.get();
            if (existing.getInvitationStatus() == TeamInviteStatus.ACTIVE) {
                throw new BadRequestException("User '" + invitee.getUsername() + "' is already an active member of this team.");
            }
            if (existing.getInvitationStatus() == TeamInviteStatus.PENDING) {
                throw new BadRequestException("User '" + invitee.getUsername() + "' already has a pending invitation.");
            }
            existing.setInvitationStatus(TeamInviteStatus.PENDING);
            existing.setTeamRole(request.getRole() != null ? request.getRole() : TeamRole.DEVELOPER);
            existing.setInvitedBy(actor);
            TeamMember saved = memberRepository.save(existing);
            logActivity(team, actor, "MEMBER_INVITED", "TEAM_MEMBER", saved.getId(),
                    actor.getUsername() + " re-invited " + invitee.getUsername() + " as " + saved.getTeamRole() + ".");
            return toMemberDto(saved, resolveTeamTasks(team));
        }

        TeamMember member = new TeamMember();
        member.setTeam(team);
        member.setUser(invitee);
        member.setStudentProfile(studentProfileRepository.findByUserId(invitee.getId()).orElse(null));
        member.setTeamRole(request.getRole() != null ? request.getRole() : TeamRole.DEVELOPER);
        member.setInvitationStatus(TeamInviteStatus.PENDING);
        member.setInvitedBy(actor);
        TeamMember saved = memberRepository.save(member);

        logActivity(team, actor, "MEMBER_INVITED", "TEAM_MEMBER", saved.getId(),
                actor.getUsername() + " invited " + invitee.getUsername() + " as " + saved.getTeamRole() + ".");

        return toMemberDto(saved, resolveTeamTasks(team));
    }

    public TeamDto acceptInvitation(String username, Long teamId) {
        User user = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        TeamMember member = memberRepository.findByTeamIdAndUserId(teamId, user.getId())
                .orElseThrow(() -> new AccessDeniedException("No invitation found for user " + username + " on team " + teamId));

        if (member.getInvitationStatus() == TeamInviteStatus.REMOVED) {
            throw new AccessDeniedException("Membership invitation was revoked.");
        }
        member.setInvitationStatus(TeamInviteStatus.ACTIVE);
        member.setStudentProfile(studentProfileRepository.findByUserId(user.getId()).orElse(member.getStudentProfile()));
        if (member.getJoinedAt() == null) {
            member.setJoinedAt(LocalDateTime.now());
        }
        memberRepository.save(member);

        logActivity(team, user, "MEMBER_JOINED", "TEAM_MEMBER", member.getId(),
                user.getUsername() + " accepted invitation and joined as " + member.getTeamRole() + ".");

        return buildTeamDto(team, user);
    }

    public TeamDto joinByInviteCode(String username, String inviteCode) {
        if (inviteCode == null || inviteCode.isBlank()) {
            throw new BadRequestException("Invite code is required.");
        }
        User user = executionService.getUser(username);
        ProjectTeam team = teamRepository.findByInviteCode(inviteCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid team invite code."));

        Optional<TeamMember> existingOpt = memberRepository.findByTeamIdAndUserId(team.getId(), user.getId());
        TeamMember member;
        if (existingOpt.isPresent()) {
            member = existingOpt.get();
            if (member.getInvitationStatus() == TeamInviteStatus.REMOVED) {
                throw new AccessDeniedException("You were removed from this team and cannot rejoin without a new invite.");
            }
            member.setInvitationStatus(TeamInviteStatus.ACTIVE);
            member.setStudentProfile(studentProfileRepository.findByUserId(user.getId()).orElse(member.getStudentProfile()));
            if (member.getJoinedAt() == null) member.setJoinedAt(LocalDateTime.now());
        } else {
            member = new TeamMember();
            member.setTeam(team);
            member.setUser(user);
            member.setStudentProfile(studentProfileRepository.findByUserId(user.getId()).orElse(null));
            member.setTeamRole(TeamRole.DEVELOPER);
            member.setInvitationStatus(TeamInviteStatus.ACTIVE);
            member.setJoinedAt(LocalDateTime.now());
        }
        memberRepository.save(member);

        logActivity(team, user, "MEMBER_JOINED", "TEAM_MEMBER", member.getId(),
                user.getUsername() + " joined team via invite code.");
        return buildTeamDto(team, user);
    }

    public TeamMemberDto updateMemberRole(String username, Long teamId, Long memberId, TeamRole newRole) {
        if (newRole == null) {
            throw new BadRequestException("Role is required.");
        }
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireLeadOrAdmin(team, actor);

        TeamMember target = memberRepository.findById(memberId)
                .filter(m -> m.getTeam().getId().equals(teamId))
                .orElseThrow(() -> new ResourceNotFoundException("Team member not found: " + memberId));

        if (target.getTeamRole() == TeamRole.LEAD && newRole != TeamRole.LEAD) {
            long activeLeads = memberRepository.findByTeamIdOrderByCreatedAtAsc(teamId).stream()
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE && m.getTeamRole() == TeamRole.LEAD)
                    .count();
            if (activeLeads <= 1) {
                throw new BadRequestException("Team must have at least one active LEAD.");
            }
        }

        target.setTeamRole(newRole);
        TeamMember saved = memberRepository.save(target);
        logActivity(team, actor, "MEMBER_ROLE_UPDATED", "TEAM_MEMBER", saved.getId(),
                actor.getUsername() + " updated " + target.getUser().getUsername() + "'s role to " + newRole + ".");
        return toMemberDto(saved, resolveTeamTasks(team));
    }

    public void removeMember(String username, Long teamId, Long memberId) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        TeamMember target = memberRepository.findById(memberId)
                .filter(m -> m.getTeam().getId().equals(teamId))
                .orElseThrow(() -> new ResourceNotFoundException("Team member not found: " + memberId));

        boolean isSelf = target.getUser().getId().equals(actor.getId());
        if (!isSelf) {
            requireLeadOrAdmin(team, actor);
        }

        if (target.getTeamRole() == TeamRole.LEAD && target.getInvitationStatus() == TeamInviteStatus.ACTIVE) {
            long activeLeads = memberRepository.findByTeamIdOrderByCreatedAtAsc(teamId).stream()
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE && m.getTeamRole() == TeamRole.LEAD)
                    .count();
            if (activeLeads <= 1) {
                throw new BadRequestException("Cannot remove the sole active team LEAD.");
            }
        }

        target.setInvitationStatus(TeamInviteStatus.REMOVED);
        memberRepository.save(target);

        logActivity(team, actor, "MEMBER_REMOVED", "TEAM_MEMBER", target.getId(),
                actor.getUsername() + " removed " + target.getUser().getUsername() + " from the team.");
    }

    public TeamDto assignProject(String username, Long teamId, Long projectId) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireLeadOrAdmin(team, actor);

        StudentProfile profile = studentProfileRepository.findByUserId(actor.getId()).orElse(null);
        Project project = executionService.getAuthorizedProject(projectId, profile, actor);
        team.setProject(project);
        ProjectTeam saved = teamRepository.save(team);

        if (profile != null) {
            linkExistingWorkToTeam(saved, project, profile, actor);
        }

        logActivity(saved, actor, "PROJECT_ASSIGNED", "PROJECT", project.getId(),
                actor.getUsername() + " assigned project '" + project.getTitle() + "' to the team.");
        return buildTeamDto(saved, actor);
    }

    public MilestoneResponse assignMilestone(String username, Long teamId, Long milestoneId, Long assigneeUserId) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireLeadOrAdmin(team, actor);

        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found: " + milestoneId));
        if (team.getProject() != null && !milestone.getProject().getId().equals(team.getProject().getId())) {
            throw new BadRequestException("Milestone does not belong to the team's assigned project.");
        }

        User assignee = null;
        if (assigneeUserId != null) {
            TeamMember member = memberRepository.findByTeamIdAndUserId(teamId, assigneeUserId)
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE)
                    .orElseThrow(() -> new BadRequestException("Assignee must be an active member of this team."));
            assignee = member.getUser();
        }

        milestone.setTeam(team);
        milestone.setAssignedTo(assignee);
        ProjectMilestone saved = milestoneRepository.save(milestone);

        logActivity(team, actor, "MILESTONE_ASSIGNED", "MILESTONE", saved.getId(),
                actor.getUsername() + " assigned milestone '" + saved.getTitle() + "' to " +
                        (assignee != null ? assignee.getUsername() : "unassigned") + ".");

        return toMilestoneResponse(saved, resolveTeamTasks(team));
    }

    public TaskResponse assignTask(String username, Long teamId, Long taskId, Long assigneeUserId) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        TeamMember actorMember = requireActiveMemberOrAdmin(team, actor);

        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + taskId));
        if (team.getProject() != null && !task.getProject().getId().equals(team.getProject().getId())) {
            throw new BadRequestException("Task does not belong to the team's assigned project.");
        }

        boolean isLeadOrAdmin = actor.getRole() == Role.ADMIN
                || (actorMember != null && actorMember.getTeamRole() == TeamRole.LEAD);
        boolean isCreator = task.getStudentProfile() != null && task.getStudentProfile().getUser() != null
                && task.getStudentProfile().getUser().getId().equals(actor.getId());
        if (!isLeadOrAdmin && !isCreator) {
            throw new AccessDeniedException("Only team LEAD or task owner can assign tasks.");
        }

        User assignee = null;
        if (assigneeUserId != null) {
            TeamMember member = memberRepository.findByTeamIdAndUserId(teamId, assigneeUserId)
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE)
                    .orElseThrow(() -> new BadRequestException("Assignee must be an active member of this team."));
            assignee = member.getUser();
        }

        task.setTeam(team);
        task.setAssignedTo(assignee);
        ProjectTask saved = taskRepository.save(task);

        logActivity(team, actor, "TASK_ASSIGNED", "TASK", saved.getId(),
                actor.getUsername() + " assigned task '" + saved.getTitle() + "' to " +
                        (assignee != null ? assignee.getUsername() : "unassigned") + ".");
        return toTaskResponse(saved);
    }

    public TaskResponse updateTeamTaskProgress(String username, Long teamId, Long taskId, TaskRequest request) {
        User actor = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        TeamMember actorMember = requireActiveMemberOrAdmin(team, actor);

        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + taskId));

        boolean belongsToTeamProject = team.getProject() != null && task.getProject().getId().equals(team.getProject().getId());
        boolean belongsToTeam = task.getTeam() != null && task.getTeam().getId().equals(teamId);
        if (!belongsToTeam && !belongsToTeamProject) {
            throw new BadRequestException("Task does not belong to this team.");
        }

        boolean isLeadOrReviewerOrAdmin = actor.getRole() == Role.ADMIN
                || (actorMember != null && (actorMember.getTeamRole() == TeamRole.LEAD
                || actorMember.getTeamRole() == TeamRole.DEVELOPER
                || actorMember.getTeamRole() == TeamRole.TESTER));
        boolean isAssignee = task.getAssignedTo() != null && task.getAssignedTo().getId().equals(actor.getId());
        if (!isLeadOrReviewerOrAdmin && !isAssignee) {
            throw new AccessDeniedException("Your team role is read-only for unassigned task updates.");
        }

        if (task.getTeam() == null) {
            task.setTeam(team);
            taskRepository.save(task);
        }

        TaskResponse updated = executionService.updateTask(username, taskId, request);
        logActivity(team, actor, "TASK_PROGRESS_UPDATED", "TASK", taskId,
                actor.getUsername() + " updated task '" + updated.getTitle() + "' to status " + updated.getStatus() + ".");
        return updated;
    }

    public TeamDiscussionDto postDiscussion(String username, Long teamId, TeamDiscussionRequest request) {
        User author = executionService.getUser(username);
        ProjectTeam team = getTeamOrThrow(teamId);
        requireActiveMemberOrAdmin(team, author);

        TeamDiscussion disc = new TeamDiscussion();
        disc.setTeam(team);
        disc.setProject(team.getProject());
        disc.setAuthor(author);
        disc.setTitle(request.getTitle().trim());
        disc.setContent(request.getContent().trim());
        disc.setCategory(request.getCategory() != null && !request.getCategory().isBlank()
                ? request.getCategory().trim().toUpperCase() : "GENERAL");

        if (request.getTaskId() != null) {
            ProjectTask task = taskRepository.findById(request.getTaskId())
                    .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + request.getTaskId()));
            disc.setTask(task);
        }

        TeamDiscussion saved = discussionRepository.save(disc);
        logActivity(team, author, "DISCUSSION_POSTED", "DISCUSSION", saved.getId(),
                author.getUsername() + " posted discussion '" + saved.getTitle() + "' (" + saved.getCategory() + ").");
        return toDiscussionDto(saved);
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private void linkExistingWorkToTeam(ProjectTeam team, Project project, StudentProfile creatorProfile, User actor) {
        List<ProjectMilestone> milestones = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), creatorProfile.getId());
        for (ProjectMilestone m : milestones) {
            if (m.getTeam() == null) {
                m.setTeam(team);
                if (m.getAssignedTo() == null) m.setAssignedTo(actor);
                milestoneRepository.save(m);
            }
        }
        List<ProjectTask> tasks = taskRepository
                .findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), creatorProfile.getId());
        for (ProjectTask t : tasks) {
            if (t.getTeam() == null) {
                t.setTeam(team);
                taskRepository.save(t);
            }
        }
    }

    private ProjectTeam getTeamOrThrow(Long teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
    }

    private TeamMember requireActiveMemberOrAdmin(ProjectTeam team, User user) {
        if (user.getRole() == Role.ADMIN) {
            return memberRepository.findByTeamIdAndUserId(team.getId(), user.getId()).orElse(null);
        }
        return memberRepository.findByTeamIdAndUserId(team.getId(), user.getId())
                .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE)
                .orElseThrow(() -> new AccessDeniedException("Access denied: Active membership required for team " + team.getId()));
    }

    private void requireLeadOrAdmin(ProjectTeam team, User user) {
        if (user.getRole() == Role.ADMIN) return;
        TeamMember member = requireActiveMemberOrAdmin(team, user);
        if (member.getTeamRole() != TeamRole.LEAD) {
            throw new AccessDeniedException("Only a team LEAD can perform this action.");
        }
    }

    private List<ProjectMilestone> resolveTeamMilestones(ProjectTeam team) {
        if (team.getProject() == null) return Collections.emptyList();
        List<ProjectMilestone> all = milestoneRepository.findByProjectIdOrderByOrderIndexAsc(team.getProject().getId());
        Long creatorProfileId = team.getCreatedBy().getStudentProfile() != null
                ? team.getCreatedBy().getStudentProfile().getId() : null;
        return all.stream()
                .filter(m -> (m.getTeam() != null && m.getTeam().getId().equals(team.getId()))
                        || (m.getTeam() == null && creatorProfileId != null && m.getStudentProfile().getId().equals(creatorProfileId)))
                .collect(Collectors.toList());
    }

    private List<ProjectTask> resolveTeamTasks(ProjectTeam team) {
        if (team.getProject() == null) return Collections.emptyList();
        List<ProjectTask> all = taskRepository.findByProjectIdOrderByDueDateAsc(team.getProject().getId());
        Long creatorProfileId = team.getCreatedBy().getStudentProfile() != null
                ? team.getCreatedBy().getStudentProfile().getId() : null;
        return all.stream()
                .filter(t -> (t.getTeam() != null && t.getTeam().getId().equals(team.getId()))
                        || (t.getTeam() == null && creatorProfileId != null && t.getStudentProfile().getId().equals(creatorProfileId)))
                .collect(Collectors.toList());
    }

    private void logActivity(ProjectTeam team, User actor, String actionType, String entityType, Long entityId, String summary) {
        TeamActivityLog log = new TeamActivityLog();
        log.setTeam(team);
        log.setActor(actor);
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setSummary(summary);
        activityLogRepository.save(log);
    }

    private TeamDto buildTeamDto(ProjectTeam team, User currentUser) {
        List<TeamMember> rawMembers = memberRepository.findByTeamIdOrderByCreatedAtAsc(team.getId()).stream()
                .filter(m -> m.getInvitationStatus() != TeamInviteStatus.REMOVED)
                .toList();
        List<ProjectTask> teamTasks = resolveTeamTasks(team);

        TeamDto dto = new TeamDto();
        dto.setId(team.getId());
        dto.setName(team.getName());
        dto.setDescription(team.getDescription());
        dto.setInviteCode(team.getInviteCode());
        dto.setStatus(team.getStatus());
        dto.setCreatedByUsername(team.getCreatedBy().getUsername());
        dto.setCreatedAt(team.getCreatedAt());

        if (team.getProject() != null) {
            dto.setProjectId(team.getProject().getId());
            dto.setProjectTitle(team.getProject().getTitle());
        }

        Optional<TeamMember> self = rawMembers.stream()
                .filter(m -> m.getUser().getId().equals(currentUser.getId())).findFirst();
        dto.setCurrentUserRole(self.map(m -> m.getTeamRole().name())
                .orElse(currentUser.getRole() == Role.ADMIN ? "ADMIN" : null));
        dto.setCurrentUserInviteStatus(self.map(m -> m.getInvitationStatus().name()).orElse(null));

        dto.setActiveMemberCount((int) rawMembers.stream()
                .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE).count());
        dto.setTotalTasks(teamTasks.size());
        long completed = teamTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        dto.setCompletedTasks(completed);
        dto.setOverallProgressPercentage(teamTasks.isEmpty() ? 0.0 : round1((double) completed / teamTasks.size() * 100.0));
        dto.setMembers(rawMembers.stream().map(m -> toMemberDto(m, teamTasks)).collect(Collectors.toList()));
        return dto;
    }

    private TeamMemberDto toMemberDto(TeamMember m, List<ProjectTask> tasks) {
        TeamMemberDto dto = new TeamMemberDto();
        dto.setId(m.getId());
        dto.setUserId(m.getUser().getId());
        dto.setUsername(m.getUser().getUsername());
        dto.setName(m.getUser().getName() != null ? m.getUser().getName() : m.getUser().getUsername());
        dto.setRole(m.getTeamRole());
        dto.setInvitationStatus(m.getInvitationStatus());
        dto.setJoinedAt(m.getJoinedAt());

        List<ProjectTask> assigned = tasks.stream()
                .filter(t -> t.getAssignedTo() != null && t.getAssignedTo().getId().equals(m.getUser().getId()))
                .toList();
        dto.setAssignedTasksCount(assigned.size());
        dto.setCompletedTasksCount(assigned.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count());
        double memberLoggedHours;
        if (effortLogRepository != null && m.getStudentProfile() != null && !tasks.isEmpty()) {
            List<Long> taskIds = tasks.stream().map(ProjectTask::getId).filter(Objects::nonNull).toList();
            Double sum = taskIds.isEmpty() ? 0.0
                    : effortLogRepository.sumHoursSpentByTaskIdsAndStudentProfileId(taskIds, m.getStudentProfile().getId());
            memberLoggedHours = sum != null ? sum : 0.0;
        } else {
            memberLoggedHours = assigned.stream()
                    .mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        }
        dto.setLoggedHours(round1(memberLoggedHours));
        return dto;
    }

    private MilestoneResponse toMilestoneResponse(ProjectMilestone m, List<ProjectTask> allTasks) {
        MilestoneResponse res = new MilestoneResponse();
        res.setId(m.getId());
        res.setProjectId(m.getProject().getId());
        res.setProjectTitle(m.getProject().getTitle());
        res.setTitle(m.getTitle());
        res.setDescription(m.getDescription());
        res.setOrderIndex(m.getOrderIndex());
        res.setStartDate(m.getStartDate());
        res.setDueDate(m.getDueDate());
        res.setCompletionPercentage(m.getCompletionPercentage());
        res.setStatus(m.getStatus());
        res.setDeliverables(m.getDeliverables());
        res.setCompletionEvidence(m.getCompletionEvidence());
        res.setCreatedAt(m.getCreatedAt());
        res.setUpdatedAt(m.getUpdatedAt());
        if (m.getTeam() != null) res.setTeamId(m.getTeam().getId());
        if (m.getAssignedTo() != null) {
            res.setAssignedToUserId(m.getAssignedTo().getId());
            res.setAssignedToUsername(m.getAssignedTo().getUsername());
        }
        List<ProjectTask> msTasks = allTasks.stream()
                .filter(t -> t.getMilestone().getId().equals(m.getId())).toList();
        res.setTaskCount(msTasks.size());
        res.setCompletedTaskCount((int) msTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count());
        res.setTasks(msTasks.stream().map(this::toTaskResponse).collect(Collectors.toList()));
        return res;
    }

    private TaskResponse toTaskResponse(ProjectTask t) {
        TaskResponse res = new TaskResponse();
        res.setId(t.getId());
        res.setMilestoneId(t.getMilestone().getId());
        res.setMilestoneTitle(t.getMilestone().getTitle());
        res.setProjectId(t.getProject().getId());
        res.setTitle(t.getTitle());
        res.setDescription(t.getDescription());
        res.setPriority(t.getPriority());
        res.setStatus(t.getStatus());
        res.setStartDate(t.getStartDate());
        res.setDueDate(t.getDueDate());
        res.setEstimatedHours(t.getEstimatedHours());
        res.setActualHours(t.getActualHours());
        res.setIsBlocked(t.getIsBlocked());
        res.setBlockerReason(t.getBlockerReason());
        res.setCompletionNotes(t.getCompletionNotes());
        res.setCompletedAt(t.getCompletedAt());
        res.setOverdue(t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(java.time.LocalDate.now()));
        res.setCreatedAt(t.getCreatedAt());
        res.setUpdatedAt(t.getUpdatedAt());
        res.setPhaseCategory(t.getPhaseCategory());
        res.setRequiredSkills(t.getRequiredSkills());
        if (t.getTeam() != null) res.setTeamId(t.getTeam().getId());
        if (t.getAssignedTo() != null) {
            res.setAssignedToUserId(t.getAssignedTo().getId());
            res.setAssignedToUsername(t.getAssignedTo().getUsername());
        }
        return res;
    }

    private TeamDiscussionDto toDiscussionDto(TeamDiscussion d) {
        TeamDiscussionDto dto = new TeamDiscussionDto();
        dto.setId(d.getId());
        dto.setTeamId(d.getTeam().getId());
        dto.setProjectId(d.getProject() != null ? d.getProject().getId() : null);
        dto.setTaskId(d.getTask() != null ? d.getTask().getId() : null);
        dto.setTaskTitle(d.getTask() != null ? d.getTask().getTitle() : null);
        dto.setAuthorUsername(d.getAuthor().getUsername());
        dto.setTitle(d.getTitle());
        dto.setContent(d.getContent());
        dto.setCategory(d.getCategory());
        dto.setCreatedAt(d.getCreatedAt());
        return dto;
    }

    private TeamActivityLogDto toActivityLogDto(TeamActivityLog l) {
        TeamActivityLogDto dto = new TeamActivityLogDto();
        dto.setId(l.getId());
        dto.setTeamId(l.getTeam().getId());
        dto.setActorUsername(l.getActor().getUsername());
        dto.setActionType(l.getActionType());
        dto.setEntityType(l.getEntityType());
        dto.setEntityId(l.getEntityId());
        dto.setSummary(l.getSummary());
        dto.setCreatedAt(l.getCreatedAt());
        return dto;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
