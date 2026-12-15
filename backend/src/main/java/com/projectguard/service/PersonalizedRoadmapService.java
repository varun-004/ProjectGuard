package com.projectguard.service;

import com.projectguard.dto.effort.EffortEstimationRequest;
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
import com.projectguard.entity.enums.TeamInviteStatus;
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

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private TeamMemberRepository teamMemberRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProjectRequirementRepository projectRequirementRepository;

    private enum RoadmapDomainKind {
        AI_ML_DATA,
        IOT_EMBEDDED,
        MOBILE,
        CYBER_SECURITY,
        ENGINEERING_CORE,
        WEB_CLOUD,
        GENERIC
    }

    private record TaskTemplate(String title, String description, TaskPriority priority, String phaseCategory, String requiredSkills) {}

    private record DomainBlueprint(
            RoadmapDomainKind kind,
            String label,
            String[] titles,
            String[] deliverables,
            List<List<TaskTemplate>> milestoneTasks
    ) {}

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

        List<ProjectMilestone> existingMilestones = executionService.resolveVisibleMilestones(project.getId(), profile, user);

        if (existingMilestones.isEmpty() || regenerate) {
            if (regenerate && !existingMilestones.isEmpty()) {
                // Remove existing milestones and tasks to regenerate clean roadmap
                for (ProjectMilestone m : existingMilestones) {
                    List<ProjectTask> tasks = taskRepository.findByMilestoneIdOrderByDueDateAsc(m.getId());
                    taskRepository.deleteAll(tasks);
                }
                milestoneRepository.deleteAll(existingMilestones);
            }
            createPersonalizedRoadmap(username, project, profile, startDate, user);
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

        List<ProjectMilestone> milestones = executionService.resolveVisibleMilestones(project.getId(), profile, user);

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

    private void createPersonalizedRoadmap(String username, Project project, StudentProfile profile, LocalDate startDate, User user) {
        // 1. Run Phase 13 Tech Validation and inspect project's stored stack + requirements
        TechValidationResponse techVal = techStackValidationService.validateProjectTechStack(username, project.getId(), null);
        String projectStack = project.getProjectTechnologies() != null && !project.getProjectTechnologies().isEmpty()
                ? project.getProjectTechnologies().stream()
                        .map(pt -> pt.getTechnology() != null ? pt.getTechnology().getName() : null)
                        .filter(Objects::nonNull)
                        .distinct()
                        .limit(4)
                        .collect(Collectors.joining(", "))
                : "";
        String primaryTechs = !projectStack.isBlank()
                ? projectStack
                : techVal.getTechnologies().stream()
                        .map(TechItemValidationDto::getTechnologyName)
                        .filter(Objects::nonNull)
                        .limit(4)
                        .collect(Collectors.joining(", "));
        if (primaryTechs.isBlank()) {
            primaryTechs = "project technologies";
        }

        List<ProjectRequirement> requirements = projectRequirementRepository != null
                ? projectRequirementRepository.findEffectiveRequirements(project.getId(), profile.getId())
                : List.of();
        DomainBlueprint blueprint = buildDomainBlueprint(project, primaryTechs, requirements);

        // 2. Reuse existing Phase 14 Effort Estimation if present, otherwise calculate now
        EffortEstimationResponse estimation = effortEstimationService
                .findLatestEffortEstimation(username, project.getId())
                .orElseGet(() -> {
                    EffortEstimationRequest estReq = new EffortEstimationRequest();
                    estReq.setStartDate(startDate);
                    return effortEstimationService.calculateEffortEstimation(username, project.getId(), estReq);
                });
        double totalWeeks = estimation.getEstimatedDurationWeeks() != null ? estimation.getEstimatedDurationWeeks() : 8.0;
        double targetTotalHours = (estimation.getTotalEstimatedHours() != null && estimation.getTotalEstimatedHours() > 0)
                ? estimation.getTotalEstimatedHours()
                : 120.0;

        // Distribute 6 Milestones proportionally across total duration and effort budget
        double[] weekSplits = { 0.15, 0.15, 0.25, 0.25, 0.12, 0.08 }; // sum = 1.00
        long totalSpanDays = Math.max(28L, Math.round(totalWeeks * 7.0));
        double[] milestoneHourBudgets = new double[6];
        double assignedHoursSum = 0.0;
        for (int i = 0; i < 6; i++) {
            if (i < 5) {
                milestoneHourBudgets[i] = Math.round(targetTotalHours * weekSplits[i] * 10.0) / 10.0;
                assignedHoursSum += milestoneHourBudgets[i];
            } else {
                milestoneHourBudgets[i] = Math.max(1.0, Math.round((targetTotalHours - assignedHoursSum) * 10.0) / 10.0);
            }
        }

        LocalDate currentStart = startDate;
        double cumulativeWeight = 0.0;
        for (int i = 0; i < 6; i++) {
            cumulativeWeight += weekSplits[i];
            LocalDate currentDue = (i == 5)
                    ? startDate.plusDays(totalSpanDays)
                    : startDate.plusDays(Math.max(i + 1L, Math.round(totalSpanDays * cumulativeWeight)));
            if (!currentDue.isAfter(currentStart)) {
                currentDue = currentStart.plusDays(3);
            }

            ProjectTeam activeTeam = executionService.resolveActiveTeamForProject(project.getId(), user);

            ProjectMilestone milestone = new ProjectMilestone();
            milestone.setProject(project);
            milestone.setStudentProfile(profile);
            milestone.setTeam(activeTeam);
            milestone.setTitle(blueprint.titles()[i]);
            milestone.setDescription(String.format("%s phase for %s utilizing %s.",
                    blueprint.label(), project.getTitle(), primaryTechs));
            milestone.setOrderIndex(i + 1);
            milestone.setStartDate(currentStart);
            milestone.setDueDate(currentDue);
            milestone.setCompletionPercentage(0.0);
            milestone.setStatus(i == 0 ? MilestoneStatus.IN_PROGRESS : MilestoneStatus.UPCOMING);
            milestone.setDeliverables(blueprint.deliverables()[i]);

            ProjectMilestone savedMs = milestoneRepository.save(milestone);

            // Populate tasks under milestone proportioned strictly to milestoneHourBudgets[i]
            createDefaultTasksForMilestone(savedMs, project, profile, currentStart, currentDue, i, blueprint, milestoneHourBudgets[i]);

            currentStart = currentDue.plusDays(1);
        }
    }

    private void createDefaultTasksForMilestone(ProjectMilestone ms, Project project, StudentProfile profile,
                                                LocalDate start, LocalDate due, int milestoneZeroIndex,
                                                DomainBlueprint blueprint, double milestoneBudgetHours) {
        List<ProjectTask> tasks = new ArrayList<>();
        int daysBetween = (int) Math.max(3, due.toEpochDay() - start.toEpochDay());
        LocalDate midDate = start.plusDays(daysBetween / 2);
        double firstHours = Math.round(milestoneBudgetHours * 0.55 * 10.0) / 10.0;
        double secondHours = Math.max(0.5, Math.round((milestoneBudgetHours - firstHours) * 10.0) / 10.0);

        List<TaskTemplate> pair = blueprint.milestoneTasks().get(milestoneZeroIndex);
        if (pair.size() >= 1) {
            TaskTemplate t1 = pair.get(0);
            tasks.add(buildTask(ms, project, profile, t1.title(), t1.description(), t1.priority(),
                    start, midDate, firstHours, t1.phaseCategory(), t1.requiredSkills()));
        }
        if (pair.size() >= 2) {
            TaskTemplate t2 = pair.get(1);
            tasks.add(buildTask(ms, project, profile, t2.title(), t2.description(), t2.priority(),
                    midDate, due, secondHours, t2.phaseCategory(), t2.requiredSkills()));
        }

        ProjectTeam activeTeam = ms.getTeam();
        for (ProjectTask task : tasks) {
            task.setTeam(activeTeam);
        }
        taskRepository.saveAll(tasks);
    }

    private RoadmapDomainKind resolveDomainKind(Project project) {
        if (project.getDomain() == null || project.getDomain().getName() == null || project.getDomain().getName().isBlank()) {
            return RoadmapDomainKind.GENERIC;
        }
        String d = project.getDomain().getName().toLowerCase();
        if (d.contains("ai") || d.contains("ml") || d.contains("machine learning") || d.contains("data")
                || d.contains("deep learning") || d.contains("nlp") || d.contains("vision")) {
            return RoadmapDomainKind.AI_ML_DATA;
        }
        if (d.contains("iot") || d.contains("embedded") || d.contains("hardware") || d.contains("robotics")
                || d.contains("edge") || d.contains("sensor")) {
            return RoadmapDomainKind.IOT_EMBEDDED;
        }
        if (d.contains("mobile") || d.contains("android") || d.contains("ios") || d.contains("flutter")) {
            return RoadmapDomainKind.MOBILE;
        }
        if (d.contains("cyber") || d.contains("security") || d.contains("blockchain") || d.contains("forensic")) {
            return RoadmapDomainKind.CYBER_SECURITY;
        }
        if (d.contains("mechanical") || d.contains("civil") || d.contains("electrical") || d.contains("power") || d.contains("cad")) {
            return RoadmapDomainKind.ENGINEERING_CORE;
        }
        return RoadmapDomainKind.WEB_CLOUD;
    }

    private DomainBlueprint buildDomainBlueprint(Project project, String primaryTechs, List<ProjectRequirement> requirements) {
        RoadmapDomainKind kind = resolveDomainKind(project);
        String domainName = project.getDomain() != null && project.getDomain().getName() != null
                ? project.getDomain().getName().trim()
                : "Unspecified Domain";
        String req1 = requirements.size() > 0 && requirements.get(0).getTitle() != null && !requirements.get(0).getTitle().isBlank()
                ? requirements.get(0).getTitle().trim()
                : "Core System Capabilities";
        String req2 = requirements.size() > 1 && requirements.get(1).getTitle() != null && !requirements.get(1).getTitle().isBlank()
                ? requirements.get(1).getTitle().trim()
                : "Monitoring, Validation & User Flows";
        String reqSummary = requirements.isEmpty()
                ? "project problem statement"
                : requirements.stream().map(ProjectRequirement::getTitle).filter(Objects::nonNull).limit(3).collect(Collectors.joining("; "));

        return switch (kind) {
            case AI_ML_DATA -> new DomainBlueprint(
                    kind,
                    domainName + " (AI/ML & Data)",
                    new String[]{
                            "Milestone 1: Problem Framing, Dataset Sourcing & Data Contract",
                            "Milestone 2: Exploratory Data Analysis & Feature Pipeline",
                            "Milestone 3: Baseline & Candidate Model Training",
                            "Milestone 4: Model Evaluation, Inference API & Dashboard",
                            "Milestone 5: Leakage Audit, Drift Checks & Robustness QA",
                            "Milestone 6: Model Packaging, Documentation & Panel Defense"
                    },
                    new String[]{
                            "Verified dataset provenance, schema contract, and scope covering: " + reqSummary + ".",
                            "Cleaning scripts, leakage-safe train/test splits, and feature preprocessing pipeline in " + primaryTechs + ".",
                            "Reproducible baseline and candidate ML models trained for " + req1 + ".",
                            "Model inference service, metric comparison views, and integration for " + req2 + ".",
                            "Cross-validation stability checks, confusion matrix error analysis, and data leakage tests.",
                            "Saved serialized model artifacts, reproducibility guide, and viva presentation deck."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Audit Dataset Provenance & Feature Schema", "Verify source records, class balance, and target definitions for " + reqSummary + ".", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Set Up ML Experiment Environment (" + primaryTechs + ")", "Configure Python/notebook environment, dependency lockfile, and experiment tracking.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Build Leakage-Safe Preprocessing & Split Pipeline", "Separate training and holdout splits cleanly; handle missing values and encoding.", TaskPriority.HIGH, "DATABASE", primaryTechs),
                                    new TaskTemplate("Execute Exploratory Analysis & Feature Engineering", "Measure feature distributions and target correlations using " + primaryTechs + ".", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "EDA, Feature Engineering")
                            ),
                            List.of(
                                    new TaskTemplate("Train Baseline & Candidate Models for " + req1, "Benchmark simple baseline against candidate classifiers/regressors cleanly.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Tune Hyperparameters via Cross-Validation", "Evaluate folds strictly on training split without touching final holdout test set.", TaskPriority.HIGH, "BACKEND", "Cross-Validation")
                            ),
                            List.of(
                                    new TaskTemplate("Build Prediction API & Metrics View for " + req2, "Expose validated model predictions and evaluation metrics over REST/UI.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Add Input Validation & Confidence Reporting", "Reject incomplete feature payloads gracefully and surface prediction confidence.", TaskPriority.MEDIUM, "FRONTEND", "API Validation")
                            ),
                            List.of(
                                    new TaskTemplate("Verify Model Generalization & Subgroup Metrics", "Inspect confusion matrix, minority-class recall, and regression/leakage tests.", TaskPriority.HIGH, "TESTING_QA", "Model QA"),
                                    new TaskTemplate("Harden Data Pipeline & Edge-Case Handling", "Test missing fields, out-of-range inputs, and deterministic seed reproducibility.", TaskPriority.MEDIUM, "TESTING_QA", "Pipeline Testing")
                            ),
                            List.of(
                                    new TaskTemplate("Package Model Artifacts & Reproducibility Report", "Verify serialized model reload and document dataset limits honestly.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Prepare ML Methodology & Viva Defense", "Compile training methodology, honest limitations, and live inference demo.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case IOT_EMBEDDED -> new DomainBlueprint(
                    kind,
                    domainName + " (IoT & Embedded)",
                    new String[]{
                            "Milestone 1: Sensor Requirements, Hardware BOM & Pinout Design",
                            "Milestone 2: Microcontroller Firmware & Telemetry Protocol Setup",
                            "Milestone 3: Edge Ingestion Gateway & Storage Backend",
                            "Milestone 4: Live Device Telemetry & Alerting Dashboard",
                            "Milestone 5: Sensor Calibration, Fault Injection & End-to-End QA",
                            "Milestone 6: Enclosure Integration, Field Trial & Panel Defense"
                    },
                    new String[]{
                            "Hardware bill of materials, wiring schematic, power budget, and requirements: " + reqSummary + ".",
                            "Firmware sampling loop, noise filtering, and transport protocol (MQTT/HTTP) on " + primaryTechs + ".",
                            "Backend telemetry ingestion, time-series persistence, and support for " + req1 + ".",
                            "Real-time monitoring UI, threshold alert triggers, and support for " + req2 + ".",
                            "Hardware calibration benchmarks, packet-loss recovery tests, and boundary fault QA.",
                            "Assembled prototype, field trial telemetry log, wiring guide, and viva defense deck."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Specify Sensor Constraints & Requirements (" + reqSummary + ")", "Define sampling frequency, voltage tolerances, and alert thresholds.", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Design Circuit Schematic & Configure " + primaryTechs + " Toolchain", "Finalize pin mapping, breadboard prototype plan, and flashing toolchain.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Implement Device Firmware Sampling & Filtering", "Read raw sensor channels, apply debounce/smoothing, and handle read faults.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Configure MQTT/HTTP Telemetry Payload Contract", "Define structured JSON/binary packets and reconnection backoff behavior.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "MQTT, Embedded Comms")
                            ),
                            List.of(
                                    new TaskTemplate("Build Telemetry Ingestion Service for " + req1, "Persist time-stamped device readings reliably in relational/time-series storage.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Implement Device Registry & Alert Rule Engine", "Track online/offline heartbeats and threshold breach events safely.", TaskPriority.HIGH, "DATABASE", "Telemetry Storage")
                            ),
                            List.of(
                                    new TaskTemplate("Build Real-Time Device Dashboard for " + req2, "Display live sensor streams, historical charts, and maintenance alerts.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Connect Alert Acknowledgments & Device Status Views", "Surface sensor disconnect warnings and alert triage history in UI.", TaskPriority.MEDIUM, "FRONTEND", "IoT Dashboard")
                            ),
                            List.of(
                                    new TaskTemplate("Run Sensor Calibration & Packet-Loss QA", "Verify accuracy against reference readings and simulate broker/Wi-Fi drops.", TaskPriority.HIGH, "TESTING_QA", "Hardware QA"),
                                    new TaskTemplate("Perform End-to-End Throughput & Security Audit", "Validate device credentials, payload bounds, and concurrent telemetry load.", TaskPriority.MEDIUM, "TESTING_QA", "Security QA")
                            ),
                            List.of(
                                    new TaskTemplate("Conduct Prototype Field Trial & Deployment", "Log sustained runtime metrics on target hardware setup.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Finalize Wiring Diagrams, BOM & Viva Slides", "Document hardware architecture, failure recovery, and live sensor demo.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case MOBILE -> new DomainBlueprint(
                    kind,
                    domainName + " (Mobile Application)",
                    new String[]{
                            "Milestone 1: Mobile User Flows, Platform Specs & Wireframes",
                            "Milestone 2: Navigation Architecture & Offline Cache Design",
                            "Milestone 3: Core Mobile Screens & Backend API Integration",
                            "Milestone 4: Device Features, Sync & Notification Flows",
                            "Milestone 5: Multi-Screen Compatibility & UI Automation QA",
                            "Milestone 6: Signed App Packaging & Panel Defense"
                    },
                    new String[]{
                            "Mobile screen inventory, permission model, and requirements: " + reqSummary + ".",
                            "Navigation graph, local storage schema, and state setup using " + primaryTechs + ".",
                            "Implemented core mobile screens and API integration for " + req1 + ".",
                            "Offline sync handling, device permissions, and workflows for " + req2 + ".",
                            "Automated widget/UI tests, network interruption QA, and battery/layout checks.",
                            "Signed APK/IPA test build, user manual, and live device demonstration."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Map Mobile Screens & Core Requirements (" + reqSummary + ")", "Design responsive phone/tablet wireframes and navigation paths.", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Initialize Mobile Toolchain (" + primaryTechs + ")", "Configure SDK emulator/simulator targets and CI lint rules.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Design Local Cache & API Sync Architecture", "Model offline-tolerant data caching and secure token persistence.", TaskPriority.HIGH, "DATABASE", primaryTechs),
                                    new TaskTemplate("Define REST Contracts & Auth Interceptor", "Specify error states, token refresh, and pagination schemas.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "Mobile API")
                            ),
                            List.of(
                                    new TaskTemplate("Implement Core Mobile Workflows for " + req1, "Build primary mobile views, form validations, and API bindings.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Implement Backend Endpoints & Push/Sync Hooks", "Support mobile-optimized payloads and auth controls cleanly.", TaskPriority.HIGH, "BACKEND", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Build Secondary Views & Device Integration for " + req2, "Handle runtime permissions cleanly with accessible states.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Add Loading, Empty & Offline Retry Banners", "Ensure resilient UX when connectivity drops mid-action.", TaskPriority.MEDIUM, "FRONTEND", "Mobile UX")
                            ),
                            List.of(
                                    new TaskTemplate("Execute Emulator & Physical Device QA", "Verify layout across screen densities and run UI/unit test suite.", TaskPriority.HIGH, "TESTING_QA", "Mobile QA"),
                                    new TaskTemplate("Audit Secure Storage & Permission Scope", "Confirm tokens stay encrypted and unused permissions are removed.", TaskPriority.MEDIUM, "TESTING_QA", "Mobile Security")
                            ),
                            List.of(
                                    new TaskTemplate("Produce Release Bundle & Installation Guide", "Verify clean install build on target mobile OS version.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Prepare Mobile Demo Script & Panel Presentation", "Compile architecture diagram and walkthrough slides.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case CYBER_SECURITY -> new DomainBlueprint(
                    kind,
                    domainName + " (Cybersecurity)",
                    new String[]{
                            "Milestone 1: Threat Modeling, Asset Inventory & Security Scope",
                            "Milestone 2: Cryptographic Controls, Auth & Audit Schema Design",
                            "Milestone 3: Core Detection/Protection Engine Implementation",
                            "Milestone 4: Security Console, Alert Triage & Reporting UI",
                            "Milestone 5: Penetration Verification, Fuzzing & Hardening QA",
                            "Milestone 6: Security Runbook, Deployment & Panel Defense"
                    },
                    new String[]{
                            "STRIDE threat model, attacker surface map, and requirements: " + reqSummary + ".",
                            "Access control matrix, audit log schema, and security stack in " + primaryTechs + ".",
                            "Implemented detection/defense rules and backend services for " + req1 + ".",
                            "Security analyst console, alert triage views, and reporting for " + req2 + ".",
                            "Vulnerability scan findings fixed, regression suite, and input fuzzing QA.",
                            "Hardened deployment guide, incident runbook, and panel defense slides."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Document Threat Model & Security Requirements (" + reqSummary + ")", "Identify assets, trust boundaries, and abuse cases.", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Provision Isolated Security Testbed (" + primaryTechs + ")", "Configure sandboxed analysis/runtime environment safely.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Design Audit Log Schema & Cryptographic Flows", "Specify tamper-evident logging, key handling, and RBAC rules.", TaskPriority.HIGH, "DATABASE", primaryTechs),
                                    new TaskTemplate("Define Detection/Policy Engine Interfaces", "Design rule evaluation pipelines and telemetry ingestion formats.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "Security Design")
                            ),
                            List.of(
                                    new TaskTemplate("Implement Core Security Engine for " + req1, "Build rule evaluation, anomaly/signature checks, and persistence.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Enforce Strict Auth, Rate Limits & Input Validation", "Protect API endpoints against injection and privilege escalation.", TaskPriority.HIGH, "BACKEND", "AppSec")
                            ),
                            List.of(
                                    new TaskTemplate("Build Security Operations Dashboard for " + req2, "Display prioritized alerts, audit trails, and severity breakdowns.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Add Exportable Audit Reports & Remediation Notes", "Surface evidence summaries cleanly for reviewers.", TaskPriority.MEDIUM, "FRONTEND", "Security Reporting")
                            ),
                            List.of(
                                    new TaskTemplate("Run Automated Vulnerability & Authorization Tests", "Verify unauthenticated 401 and cross-role 403 protections.", TaskPriority.HIGH, "TESTING_QA", "Security Testing"),
                                    new TaskTemplate("Fuzz Input Parsers & Audit Error Sanitization", "Ensure stack traces and secrets never leak in responses.", TaskPriority.MEDIUM, "TESTING_QA", "Hardening")
                            ),
                            List.of(
                                    new TaskTemplate("Verify Hardened Deployment Configuration", "Check TLS/CORS defaults, secret env injection, and log hygiene.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Compile Security Architecture & Viva Presentation", "Document threat mitigations, test evidence, and limitations.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case ENGINEERING_CORE -> new DomainBlueprint(
                    kind,
                    domainName + " (Engineering Systems)",
                    new String[]{
                            "Milestone 1: Engineering Specifications, Standards & Constraints",
                            "Milestone 2: Subsystem Modeling, Simulation & Data Architecture",
                            "Milestone 3: Core Control/Calculation Engine Implementation",
                            "Milestone 4: Operator Interface, Visualization & Reporting",
                            "Milestone 5: Tolerance, Load & Safety Verification QA",
                            "Milestone 6: Commissioning Documentation & Panel Defense"
                    },
                    new String[]{
                            "Operating constraints, engineering equations, and requirements: " + reqSummary + ".",
                            "Subsystem models/diagrams and software data contracts in " + primaryTechs + ".",
                            "Core computational/control logic implemented for " + req1 + ".",
                            "Monitoring console, parameter reports, and support for " + req2 + ".",
                            "Boundary tolerance tests, safety fault handling, and unit accuracy checks.",
                            "Commissioning checklist, calibration report, and technical defense deck."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Define Engineering Specs & Constraints (" + reqSummary + ")", "Document physical units, operating limits, and safety margins.", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Configure Simulation & Software Environment (" + primaryTechs + ")", "Verify tooling versions and baseline analytical models.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Design Subsystem Schematics & Persistence Schema", "Specify telemetry/calculation entities with explicit unit labels.", TaskPriority.HIGH, "DATABASE", primaryTechs),
                                    new TaskTemplate("Specify Interface & Validation Contracts", "Define input parameter ranges and warning thresholds.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "System Modeling")
                            ),
                            List.of(
                                    new TaskTemplate("Implement Core Analysis/Control Module for " + req1, "Build unit-verified calculation and control routines.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Implement Safety Guards & Fault State Logging", "Detect out-of-tolerance inputs and log diagnostic states.", TaskPriority.HIGH, "BACKEND", "Diagnostics")
                            ),
                            List.of(
                                    new TaskTemplate("Build Operator Dashboard & Plots for " + req2, "Display measured outputs, comparisons, and engineering reports.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Add Parameter Configuration & Export Views", "Allow saving and reviewing validated run configurations.", TaskPriority.MEDIUM, "FRONTEND", "Reporting UI")
                            ),
                            List.of(
                                    new TaskTemplate("Verify Numerical Accuracy & Tolerance Bounds", "Cross-check automated test outputs against analytical cases.", TaskPriority.HIGH, "TESTING_QA", "Verification QA"),
                                    new TaskTemplate("Stress-Test Fault Recovery & Boundary Inputs", "Verify graceful handling of missing or extreme measurements.", TaskPriority.MEDIUM, "TESTING_QA", "Safety QA")
                            ),
                            List.of(
                                    new TaskTemplate("Compile Commissioning & Calibration Package", "Package repeatable runbook and setup parameters.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Finalize Engineering Report & Panel Defense", "Summarize design trade-offs, test results, and demo workflow.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case WEB_CLOUD -> new DomainBlueprint(
                    kind,
                    domainName + " (Web & Cloud)",
                    new String[]{
                            "Milestone 1: Web Scope, User Journeys & Domain Analysis",
                            "Milestone 2: Relational Schema, REST API & UI Architecture",
                            "Milestone 3: Core Backend Services, Persistence & Security",
                            "Milestone 4: Responsive Web Frontend & API Client Integration",
                            "Milestone 5: Automated API/UI Testing & Security Hardening",
                            "Milestone 6: Cloud Build, Observability & Panel Defense"
                    },
                    new String[]{
                            "Approved domain SRS, user journeys, and requirements: " + reqSummary + ".",
                            "Database schema, OpenAPI/REST contracts, and UI flows in " + primaryTechs + ".",
                            "Working REST controllers, transactional persistence, and Auth/RBAC for " + req1 + ".",
                            "Responsive web interface, state management, and integration for " + req2 + ".",
                            "Backend/frontend test suites, authorization checks, and input sanitization.",
                            "Production web build, deployment setup, and panel defense presentation."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Specify Web User Flows & Requirements (" + reqSummary + ")", "Extract acceptance criteria, user roles, and edge cases.", TaskPriority.HIGH, "REQUIREMENTS", domainName),
                                    new TaskTemplate("Configure Full-Stack Repo & Tooling (" + primaryTechs + ")", "Initialize repository, environment config, and build scripts.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Design Relational Schema & Entity Integrity", "Define normalized tables, foreign keys, and indexes cleanly.", TaskPriority.HIGH, "DATABASE", "SQL, Persistence"),
                                    new TaskTemplate("Define REST API Contracts & Validation DTOs", "Document endpoint routes, payloads, and HTTP error schemas.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "REST, JSON")
                            ),
                            List.of(
                                    new TaskTemplate("Implement Backend Services & APIs for " + req1, "Develop domain services, repositories, and transactional boundaries.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Implement Authentication, RBAC & Ownership Checks", "Protect routes cleanly with token auth and role verification.", TaskPriority.HIGH, "BACKEND", "Auth & Security")
                            ),
                            List.of(
                                    new TaskTemplate("Build Responsive Web Views for " + req2, "Implement accessible navigation, forms, and layout components.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Wire API Client with Loading, Empty & Error States", "Prevent silent errors and handle stale async updates cleanly.", TaskPriority.MEDIUM, "FRONTEND", "REST Integration")
                            ),
                            List.of(
                                    new TaskTemplate("Write Automated Backend & Frontend Integration Tests", "Verify business rules, status codes, and UI rendering.", TaskPriority.HIGH, "TESTING_QA", "Automated Testing"),
                                    new TaskTemplate("Perform Security & Input Boundary Hardening", "Audit role isolation, validation messages, and build hygiene.", TaskPriority.MEDIUM, "TESTING_QA", "Security QA")
                            ),
                            List.of(
                                    new TaskTemplate("Verify Production Build & Environment Config", "Run production bundle, health checks, and deployment smoke tests.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Finalize Technical Report & Panel Presentation", "Compile architecture docs, test summary, and demo walkthrough.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
            case GENERIC -> new DomainBlueprint(
                    kind,
                    "GENERIC (domain not specified)",
                    new String[]{
                            "Milestone 1 (Generic): Requirements Scope & Technical Setup",
                            "Milestone 2 (Generic): Architecture & Data Design",
                            "Milestone 3 (Generic): Core Functional Implementation",
                            "Milestone 4 (Generic): Interface & System Integration",
                            "Milestone 5 (Generic): Testing & Quality Verification",
                            "Milestone 6 (Generic): Deployment & Technical Defense"
                    },
                    new String[]{
                            "Generic baseline plan (no project domain set): define requirements (" + reqSummary + ") and setup " + primaryTechs + ".",
                            "Generic architecture diagrams, data models, and component interfaces.",
                            "Core backend/application logic implementing " + req1 + ".",
                            "User interface and end-to-end integration covering " + req2 + ".",
                            "Automated tests, edge-case validation, and defect resolution.",
                            "Build verification, project report, and viva presentation."
                    },
                    List.of(
                            List.of(
                                    new TaskTemplate("Define Functional Requirements (Generic Scope)", "Capture use cases and assign a project domain for tailored milestones.", TaskPriority.HIGH, "REQUIREMENTS", "Analysis"),
                                    new TaskTemplate("Configure Development Environment (" + primaryTechs + ")", "Verify repository structure and build dependencies.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", primaryTechs)
                            ),
                            List.of(
                                    new TaskTemplate("Design Data Model & Storage Schema (Generic)", "Define core entities, relationships, and persistence contracts.", TaskPriority.HIGH, "DATABASE", "Data Modeling"),
                                    new TaskTemplate("Specify Module & API Interfaces (Generic)", "Document component boundaries and error responses.", TaskPriority.MEDIUM, "RESEARCH_DESIGN", "Architecture")
                            ),
                            List.of(
                                    new TaskTemplate("Implement Core System Features (" + req1 + ")", "Build core business services and data persistence.", TaskPriority.HIGH, "BACKEND", primaryTechs),
                                    new TaskTemplate("Implement Access Control & Validation", "Add authentication and input checks across core operations.", TaskPriority.HIGH, "BACKEND", "Validation")
                            ),
                            List.of(
                                    new TaskTemplate("Build Client Interface (" + req2 + ")", "Implement core user workflows and responsive views.", TaskPriority.HIGH, "FRONTEND", primaryTechs),
                                    new TaskTemplate("Integrate Components & Error Handling", "Connect client views with backend operations cleanly.", TaskPriority.MEDIUM, "FRONTEND", "Integration")
                            ),
                            List.of(
                                    new TaskTemplate("Write Automated Tests & Regression Checks", "Cover critical flows with unit and integration tests.", TaskPriority.HIGH, "TESTING_QA", "Testing"),
                                    new TaskTemplate("Audit Security & Edge Cases", "Check error paths, boundary inputs, and permissions.", TaskPriority.MEDIUM, "TESTING_QA", "Quality QA")
                            ),
                            List.of(
                                    new TaskTemplate("Verify Build & Packaging", "Run clean build and startup verification checks.", TaskPriority.HIGH, "DEPLOYMENT", primaryTechs),
                                    new TaskTemplate("Compile Final Documentation & Viva Slides", "Summarize design, tests, and demo script.", TaskPriority.MEDIUM, "DEPLOYMENT", "Documentation")
                            )
                    )
            );
        };
    }

    private ProjectTask buildTask(ProjectMilestone ms, Project project, StudentProfile profile,
                                  String title, String desc, TaskPriority priority,
                                  LocalDate start, LocalDate due, Double hours,
                                  String phaseCategory, String requiredSkills) {
        ProjectTask t = new ProjectTask();
        t.setMilestone(ms);
        t.setProject(project);
        t.setStudentProfile(profile);
        t.setTitle(truncateTaskTitle(title));
        t.setDescription(enrichTaskDescription(title, desc));
        t.setPriority(priority);
        t.setStatus(TaskStatus.NOT_STARTED);
        t.setStartDate(start);
        t.setDueDate(due);
        t.setEstimatedHours(hours);
        t.setActualHours(0.0);
        t.setIsBlocked(false);
        t.setPhaseCategory(phaseCategory);
        t.setRequiredSkills(requiredSkills);
        return t; } private static String truncateTaskTitle(String rawTitle) { String n = rawTitle != null ? rawTitle.trim() : "Project Task"; if (n.length() <= 200) return n; int cut = 197; int sp = n.lastIndexOf(' ', cut); if (sp > 100) cut = sp; return n.substring(0, cut).trim() + "..."; } private static String enrichTaskDescription(String rawTitle, String desc) { if (rawTitle == null || rawTitle.trim().length() <= 200) return desc; String prefix = "Full task title: " + rawTitle.trim(); return (desc == null || desc.isBlank()) ? prefix : prefix + "\n\n" + desc;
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
        RoadmapDomainKind domainKind = resolveDomainKind(project);
        boolean isGeneric = domainKind == RoadmapDomainKind.GENERIC;
        resp.setDomainTemplateApplied(isGeneric ? "GENERIC (domain not specified)" : (project.getDomain().getName() + " (" + domainKind.name() + ")"));
        resp.setGenericFallbackUsed(isGeneric);
        resp.setSummary(String.format("Admin view: %d milestones, %d tasks, %.0f estimated hours. Status: %.1f%% complete.",
                milestoneResponses.size(), totalTasks, totalEstHours, completionPct));
        resp.setMilestones(milestoneResponses);
        resp.setGeneratedAt(LocalDateTime.now());
        return resp;
    }

    private RoadmapResponse buildRoadmapResponse(String username, Project project, StudentProfile profile) {
        User user = getUser(username);
        List<MilestoneResponse> milestoneResponses = executionService.getProjectMilestones(username, project.getId());
        List<ProjectTask> allTasks = executionService.resolveVisibleTasks(project.getId(), profile, user);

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
        RoadmapDomainKind domainKind = resolveDomainKind(project);
        boolean isGeneric = domainKind == RoadmapDomainKind.GENERIC;
        String templateLabel = isGeneric
                ? "GENERIC (domain not specified)"
                : (project.getDomain().getName() + " (" + domainKind.name() + ")");
        resp.setDomainTemplateApplied(templateLabel);
        resp.setGenericFallbackUsed(isGeneric);
        String prefix = isGeneric
                ? "Generic roadmap applied (project domain not specified — assign a domain for tailored milestones). "
                : String.format("Domain template (%s): ", project.getDomain().getName());
        resp.setSummary(prefix + String.format("Engineering roadmap consists of %d milestones and %d tasks totaling %.1f estimated hours. Current status: %s (%.1f%% complete).",
                milestoneResponses.size(), totalTasks, totalEstHours, overallStatus, completionPercentage));
        effortEstimationService.findLatestEffortEstimation(username, project.getId())
                .ifPresentOrElse(latestEst -> {
                    resp.setEffortTotalHours(latestEst.getTotalEstimatedHours());
                    resp.setEstimatedDurationWeeks(latestEst.getEstimatedDurationWeeks());
                    resp.setEffortAssumptions(latestEst.getAssumptions());
                    resp.setNoRequirements(latestEst.getNoRequirements());
                    resp.setRequirementCountFallbackUsed(latestEst.getRequirementCountFallbackUsed());
                    resp.setAssumedRequirementCount(latestEst.getAssumedRequirementCount());
                    resp.setActualRequirementCount(latestEst.getActualRequirementCount());
                }, () -> resp.setEffortTotalHours(resp.getTotalEstimatedHours()));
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
        if (teamMemberRepository != null && teamMemberRepository
                .existsByTeamProjectIdAndUserIdAndInvitationStatus(projectId, user.getId(), TeamInviteStatus.ACTIVE)) {
            return project;
        }

        throw new AccessDeniedException("Access denied: You do not own project " + projectId);
    }
}
