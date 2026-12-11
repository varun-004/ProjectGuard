package com.projectguard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.entity.EngineeringBranch;
import com.projectguard.entity.Project;
import com.projectguard.entity.ProjectDomain;
import com.projectguard.entity.ProjectMilestone;
import com.projectguard.entity.ProjectRisk;
import com.projectguard.entity.ProjectRiskAssessment;
import com.projectguard.entity.ProjectTask;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.Technology;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.MilestoneStatus;
import com.projectguard.entity.enums.RiskImpact;
import com.projectguard.entity.enums.RiskLikelihood;
import com.projectguard.entity.enums.RiskSeverity;
import com.projectguard.entity.enums.RiskStatus;
import com.projectguard.entity.enums.Role;
import com.projectguard.entity.enums.RiskCategory;
import com.projectguard.entity.enums.TaskPriority;
import com.projectguard.entity.enums.TaskStatus;
import com.projectguard.repository.EngineeringBranchRepository;
import com.projectguard.repository.ProjectDomainRepository;
import com.projectguard.repository.ProjectMilestoneRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.ProjectRiskAssessmentRepository;
import com.projectguard.repository.ProjectRiskRepository;
import com.projectguard.repository.ProjectTaskRepository;
import com.projectguard.repository.StudentProfileRepository;
import com.projectguard.repository.TechnologyRepository;
import com.projectguard.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Item5AdminRiskAndNullDueDateTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private ProjectRiskRepository riskRepository;
    @Autowired private ProjectRiskAssessmentRepository assessmentRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;

    private User adminUser;
    private User studentUser;
    private StudentProfile studentProfile;
    private Project projectWithNullDates;
    private Project projectWithNoTasks;
    private ProjectMilestone savedMilestone;
    private ProjectTask savedTask;
    private ProjectRisk savedRisk;
    private ProjectRiskAssessment savedAssessment;

    @AfterEach
    void cleanup() {
        if (savedRisk != null) {
            riskRepository.deleteById(savedRisk.getId());
        }
        if (savedAssessment != null) {
            assessmentRepository.deleteById(savedAssessment.getId());
        }
        if (savedTask != null) {
            taskRepository.deleteById(savedTask.getId());
        }
        if (savedMilestone != null) {
            milestoneRepository.deleteById(savedMilestone.getId());
        }
        if (projectWithNullDates != null) {
            projectRepository.deleteById(projectWithNullDates.getId());
        }
        if (projectWithNoTasks != null) {
            projectRepository.deleteById(projectWithNoTasks.getId());
        }
        if (studentProfile != null) {
            studentProfileRepository.deleteById(studentProfile.getId());
        }
        if (studentUser != null) {
            userRepository.deleteById(studentUser.getId());
        }
        if (adminUser != null) {
            userRepository.deleteById(adminUser.getId());
        }
    }

    @Test
    void nullDueDatesAndNoTasksProjectDoNotThrow500AndReportAccurateStatistics() throws Exception {
        String suffix = String.valueOf(System.currentTimeMillis());

        adminUser = new User();
        adminUser.setUsername("test_item5_admin_" + suffix);
        adminUser.setEmail("test_item5_admin_" + suffix + "@projectguard.local");
        adminUser.setName("Test Item5 Admin");
        adminUser.setPassword(passwordEncoder.encode("StrongPass!123"));
        adminUser.setRole(Role.ADMIN);
        adminUser.setAuthProvider(AuthProvider.LOCAL);
        adminUser.setIsActive(true);
        adminUser = userRepository.save(adminUser);

        studentUser = new User();
        studentUser.setUsername("test_item5_student_" + suffix);
        studentUser.setEmail("test_item5_student_" + suffix + "@projectguard.local");
        studentUser.setName("Test Item5 Student");
        studentUser.setPassword(passwordEncoder.encode("StrongPass!123"));
        studentUser.setRole(Role.STUDENT);
        studentUser.setAuthProvider(AuthProvider.LOCAL);
        studentUser.setIsActive(true);
        studentUser = userRepository.save(studentUser);

        ProjectDomain domain = domainRepository.findAll().stream().findFirst().orElseThrow();
        EngineeringBranch branch = branchRepository.findAll().stream().findFirst().orElseThrow();
        Technology technology = technologyRepository.findAll().stream().findFirst().orElseThrow();

        studentProfile = new StudentProfile();
        studentProfile.setUser(studentUser);
        studentProfile.setBranch(branch);
        studentProfile.setDomain(domain);
        studentProfile.setTechnology(technology);
        studentProfile.setAvailableTimeWeeks(12);
        studentProfile.setTeamSize(2);
        studentProfile = studentProfileRepository.save(studentProfile);

        projectWithNullDates = new Project();
        projectWithNullDates.setStudentProfile(studentProfile);
        projectWithNullDates.setIsCatalog(false);
        projectWithNullDates.setDomain(domain);
        projectWithNullDates.setTitle("Test Item5 Null Due Date Project " + suffix);
        projectWithNullDates.setDescription("Synthetic test project for null due date handling");
        projectWithNullDates = projectRepository.save(projectWithNullDates);

        ProjectMilestone msNullDue = new ProjectMilestone();
        msNullDue.setProject(projectWithNullDates);
        msNullDue.setStudentProfile(studentProfile);
        msNullDue.setTitle("Scheduled Milestone For Null-Task Test");
        msNullDue.setOrderIndex(1);
        msNullDue.setDueDate(java.time.LocalDate.now().plusDays(10));
        msNullDue.setStatus(MilestoneStatus.UPCOMING);
        savedMilestone = milestoneRepository.save(msNullDue);

        ProjectTask taskNullDue = new ProjectTask();
        taskNullDue.setMilestone(savedMilestone);
        taskNullDue.setProject(projectWithNullDates);
        taskNullDue.setStudentProfile(studentProfile);
        taskNullDue.setTitle("Unscheduled Task");
        taskNullDue.setPriority(TaskPriority.MEDIUM);
        taskNullDue.setStatus(TaskStatus.NOT_STARTED);
        taskNullDue.setDueDate(null);
        taskNullDue.setEstimatedHours(8.0);
        savedTask = taskRepository.save(taskNullDue);

        ProjectRisk activeRisk = new ProjectRisk();
        activeRisk.setProject(projectWithNullDates);
        activeRisk.setStudentProfile(studentProfile);
        activeRisk.setTitle("Test Active Risk " + suffix);
        activeRisk.setCategory(RiskCategory.SCHEDULE);
        activeRisk.setSeverity(RiskSeverity.HIGH);
        activeRisk.setLikelihood(RiskLikelihood.HIGH);
        activeRisk.setImpact(RiskImpact.HIGH);
        activeRisk.setDetectionReason("Test schedule risk with missing task due date");
        activeRisk.setStatus(RiskStatus.ACTIVE);
        savedRisk = riskRepository.save(activeRisk);

        ProjectRiskAssessment assessment = new ProjectRiskAssessment();
        assessment.setProject(projectWithNullDates);
        assessment.setStudentProfile(studentProfile);
        assessment.setOverallRiskScore(72.0);
        assessment.setScheduleRiskScore(65.0);
        assessment.setTechnicalRiskScore(70.0);
        assessment.setResourceRiskScore(75.0);
        assessment.setRequirementRiskScore(60.0);
        assessment.setQualityRiskScore(55.0);
        assessment.setRiskLevel(RiskSeverity.HIGH);
        assessment.setAssessedAt(LocalDateTime.now());
        savedAssessment = assessmentRepository.save(assessment);

        projectWithNoTasks = new Project();
        projectWithNoTasks.setStudentProfile(studentProfile);
        projectWithNoTasks.setIsCatalog(false);
        projectWithNoTasks.setDomain(domain);
        projectWithNoTasks.setTitle("Test Item5 Empty Tasks Project " + suffix);
        projectWithNoTasks.setDescription("Synthetic test project with no tasks");
        projectWithNoTasks = projectRepository.save(projectWithNoTasks);

        String studentAuth = "Bearer " + jwtService.generateToken(studentUser.getUsername(), Role.STUDENT.name());
        String adminAuth = "Bearer " + jwtService.generateToken(adminUser.getUsername(), Role.ADMIN.name());

        // 1. Project progress must not NPE on null milestone/task dueDate and must report "no due date"
        MvcResult progressRes = mockMvc.perform(get("/api/projects/" + projectWithNullDates.getId() + "/progress")
                        .header("Authorization", studentAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode progressJson = objectMapper.readTree(progressRes.getResponse().getContentAsString());
        assertEquals(0, progressJson.path("delayedMilestones").asInt());
        assertEquals(0, progressJson.path("overdueTasks").asInt());

        MvcResult milestonesRes = mockMvc.perform(get("/api/projects/" + projectWithNullDates.getId() + "/milestones")
                        .header("Authorization", studentAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode milestonesJson = objectMapper.readTree(milestonesRes.getResponse().getContentAsString());
        assertEquals("no due date", milestonesJson.get(0).path("tasks").get(0).path("dueDateStatus").asText());

        // 2. Empty-tasks project progress returns zeros cleanly
        MvcResult emptyProgressRes = mockMvc.perform(get("/api/projects/" + projectWithNoTasks.getId() + "/progress")
                        .header("Authorization", studentAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode emptyProgressJson = objectMapper.readTree(emptyProgressRes.getResponse().getContentAsString());
        assertEquals(0, emptyProgressJson.path("totalTasks").asInt());
        assertEquals(0.0, emptyProgressJson.path("completionPercentage").asDouble());

        // 3. Admin risk overview must not NPE on null milestone due dates and must reflect active risk + no-due-date counts
        MvcResult overviewRes = mockMvc.perform(get("/api/admin/risks/overview")
                        .header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode overviewJson = objectMapper.readTree(overviewRes.getResponse().getContentAsString());
        assertTrue(overviewJson.path("totalActiveRisks").asLong() >= 1L,
                "totalActiveRisks must include the saved active risk");
        assertTrue(overviewJson.path("totalNoDueDateTasks").asLong() >= 1L,
                "totalNoDueDateTasks must explicitly report tasks missing due dates");
        long sevSum = overviewJson.path("risksBySeverity").path("LOW").asLong()
                + overviewJson.path("risksBySeverity").path("MEDIUM").asLong()
                + overviewJson.path("risksBySeverity").path("HIGH").asLong()
                + overviewJson.path("risksBySeverity").path("CRITICAL").asLong();
        assertEquals(overviewJson.path("totalActiveRisks").asLong(), sevSum,
                "risksBySeverity counts must sum to totalActiveRisks");

        JsonNode highRiskArr = overviewJson.path("highRiskProjects");
        assertTrue(highRiskArr.isArray() && highRiskArr.size() >= 1);
        JsonNode matchedSummary = null;
        for (JsonNode item : highRiskArr) {
            if (item.path("projectId").asLong() == projectWithNullDates.getId()) {
                matchedSummary = item;
                break;
            }
        }
        assertNotNull(matchedSummary, "High risk project with null task due date must appear in overview");
        assertEquals(0, matchedSummary.path("delayedMilestonesCount").asInt());
        assertEquals(0, matchedSummary.path("overdueTasksCount").asInt(),
                "Task with null dueDate must not be counted as overdue");
        assertEquals(1, matchedSummary.path("noDueDateTasksCount").asInt(),
                "Task with null dueDate must be counted as noDueDateTasksCount");
    }
}
