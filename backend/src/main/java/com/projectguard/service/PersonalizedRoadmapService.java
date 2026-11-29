package com.projectguard.service;

import com.projectguard.dto.effort.EffortEstimationResponse;
import com.projectguard.dto.effort.PhaseEffortItemDto;
import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.TaskResponse;
import com.projectguard.dto.roadmap.RoadmapGenerationRequest;
import com.projectguard.dto.roadmap.RoadmapRecalculationResponse;
import com.projectguard.dto.roadmap.RoadmapResponse;
import com.projectguard.dto.techvalidation.TechItemValidationDto;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.MilestoneStatus;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.TaskPriority;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class PersonalizedRoadmapService {

    private static final Logger log = LoggerFactory.getLogger(PersonalizedRoadmapService.class);

    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectTaskRepository taskRepository;
    private final TaskEffortLogRepository effortLogRepository;
    private final TechStackValidationService techStackValidationService;
    private final EffortEstimationService effortEstimationService;
    private final ProjectExecutionService executionService;

    public PersonalizedRoadmapService(ProjectRepository projectRepository,
                                      StudentProfileRepository studentProfileRepository,
                                      UserRepository userRepository,
                                      ProjectMilestoneRepository milestoneRepository,
                                      ProjectTaskRepository taskRepository,
                                      TaskEffortLogRepository effortLogRepository,
                                      TechStackValidationService techStackValidationService,
                                      EffortEstimationService effortEstimationService,
                                      ProjectExecutionService executionService) {
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
        this.effortLogRepository = effortLogRepository;
        this.techStackValidationService = techStackValidationService;
        this.effortEstimationService = effortEstimationService;
        this.executionService = executionService;
    }

    /**
     * Generates or retrieves a personalized engineering roadmap for the project,
     * powered by Phase 13 Tech Validation and Phase 14 Effort Estimation,
     * and strictly integrated into Phase 11 Milestones and Tasks.
     */
    public RoadmapResponse generateOrGetRoadmap(String username, Long projectId, RoadmapGenerationRequest request) {
        User user = getUser(username);

        // Admin GET: skip profile resolution — return read-only view of project milestones
        boolean isAdminGet = (user.getRole() == Role.ADMIN) && (request == null || !request.isRegenerateExisting());
        if (isAdminGet) {
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
            return buildAdminRoadmapResponse(username, project);
        }

        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        LocalDate startDate = (request != null && request.getStartDate() != null) ? request.getStartDate() : LocalDate.now();
        boolean regenerate = request != null && request.isRegenerateExisting();

        List<ProjectMilestone> existingMilestones = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), profile.getId());

        if (existingMilestones.isEmpty() || regenerate) {
            if (regenerate && !existingMilestones.isEmpty()) {
                // Remove existing uncompleted milestones and tasks to regenerate clean roadmap
                for (ProjectMilestone m : existingMilestones) {
                    List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(m.getId());
                    taskRepository.deleteAll(tasks);
                }
                milestoneRepository.deleteAll(existingMilestones);
            }
            createPersonalizedRoadmap(username, project, profile, startDate);
        }

        return buildRoadmapResponse(username, project, profile);
    }

    /**
     * Recalculates the roadmap schedule dynamically based on overdue tasks,
     * blocker logs, and logged effort variance.
     */
    public RoadmapRecalculationResponse recalculateRoadmapSchedule(String username, Long projectId) {
        User user = getUser(username);
        StudentProfile profile = resolveStudentProfile(user);
        Project project = getAuthorizedProject(projectId, profile, user);

        List<ProjectMilestone> milestones = milestoneRepository
                .findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(project.getId(), profile.getId());

        int overdueTasksCount = 0;
        int blockedTasksCount = 0;
        int maxOverdueDays = 0;
        LocalDate today = LocalDate.now();

        for (ProjectMilestone m : milestones) {
            List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(m.getId());
            for (ProjectTask t : tasks) {
                if (Boolean.TRUE.equals(t.getIsBlocked())) {
                    blockedTasksCount++;
                }
                if (t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(today)) {
                    overdueTasksCount++;
                    int days = (int) (today.toEpochDay() - t.getDueDate().toEpochDay());
                    if (days > maxOverdueDays) {
                        maxOverdueDays = days;
                    }
                }
            }
        }

        int scheduleVarianceDays = Math.max(0, maxOverdueDays + (blockedTasksCount * 2));
        int recalculatedMilestones = 0;

        if (scheduleVarianceDays > 0) {
            // Shift future upcoming milestones
            for (ProjectMilestone m : milestones) {
                if (m.getStatus() != MilestoneStatus.COMPLETED) {
                    if (m.getStartDate() != null) {
                        m.setStartDate(m.getStartDate().plusDays(scheduleVarianceDays));
                    }
                    if (m.getDueDate() != null) {
                        m.setDueDate(m.getDueDate().plusDays(scheduleVarianceDays));
                    }
                    if (m.getStatus() == MilestoneStatus.UPCOMING && m.getStartDate() != null && m.getStartDate().isBefore(today)) {
                        m.setStatus(MilestoneStatus.IN_PROGRESS);
                    }
                    milestoneRepository.save(m);
                    recalculatedMilestones++;

                    // Shift incomplete tasks
                    List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(m.getId());
                    for (ProjectTask t : tasks) {
                        if (t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null) {
                            t.setDueDate(t.getDueDate().plusDays(scheduleVarianceDays));
                            taskRepository.save(t);
                        }
                    }
                }
            }
        }

        RoadmapRecalculationResponse resp = new RoadmapRecalculationResponse();
        resp.setProjectId(project.getId());
        resp.setScheduleVarianceDays(scheduleVarianceDays);
        resp.setRecalculatedMilestonesCount(recalculatedMilestones);
        resp.setOverdueTasksCount(overdueTasksCount);
        resp.setBlockedTasksCount(blockedTasksCount);

        LocalDate currentEnd = milestones.isEmpty() ? today : milestones.get(milestones.size() - 1).getDueDate();
        resp.setOriginalCompletionDate(currentEnd.minusDays(scheduleVarianceDays));
        resp.setNewProjectedCompletionDate(currentEnd);

        if (scheduleVarianceDays == 0) {
            resp.setRecalculationNotes("Roadmap is currently ON TRACK. No schedule adjustments needed.");
        } else {
            resp.setRecalculationNotes(String.format("Roadmap adjusted by +%d days due to %d overdue task(s) and %d blocked task(s). Future milestone deadlines have been realigned.",
                    scheduleVarianceDays, overdueTasksCount, blockedTasksCount));
        }

        return resp;
    }

    private void createPersonalizedRoadmap(String username, Project project, StudentProfile profile, LocalDate startDate) {
        // 1. Run Phase 13 Tech Validation
        TechValidationResponse techVal = techStackValidationService.validateProjectTechStack(username, project.getId(), null);
        String primaryTechs = techVal.getTechnologies().stream()
                .map(TechItemValidationDto::getTechnologyName)
                .limit(4)
                .collect(Collectors.joining(", "));

        // 2. Run Phase 14 Effort Estimation
        EffortEstimationResponse estimation = effortEstimationService.calculateEffortEstimation(username, project.getId(), null);
        double totalWeeks = estimation.getEstimatedDurationWeeks() != null ? estimation.getEstimatedDurationWeeks() : 8.0;

        // Distribute 6 Milestones proportionally across total duration
        double[] weekSplits = { 0.15, 0.15, 0.25, 0.25, 0.12, 0.08 }; // sum = 1.00
        String[] titles = {
                "Milestone 1: Requirements Analysis & Technical Research",
                "Milestone 2: System Architecture & Database Design",
                "Milestone 3: Core Backend Services & API Implementation",
                "Milestone 4: Frontend UI & Client Integration",
                "Milestone 5: Automated Testing, QA & Security Hardening",
                "Milestone 6: Production Deployment, CI/CD & Panel Presentation"
        };
        String[] deliverables = {
                "Approved SRS document, technical feasibility review, setup repository & tooling.",
                "ER diagrams, relational schema migrations, API DTO specifications, and wireframes.",
                "Working REST controllers, persistence services, business logic, and security/JWT.",
                "Responsive web views, state management, form validations, and live backend integration.",
                "Unit and integration test suites, automated regression pass, security input sanitization.",
                "Production build, containerized deployment, project report, and panel presentation slides."
        };

        LocalDate currentStart = startDate;
        for (int i = 0; i < 6; i++) {
            int durationDays = (int) Math.max(7, Math.round(totalWeeks * weekSplits[i] * 7.0));
            LocalDate currentDue = currentStart.plusDays(durationDays);

            ProjectMilestone milestone = new ProjectMilestone();
            milestone.setProject(project);
            milestone.setStudentProfile(profile);
            milestone.setTitle(titles[i]);
            milestone.setDescription(String.format("Execution phase for %s utilizing %s.", titles[i], primaryTechs));
            milestone.setOrderIndex(i + 1);
            milestone.setStartDate(currentStart);
            milestone.setDueDate(currentDue);
            milestone.setCompletionPercentage(0.0);
            milestone.setStatus(i == 0 ? MilestoneStatus.IN_PROGRESS : MilestoneStatus.UPCOMING);
            milestone.setDeliverables(deliverables[i]);

            ProjectMilestone savedMs = milestoneRepository.save(milestone);

            // Populate tasks under milestone
            createDefaultTasksForMilestone(savedMs, project, profile, currentStart, currentDue, i + 1, primaryTechs, estimation);

            currentStart = currentDue.plusDays(1);
        }
    }

    private void createDefaultTasksForMilestone(ProjectMilestone ms, Project project, StudentProfile profile,
                                                LocalDate start, LocalDate due, int milestoneIndex,
                                                String primaryTechs, EffortEstimationResponse estimation) {
        List<ProjectTask> tasks = new ArrayList<>();
        int daysBetween = (int) Math.max(3, due.toEpochDay() - start.toEpochDay());
        LocalDate midDate = start.plusDays(daysBetween / 2);

        switch (milestoneIndex) {
            case 1 -> {
                tasks.add(buildTask(ms, project, profile, "Decompose Functional Requirements & Use Cases",
                        "Extract and document granular use cases, acceptance criteria, and edge cases.",
                        TaskPriority.HIGH, start, midDate, 12.0, "REQUIREMENTS", "System Analysis"));
                tasks.add(buildTask(ms, project, profile, "Configure Development Environment & Core Stack",
                        "Initialize Git repository, configure build tooling and verify dependencies for " + primaryTechs + ".",
                        TaskPriority.MEDIUM, midDate, due, 10.0, "RESEARCH_DESIGN", primaryTechs));
            }
            case 2 -> {
                tasks.add(buildTask(ms, project, profile, "Design Relational Schema & Entity Relationships",
                        "Define JPA entities, foreign key constraints, indexes, and write migration scripts.",
                        TaskPriority.HIGH, start, midDate, 14.0, "DATABASE", "SQL, JPA/Hibernate"));
                tasks.add(buildTask(ms, project, profile, "Specify REST API Contracts & DTOs",
                        "Design request/response payloads, endpoint schemas, and status code conventions.",
                        TaskPriority.MEDIUM, midDate, due, 12.0, "RESEARCH_DESIGN", "REST, JSON"));
            }
            case 3 -> {
                tasks.add(buildTask(ms, project, profile, "Implement Core Business Logic & Repositories",
                        "Develop backend domain services, Spring Data repositories, and transactional operations.",
                        TaskPriority.HIGH, start, midDate, 22.0, "BACKEND", primaryTechs));
                tasks.add(buildTask(ms, project, profile, "Implement Authentication & Role Access Controls",
                        "Integrate JWT filter, password encryption, and protect endpoints with role checks.",
                        TaskPriority.HIGH, midDate, due, 16.0, "BACKEND", "JWT, Spring Security"));
            }
            case 4 -> {
                tasks.add(buildTask(ms, project, profile, "Build Responsive UI Pages & Navigation",
                        "Implement modern responsive layouts, component hierarchy, and client routing.",
                        TaskPriority.HIGH, start, midDate, 20.0, "FRONTEND", "React, Tailwind CSS"));
                tasks.add(buildTask(ms, project, profile, "Integrate Frontend Client with Backend REST APIs",
                        "Connect Axios API service, handle loading states, success toasts, and error alerts.",
                        TaskPriority.MEDIUM, midDate, due, 18.0, "FRONTEND", "REST Integration"));
            }
            case 5 -> {
                tasks.add(buildTask(ms, project, profile, "Develop Automated Unit & Integration Tests",
                        "Write JUnit 5, Mockito, and regression tests ensuring zero broken contracts.",
                        TaskPriority.HIGH, start, midDate, 15.0, "TESTING_QA", "JUnit, Mockito"));
                tasks.add(buildTask(ms, project, profile, "Perform Security Hardening & Edge-Case QA",
                        "Audit input validations, boundary constraints, and error sanitization.",
                        TaskPriority.MEDIUM, midDate, due, 12.0, "TESTING_QA", "Security QA"));
            }
            case 6 -> {
                tasks.add(buildTask(ms, project, profile, "Execute Production Build & Deployment Pipeline",
                        "Run production bundling, verify container configuration, and validate health checks.",
                        TaskPriority.HIGH, start, midDate, 10.0, "DEPLOYMENT", "CI/CD, Build"));
                tasks.add(buildTask(ms, project, profile, "Finalize Technical Documentation & Presentation",
                        "Compile architecture documentation, user guide, and demo slide deck.",
                        TaskPriority.MEDIUM, midDate, due, 8.0, "DEPLOYMENT", "Documentation"));
            }
        }

        taskRepository.saveAll(tasks);
    }

    private ProjectTask buildTask(ProjectMilestone ms, Project project, StudentProfile profile,
                                  String title, String desc, TaskPriority priority,
                                  LocalDate start, LocalDate due, Double hours,
                                  String phaseCategory, String requiredSkills) {
        ProjectTask t = new ProjectTask();
        t.setMilestone(ms);
        t.setProject(project);
        t.setStudentProfile(profile);
        t.setTitle(title);
        t.setDescription(desc);
        t.setPriority(priority);
        t.setStatus(TaskStatus.NOT_STARTED);
        t.setStartDate(start);
        t.setDueDate(due);
        t.setEstimatedHours(hours);
        t.setActualHours(0.0);
        t.setIsBlocked(false);
        t.setPhaseCategory(phaseCategory);
        t.setRequiredSkills(requiredSkills);
        return t;
    }

    private RoadmapResponse buildAdminRoadmapResponse(String username, Project project) {
        // Admin view: aggregate all milestones/tasks across all students for this project
        List<MilestoneResponse> milestoneResponses = executionService.getProjectMilestones(username, project.getId());
        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByDueDateAsc(project.getId());

        int totalTasks = allTasks.size();
        long completedTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        double totalEstHours = allTasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        double totalActHours = allTasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();
        double completionPct = totalTasks > 0 ? Math.round(((double) completedTasks / totalTasks) * 1000.0) / 10.0 : 0.0;

        LocalDate startDate = milestoneResponses.isEmpty() ? LocalDate.now() : milestoneResponses.get(0).getStartDate();
        LocalDate endDate = milestoneResponses.isEmpty() ? LocalDate.now().plusWeeks(8)
                : milestoneResponses.get(milestoneResponses.size() - 1).getDueDate();

        RoadmapResponse resp = new RoadmapResponse();
        resp.setProjectId(project.getId());
        resp.setProjectTitle(project.getTitle());
        resp.setTotalMilestones(milestoneResponses.size());
        resp.setTotalTasks(totalTasks);
        resp.setTotalEstimatedHours(Math.round(totalEstHours * 10.0) / 10.0);
        resp.setTotalLoggedHours(Math.round(totalActHours * 10.0) / 10.0);
        resp.setCompletionPercentage(completionPct);
        resp.setOverallStatus(completionPct >= 100.0 ? "COMPLETED" : "ON_TRACK");
        resp.setStartDate(startDate);
        resp.setProjectedCompletionDate(endDate);
        resp.setSummary(String.format("Admin view: %d milestones, %d tasks, %.0f estimated hours. Status: %.1f%% complete.",
                milestoneResponses.size(), totalTasks, totalEstHours, completionPct));
        resp.setMilestones(milestoneResponses);
        resp.setGeneratedAt(LocalDateTime.now());
        return resp;
    }

    private RoadmapResponse buildRoadmapResponse(String username, Project project, StudentProfile profile) {
        List<MilestoneResponse> milestoneResponses = executionService.getProjectMilestones(username, project.getId());
        List<ProjectTask> allTasks = taskRepository.findByProjectIdAndStudentProfileId(project.getId(), profile.getId());

        int totalTasks = allTasks.size();
        long completedTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        double totalEstHours = allTasks.stream().mapToDouble(t -> t.getEstimatedHours() != null ? t.getEstimatedHours() : 0.0).sum();
        double totalActHours = allTasks.stream().mapToDouble(t -> t.getActualHours() != null ? t.getActualHours() : 0.0).sum();

        double completionPercentage = totalTasks > 0
                ? Math.round(((double) completedTasks / totalTasks) * 1000.0) / 10.0
                : 0.0;

        LocalDate startDate = milestoneResponses.isEmpty() ? LocalDate.now() : milestoneResponses.get(0).getStartDate();
        LocalDate endDate = milestoneResponses.isEmpty() ? LocalDate.now().plusWeeks(8) : milestoneResponses.get(milestoneResponses.size() - 1).getDueDate();

        boolean hasOverdue = allTasks.stream().anyMatch(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now()));
        boolean hasBlocked = allTasks.stream().anyMatch(t -> Boolean.TRUE.equals(t.getIsBlocked()));

        String overallStatus = "ON_TRACK";
        if (completionPercentage >= 100.0) {
            overallStatus = "COMPLETED";
        } else if (hasBlocked) {
            overallStatus = "AT_RISK";
        } else if (hasOverdue) {
            overallStatus = "DELAYED";
        }

        // Find next actionable task
        TaskResponse nextTask = null;
        Optional<ProjectTask> inProgress = allTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS)
                .findFirst();
        if (inProgress.isPresent()) {
            nextTask = mapToTaskResponse(inProgress.get());
        } else {
            Optional<ProjectTask> notStarted = allTasks.stream()
                    .filter(t -> t.getStatus() == TaskStatus.NOT_STARTED)
                    .findFirst();
            if (notStarted.isPresent()) {
                nextTask = mapToTaskResponse(notStarted.get());
            }
        }

        RoadmapResponse resp = new RoadmapResponse();
        resp.setProjectId(project.getId());
        resp.setProjectTitle(project.getTitle());
        resp.setTotalMilestones(milestoneResponses.size());
        resp.setTotalTasks(totalTasks);
        resp.setTotalEstimatedHours(Math.round(totalEstHours * 10.0) / 10.0);
        resp.setTotalLoggedHours(Math.round(totalActHours * 10.0) / 10.0);
        resp.setCompletionPercentage(completionPercentage);
        resp.setOverallStatus(overallStatus);
        resp.setStartDate(startDate);
        resp.setProjectedCompletionDate(endDate);
        resp.setSummary(String.format("Engineering roadmap consists of %d milestones and %d tasks totaling %.0f estimated hours. Current status: %s (%.1f%% complete).",
                milestoneResponses.size(), totalTasks, totalEstHours, overallStatus, completionPercentage));
        resp.setNextActionableTask(nextTask);
        resp.setMilestones(milestoneResponses);
        resp.setGeneratedAt(LocalDateTime.now());

        return resp;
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
        return res;
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private StudentProfile resolveStudentProfile(User user) {
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No student profile found for: " + user.getUsername()));
    }

    private Project getAuthorizedProject(Long projectId, StudentProfile profile, User user) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        if (user.getRole() == Role.ADMIN) return project;
        if (Boolean.TRUE.equals(project.getIsCatalog())) return project;
        if (project.getStudentProfile() != null && project.getStudentProfile().getId().equals(profile.getId())) return project;

        throw new AccessDeniedException("Access denied: You do not own project " + projectId);
    }
}
