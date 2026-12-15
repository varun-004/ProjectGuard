package com.projectguard.service;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.MilestoneStatus;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.entity.enums.TeamInviteStatus;
import com.projectguard.entity.enums.TeamRole;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProjectExecutionService {

    private final ProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final TaskEffortLogRepository effortLogRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final StudentProjectRecommendationRepository recommendationRepository;
    private final ProjectProgressSnapshotRepository snapshotRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TeamMemberRepository teamMemberRepository;

    public ProjectExecutionService(ProjectRepository projectRepository,
                                   ProjectMilestoneRepository milestoneRepository,
                                   ProjectTaskRepository taskRepository,
                                   TaskEffortLogRepository effortLogRepository,
                                   StudentProfileRepository studentProfileRepository,
                                   UserRepository userRepository,
                                   StudentProjectRecommendationRepository recommendationRepository,
                                   ProjectProgressSnapshotRepository snapshotRepository) {
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.effortLogRepository = effortLogRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.recommendationRepository = recommendationRepository;
        this.snapshotRepository = snapshotRepository;
    }

    // ─── Milestone Management ──────────────────────────────────────────────────

    public MilestoneResponse createMilestone(String username, Long projectId, MilestoneRequest request) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        ProjectMilestone milestone = new ProjectMilestone();
        milestone.setProject(project);
        milestone.setStudentProfile(profile);
        milestone.setTeam(resolveActiveTeamForProject(projectId, user));
        milestone.setTitle(request.getTitle().trim());
        milestone.setDescription(request.getDescription());
        milestone.setOrderIndex(request.getOrderIndex() != null ? request.getOrderIndex() : (int) milestoneRepository.countByProjectId(projectId) + 1);
        milestone.setStartDate(request.getStartDate() != null ? request.getStartDate() : LocalDate.now());
        milestone.setDueDate(request.getDueDate());
        milestone.setCompletionPercentage(request.getCompletionPercentage() != null ? request.getCompletionPercentage() : 0.0);
        milestone.setStatus(request.getStatus() != null ? request.getStatus() : MilestoneStatus.UPCOMING);
        milestone.setDeliverables(request.getDeliverables());
        milestone.setCompletionEvidence(request.getCompletionEvidence());

        ProjectMilestone saved = milestoneRepository.save(milestone);
        return mapToMilestoneResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public List<MilestoneResponse> getProjectMilestones(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        List<ProjectMilestone> milestones = resolveVisibleMilestones(project.getId(), profile, user);
        return milestones.stream()
                .map(m -> mapToMilestoneResponse(m, true))
                .collect(Collectors.toList());
    }

    public MilestoneResponse updateMilestone(String username, Long milestoneId, MilestoneRequest request) {
        User user = getUser(username);
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found with id: " + milestoneId));

        validateMilestoneOwnership(milestone, user);

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            milestone.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            milestone.setDescription(request.getDescription());
        }
        if (request.getOrderIndex() != null) {
            milestone.setOrderIndex(request.getOrderIndex());
        }
        if (request.getStartDate() != null) {
            milestone.setStartDate(request.getStartDate());
        }
        if (request.getDueDate() != null) {
            milestone.setDueDate(request.getDueDate());
        }
        if (request.getDeliverables() != null) {
            milestone.setDeliverables(request.getDeliverables());
        }
        if (request.getCompletionEvidence() != null) {
            milestone.setCompletionEvidence(request.getCompletionEvidence());
        }
        if (request.getStatus() != null) {
            milestone.setStatus(request.getStatus());
            if (request.getStatus() == MilestoneStatus.COMPLETED) {
                milestone.setCompletionPercentage(100.0);
            }
        }
        if (request.getCompletionPercentage() != null) {
            milestone.setCompletionPercentage(Math.min(100.0, Math.max(0.0, request.getCompletionPercentage())));
            if (milestone.getCompletionPercentage() >= 100.0) {
                milestone.setStatus(MilestoneStatus.COMPLETED);
            }
        }

        // Auto-check delayed status
        if (milestone.getStatus() != MilestoneStatus.COMPLETED && milestone.getDueDate() != null && milestone.getDueDate().isBefore(LocalDate.now())) {
            milestone.setStatus(MilestoneStatus.DELAYED);
        }

        ProjectMilestone updated = milestoneRepository.save(milestone);
        return mapToMilestoneResponse(updated, true);
    }

    public void deleteMilestone(String username, Long milestoneId) {
        User user = getUser(username);
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found with id: " + milestoneId));
        validateMilestoneOwnership(milestone, user);
        milestoneRepository.delete(milestone);
    }

    // ─── Task Management ───────────────────────────────────────────────────────

    public TaskResponse createTask(String username, Long milestoneId, TaskRequest request) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);

        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found with id: " + milestoneId));

        validateMilestoneOwnership(milestone, user);

        ProjectTask task = new ProjectTask();
        task.setMilestone(milestone);
        task.setProject(milestone.getProject());
        task.setStudentProfile(profile);
        task.setTeam(milestone.getTeam() != null
                ? milestone.getTeam()
                : resolveActiveTeamForProject(milestone.getProject().getId(), user));
        task.setTitle(validateTaskTitle(request.getTitle(), true));
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority() != null ? request.getPriority() : com.projectguard.entity.enums.TaskPriority.MEDIUM);
        task.setStatus(request.getStatus() != null ? request.getStatus() : TaskStatus.NOT_STARTED);
        task.setStartDate(request.getStartDate() != null ? request.getStartDate() : LocalDate.now());
        task.setDueDate(request.getDueDate() != null ? request.getDueDate() : milestone.getDueDate());
        task.setEstimatedHours(request.getEstimatedHours() != null ? request.getEstimatedHours() : 0.0);
        task.setActualHours(request.getActualHours() != null ? request.getActualHours() : 0.0);
        task.setIsBlocked(request.getIsBlocked() != null ? request.getIsBlocked() : false);
        task.setBlockerReason(request.getBlockerReason());
        task.setCompletionNotes(request.getCompletionNotes());

        if (task.getStatus() == TaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
        }

        ProjectTask saved = taskRepository.save(task);

        // Recalculate milestone progress
        recalculateMilestoneProgress(milestone.getId());

        return mapToTaskResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getMilestoneTasks(String username, Long milestoneId) {
        User user = getUser(username);
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found with id: " + milestoneId));

        validateMilestoneAccess(milestone, user);

        List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(milestoneId);
        return tasks.stream().map(this::mapToTaskResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        List<ProjectTask> tasks = resolveVisibleTasks(project.getId(), profile, user);
        return tasks.stream().map(this::mapToTaskResponse).collect(Collectors.toList());
    }

    public TaskResponse updateTask(String username, Long taskId, TaskRequest request) {
        User user = getUser(username);
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        validateTaskOwnership(task, user);

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            task.setTitle(validateTaskTitle(request.getTitle(), true));
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getStartDate() != null) {
            task.setStartDate(request.getStartDate());
        }
        if (request.getDueDate() != null) {
            task.setDueDate(request.getDueDate());
        }
        if (request.getEstimatedHours() != null) {
            task.setEstimatedHours(request.getEstimatedHours());
        }
        if (request.getActualHours() != null) {
            task.setActualHours(request.getActualHours());
        }
        if (request.getIsBlocked() != null) {
            task.setIsBlocked(request.getIsBlocked());
            if (Boolean.TRUE.equals(request.getIsBlocked())) {
                task.setStatus(TaskStatus.BLOCKED);
                task.setBlockerReason(request.getBlockerReason());
            } else if (task.getStatus() == TaskStatus.BLOCKED) {
                task.setStatus(TaskStatus.IN_PROGRESS);
                task.setBlockerReason(null);
            }
        }
        if (request.getCompletionNotes() != null) {
            task.setCompletionNotes(request.getCompletionNotes());
        }
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
            if (request.getStatus() == TaskStatus.COMPLETED) {
                task.setCompletedAt(LocalDateTime.now());
                task.setIsBlocked(false);
            } else if (request.getStatus() == TaskStatus.BLOCKED) {
                task.setIsBlocked(true);
            }
        }

        ProjectTask updated = taskRepository.save(task);

        // Recalculate milestone progress
        recalculateMilestoneProgress(task.getMilestone().getId());

        return mapToTaskResponse(updated);
    }

    public void deleteTask(String username, Long taskId) {
        User user = getUser(username);
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
        validateTaskOwnership(task, user);

        Long milestoneId = task.getMilestone().getId();
        taskRepository.delete(task);

        recalculateMilestoneProgress(milestoneId);
    }

    // ─── Effort Logging ────────────────────────────────────────────────────────

    public TaskEffortLogResponse logEffort(String username, Long taskId, TaskEffortLogRequest request) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);

        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        validateTaskOwnership(task, user);

        TaskEffortLog log = new TaskEffortLog();
        log.setTask(task);
        log.setStudentProfile(profile);
        log.setHoursSpent(request.getHoursSpent());
        log.setLogDate(request.getLogDate());
        log.setDescription(request.getDescription());

        TaskEffortLog saved = effortLogRepository.save(log);

        // Update task actual effort
        Double totalHours = effortLogRepository.sumHoursSpentByTaskId(taskId);
        task.setActualHours(totalHours);
        if (task.getStatus() == TaskStatus.NOT_STARTED) {
            task.setStatus(TaskStatus.IN_PROGRESS);
        }
        taskRepository.save(task);

        return mapToEffortLogResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskEffortLogResponse> getTaskEffortLogs(String username, Long taskId) {
        User user = getUser(username);
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        validateTaskAccess(task, user);

        return effortLogRepository.findByTaskIdOrderByLogDateDesc(taskId).stream()
                .map(this::mapToEffortLogResponse)
                .collect(Collectors.toList());
    }

    // ─── Progress & Timeline Calculation ──────────────────────────────────────

    @Transactional(readOnly = true)
    public ProjectProgressResponse getProjectProgress(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        List<ProjectMilestone> milestones = resolveVisibleMilestones(projectId, profile, user);
        List<ProjectTask> tasks = resolveVisibleTasks(projectId, profile, user);

        int totalMilestones = milestones.size();
        int completedMilestones = (int) milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
        int delayedMilestones = (int) milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.DELAYED || (m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(LocalDate.now()))).count();
        int upcomingMilestones = totalMilestones - completedMilestones - delayedMilestones;

        int totalTasks = tasks.size();
        int completedTasks = (int) tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        int inProgressTasks = (int) tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        int blockedTasks = (int) tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsBlocked()) || t.getStatus() == TaskStatus.BLOCKED).count();
        int overdueTasks = (int) tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now())).count();

        Double plannedEffortHours = tasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        Double actualEffortHours = tasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        Double effortVarianceHours = actualEffortHours - plannedEffortHours;
        Double effortVariancePercentage = plannedEffortHours > 0.0
                ? Math.round((effortVarianceHours / plannedEffortHours) * 1000.0) / 10.0
                : 0.0;

        Double overallCompletion = 0.0;
        if (totalMilestones > 0) {
            double milestoneAvg = milestones.stream().mapToDouble(m -> m.getCompletionPercentage() != null ? m.getCompletionPercentage() : 0.0).average().orElse(0.0);
            overallCompletion = Math.round(milestoneAvg * 10.0) / 10.0;
        } else if (totalTasks > 0) {
            overallCompletion = Math.round(((double) completedTasks / totalTasks) * 1000.0) / 10.0;
        }

        // Remaining project duration in weeks
        Double remainingWeeks = 0.0;
        Optional<LocalDate> maxDueDate = milestones.stream().map(ProjectMilestone::getDueDate).filter(Objects::nonNull).max(LocalDate::compareTo);
        if (maxDueDate.isPresent()) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), maxDueDate.get());
            remainingWeeks = Math.max(0.0, Math.round((days / 7.0) * 10.0) / 10.0);
        } else if (project.getEstimatedWeeks() != null) {
            remainingWeeks = (double) project.getEstimatedWeeks();
        }

        ProjectProgressResponse response = new ProjectProgressResponse();
        response.setProjectId(project.getId());
        response.setProjectTitle(project.getTitle());
        response.setCompletionPercentage(overallCompletion);
        response.setTotalMilestones(totalMilestones);
        response.setCompletedMilestones(completedMilestones);
        response.setDelayedMilestones(delayedMilestones);
        response.setUpcomingMilestones(Math.max(0, upcomingMilestones));
        response.setTotalTasks(totalTasks);
        response.setCompletedTasks(completedTasks);
        response.setInProgressTasks(inProgressTasks);
        response.setBlockedTasks(blockedTasks);
        response.setOverdueTasks(overdueTasks);
        response.setPlannedEffortHours(Math.round(plannedEffortHours * 10.0) / 10.0);
        response.setActualEffortHours(Math.round(actualEffortHours * 10.0) / 10.0);
        response.setEffortVarianceHours(Math.round(effortVarianceHours * 10.0) / 10.0);
        response.setEffortVariancePercentage(effortVariancePercentage);
        response.setRemainingDurationWeeks(remainingWeeks);

        response.setMilestones(milestones.stream().map(m -> mapToMilestoneResponse(m, false)).collect(Collectors.toList()));
        response.setTimeline(generateTimeline(milestones, tasks));

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("taskCompletionRate", totalTasks > 0 ? Math.round(((double) completedTasks / totalTasks) * 100.0) : 0);
        metrics.put("blockedRate", totalTasks > 0 ? Math.round(((double) blockedTasks / totalTasks) * 100.0) : 0);
        metrics.put("overdueRate", totalTasks > 0 ? Math.round(((double) overdueTasks / totalTasks) * 100.0) : 0);
        metrics.put("velocityHoursPerWeek", remainingWeeks > 0 ? Math.round(((plannedEffortHours - actualEffortHours) / remainingWeeks) * 10.0) / 10.0 : 0.0);
        response.setMetrics(metrics);

        return response;
    }

    @Transactional(readOnly = true)
    public List<TimelineItemResponse> getProjectTimeline(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = user.getRole() == Role.ADMIN ? null : resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        List<ProjectMilestone> milestones = resolveVisibleMilestones(projectId, profile, user);
        List<ProjectTask> tasks = resolveVisibleTasks(projectId, profile, user);
        return generateTimeline(milestones, tasks);
    }

    private List<TimelineItemResponse> generateTimeline(List<ProjectMilestone> milestones, List<ProjectTask> tasks) {
        List<TimelineItemResponse> timeline = new ArrayList<>();

        for (ProjectMilestone m : milestones) {
            boolean isOverdue = m.getStatus() != MilestoneStatus.COMPLETED && m.getDueDate() != null && m.getDueDate().isBefore(LocalDate.now());
            timeline.add(new TimelineItemResponse(
                    "MILESTONE",
                    m.getId(),
                    m.getTitle(),
                    m.getStatus().name(),
                    m.getStartDate(),
                    m.getDueDate(),
                    m.getCompletionPercentage(),
                    isOverdue,
                    false
            ));
        }

        for (ProjectTask t : tasks) {
            boolean isOverdue = t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now());
            Double comp = t.getStatus() == TaskStatus.COMPLETED ? 100.0 : (t.getStatus() == TaskStatus.IN_PROGRESS ? 50.0 : 0.0);
            timeline.add(new TimelineItemResponse(
                    "TASK",
                    t.getId(),
                    t.getTitle(),
                    t.getStatus().name(),
                    t.getStartDate(),
                    t.getDueDate(),
                    comp,
                    isOverdue,
                    Boolean.TRUE.equals(t.getIsBlocked())
            ));
        }

        timeline.sort(Comparator.comparing(TimelineItemResponse::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())));
        return timeline;
    }

    public void recalculateMilestoneProgress(Long milestoneId) {
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId).orElse(null);
        if (milestone == null) return;

        List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(milestoneId);
        if (tasks.isEmpty()) {
            return;
        }

        long completed = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        double pct = Math.round(((double) completed / tasks.size()) * 1000.0) / 10.0;
        milestone.setCompletionPercentage(pct);

        if (pct >= 100.0) {
            milestone.setStatus(MilestoneStatus.COMPLETED);
        } else if (milestone.getDueDate() != null && milestone.getDueDate().isBefore(LocalDate.now())) {
            milestone.setStatus(MilestoneStatus.DELAYED);
        } else if (pct > 0.0) {
            milestone.setStatus(MilestoneStatus.IN_PROGRESS);
        } else {
            milestone.setStatus(MilestoneStatus.UPCOMING);
        }

        milestoneRepository.save(milestone);
    }

    // ─── Helpers & Authorization ───────────────────────────────────────────────

    public User getUser(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Unauthenticated request");
        }
        return userRepository.findByEmail(username)
                .or(() -> userRepository.findByUsername(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    public StudentProfile resolveStudentProfile(User user) {
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user: " + user.getUsername()));
    }

    public Project getAuthorizedProject(Long projectId, StudentProfile profile, User user) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        if (user.getRole() == Role.ADMIN) {
            return project;
        }

        if (project.getStudentProfile() != null && project.getStudentProfile().getId().equals(profile.getId())) {
            return project;
        }

        if (Boolean.TRUE.equals(project.getIsCatalog())) {
            return project;
        }

        if (recommendationRepository.findByStudentProfileIdAndProjectId(profile.getId(), projectId).isPresent()) {
            return project;
        }

        if (teamMemberRepository != null && teamMemberRepository
                .existsByTeamProjectIdAndUserIdAndInvitationStatus(projectId, user.getId(), TeamInviteStatus.ACTIVE)) {
            return project;
        }

        throw new AccessDeniedException("You do not have authorization to access project " + projectId);
    }

    public ProjectTeam resolveActiveTeamForProject(Long projectId, User user) {
        if (teamMemberRepository == null || user == null) return null;
        return teamMemberRepository.findByUserIdAndInvitationStatus(user.getId(), TeamInviteStatus.ACTIVE).stream()
                .map(TeamMember::getTeam)
                .filter(Objects::nonNull)
                .filter(t -> t.getProject() != null && t.getProject().getId().equals(projectId))
                .findFirst()
                .orElse(null);
    }

    public List<ProjectMilestone> resolveVisibleMilestones(Long projectId, StudentProfile profile, User user) {
        if (profile == null) {
            return milestoneRepository.findByProjectIdOrderByOrderIndexAsc(projectId);
        }
        ProjectTeam activeTeam = resolveActiveTeamForProject(projectId, user);
        if (activeTeam == null) {
            return milestoneRepository.findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(projectId, profile.getId());
        }
        Set<Long> memberProfileIds = collectTeamProfileIds(activeTeam, profile);
        return milestoneRepository.findByProjectIdOrderByOrderIndexAsc(projectId).stream()
                .filter(m -> (m.getTeam() != null && m.getTeam().getId().equals(activeTeam.getId()))
                        || (m.getTeam() == null && m.getStudentProfile() != null && memberProfileIds.contains(m.getStudentProfile().getId())))
                .collect(Collectors.toList());
    }

    public List<ProjectTask> resolveVisibleTasks(Long projectId, StudentProfile profile, User user) {
        if (profile == null) {
            return taskRepository.findByProjectIdOrderByDueDateAsc(projectId);
        }
        ProjectTeam activeTeam = resolveActiveTeamForProject(projectId, user);
        if (activeTeam == null) {
            return taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(projectId, profile.getId());
        }
        Set<Long> memberProfileIds = collectTeamProfileIds(activeTeam, profile);
        return taskRepository.findByProjectIdOrderByDueDateAsc(projectId).stream()
                .filter(t -> (t.getTeam() != null && t.getTeam().getId().equals(activeTeam.getId()))
                        || (t.getTeam() == null && t.getStudentProfile() != null && memberProfileIds.contains(t.getStudentProfile().getId())))
                .collect(Collectors.toList());
    }

    private Set<Long> collectTeamProfileIds(ProjectTeam team, StudentProfile currentProfile) {
        Set<Long> ids = new HashSet<>();
        if (currentProfile != null && currentProfile.getId() != null) {
            ids.add(currentProfile.getId());
        }
        if (team.getCreatedBy() != null && team.getCreatedBy().getStudentProfile() != null) {
            ids.add(team.getCreatedBy().getStudentProfile().getId());
        }
        if (teamMemberRepository != null) {
            for (TeamMember tm : teamMemberRepository.findByTeamIdOrderByCreatedAtAsc(team.getId())) {
                if (tm.getInvitationStatus() == TeamInviteStatus.ACTIVE && tm.getStudentProfile() != null) {
                    ids.add(tm.getStudentProfile().getId());
                }
            }
        }
        return ids;
    }

    private boolean isActiveTeamMember(ProjectTeam team, User user) {
        if (team == null || teamMemberRepository == null) return false;
        return teamMemberRepository.findByTeamIdAndUserId(team.getId(), user.getId())
                .map(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE)
                .orElse(false);
    }

    private Optional<TeamMember> findActiveTeamMemberForWork(ProjectTeam explicitTeam, Long projectId, StudentProfile ownerProfile, User user) {
        if (teamMemberRepository == null || user == null) return Optional.empty();
        if (explicitTeam != null) {
            return teamMemberRepository.findByTeamIdAndUserId(explicitTeam.getId(), user.getId())
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE);
        }
        if (projectId == null) return Optional.empty();
        ProjectTeam activeTeam = resolveActiveTeamForProject(projectId, user);
        if (activeTeam == null) return Optional.empty();
        Set<Long> memberProfileIds = collectTeamProfileIds(activeTeam, null);
        if (ownerProfile != null && memberProfileIds.contains(ownerProfile.getId())) {
            return teamMemberRepository.findByTeamIdAndUserId(activeTeam.getId(), user.getId())
                    .filter(m -> m.getInvitationStatus() == TeamInviteStatus.ACTIVE);
        }
        return Optional.empty();
    }

    private void validateMilestoneOwnership(ProjectMilestone milestone, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile profile = resolveStudentProfile(user);
        if (milestone.getStudentProfile().getId().equals(profile.getId())) return;
        Optional<TeamMember> tm = findActiveTeamMemberForWork(
                milestone.getTeam(),
                milestone.getProject() != null ? milestone.getProject().getId() : null,
                milestone.getStudentProfile(),
                user);
        if (tm.isPresent()) {
            TeamRole role = tm.get().getTeamRole();
            if (role == TeamRole.LEAD || role == TeamRole.DEVELOPER || role == TeamRole.TESTER
                    || (milestone.getAssignedTo() != null && milestone.getAssignedTo().getId().equals(user.getId()))) {
                return;
            }
            throw new AccessDeniedException("Your team role is read-only for unassigned milestone updates.");
        }
        throw new AccessDeniedException("Access denied: You do not own milestone " + milestone.getId());
    }

    private void validateMilestoneAccess(ProjectMilestone milestone, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile profile = resolveStudentProfile(user);
        if (milestone.getStudentProfile().getId().equals(profile.getId())) return;
        if (findActiveTeamMemberForWork(
                milestone.getTeam(),
                milestone.getProject() != null ? milestone.getProject().getId() : null,
                milestone.getStudentProfile(),
                user).isPresent()) return;
        if (milestone.getProject() != null && Boolean.TRUE.equals(milestone.getProject().getIsCatalog())) return;
        throw new AccessDeniedException("Access denied: You do not have access to milestone " + milestone.getId());
    }

    private void validateTaskOwnership(ProjectTask task, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile profile = resolveStudentProfile(user);
        if (task.getStudentProfile().getId().equals(profile.getId())) return;
        if (task.getAssignedTo() != null && task.getAssignedTo().getId().equals(user.getId())) return;
        Optional<TeamMember> tm = findActiveTeamMemberForWork(
                task.getTeam(),
                task.getProject() != null ? task.getProject().getId() : null,
                task.getStudentProfile(),
                user);
        if (tm.isPresent()) {
            TeamRole role = tm.get().getTeamRole();
            if (role == TeamRole.LEAD || role == TeamRole.DEVELOPER || role == TeamRole.TESTER) {
                return;
            }
            throw new AccessDeniedException("Your team role is read-only for unassigned task updates.");
        }
        throw new AccessDeniedException("Access denied: You do not own task " + task.getId());
    }

    private void validateTaskAccess(ProjectTask task, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile profile = resolveStudentProfile(user);
        if (task.getStudentProfile().getId().equals(profile.getId())) return;
        if (findActiveTeamMemberForWork(
                task.getTeam(),
                task.getProject() != null ? task.getProject().getId() : null,
                task.getStudentProfile(),
                user).isPresent()) return;
        if (task.getProject() != null && Boolean.TRUE.equals(task.getProject().getIsCatalog())) return;
        throw new AccessDeniedException("Access denied: You do not have access to task " + task.getId());
    }

    private MilestoneResponse mapToMilestoneResponse(ProjectMilestone m, boolean includeTasks) {
        MilestoneResponse res = new MilestoneResponse();
        res.setId(m.getId());
        res.setProjectId(m.getProject().getId());
        res.setProjectTitle(m.getProject().getTitle());
        res.setTitle(m.getTitle());
        res.setDescription(m.getDescription());
        res.setOrderIndex(m.getOrderIndex());
        res.setStartDate(m.getStartDate());
        res.setDueDate(m.getDueDate());
        res.setDueDateStatus(computeMilestoneDueDateStatus(m));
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

        List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(m.getId());
        res.setTaskCount(tasks.size());
        res.setCompletedTaskCount((int) tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count());

        if (includeTasks) {
            res.setTasks(tasks.stream().map(this::mapToTaskResponse).collect(Collectors.toList()));
        }

        return res;
    }

    private TaskResponse mapToTaskResponse(ProjectTask t) {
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
        res.setDueDateStatus(computeTaskDueDateStatus(t));
        res.setEstimatedHours(t.getEstimatedHours());
        res.setActualHours(t.getActualHours());
        res.setIsBlocked(t.getIsBlocked());
        res.setBlockerReason(t.getBlockerReason());
        res.setCompletionNotes(t.getCompletionNotes());
        res.setCompletedAt(t.getCompletedAt());
        res.setOverdue(t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now()));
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

    private String computeMilestoneDueDateStatus(ProjectMilestone m) {
        if (m.getDueDate() == null) {
            return "no due date";
        }
        if (m.getStatus() == MilestoneStatus.COMPLETED) {
            return "COMPLETED";
        }
        if (m.getStatus() == MilestoneStatus.DELAYED || m.getDueDate().isBefore(LocalDate.now())) {
            return "OVERDUE";
        }
        return "ON_TRACK";
    }

    private String computeTaskDueDateStatus(ProjectTask t) {
        if (t.getDueDate() == null) {
            return "no due date";
        }
        if (t.getStatus() == TaskStatus.COMPLETED) {
            return "COMPLETED";
        }
        if (t.getDueDate().isBefore(LocalDate.now())) {
            return "OVERDUE";
        }
        return "ON_TRACK";
    }

    private TaskEffortLogResponse mapToEffortLogResponse(TaskEffortLog l) {
        TaskEffortLogResponse res = new TaskEffortLogResponse();
        res.setId(l.getId());
        res.setTaskId(l.getTask().getId());
        res.setTaskTitle(l.getTask().getTitle());
        res.setHoursSpent(l.getHoursSpent());
        res.setLogDate(l.getLogDate());
        res.setDescription(l.getDescription());
        if (l.getStudentProfile() != null && l.getStudentProfile().getUser() != null) {
            User logger = l.getStudentProfile().getUser();
            res.setLoggedByUserId(logger.getId());
            res.setLoggedByUsername(logger.getUsername());
            res.setLoggedByName(logger.getName() != null ? logger.getName() : logger.getUsername());
        }
        res.setCreatedAt(l.getCreatedAt());
        return res;
    }

    private String validateTaskTitle(String rawTitle, boolean required) {
        if (rawTitle == null || rawTitle.isBlank()) {
            if (required) {
                throw new BadRequestException("Title is required");
            }
            return null;
        }
        String trimmed = rawTitle.trim();
        if (trimmed.length() > 200) {
            throw new BadRequestException("Task title must not exceed 200 characters");
        }
        return trimmed;
    }
}
