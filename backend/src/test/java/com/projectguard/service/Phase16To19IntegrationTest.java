package com.projectguard.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.admin.AdminUserDto;
import com.projectguard.dto.admin.PlatformOverviewResponse;
import com.projectguard.dto.learning.GenerateLearningPathRequest;
import com.projectguard.dto.learning.LearningPathResponse;
import com.projectguard.dto.learning.UpdateLearningItemRequest;
import com.projectguard.dto.quality.DefensePrepResponse;
import com.projectguard.dto.quality.QualityAuditResponse;
import com.projectguard.dto.quality.QualityCheckItemDto;
import com.projectguard.dto.quality.UpdateQualityItemRequest;
import com.projectguard.dto.quality.UpdateVivaQuestionRequest;
import com.projectguard.dto.risk.TaskRequest;
import com.projectguard.dto.team.CreateTeamRequest;
import com.projectguard.dto.team.InviteMemberRequest;
import com.projectguard.dto.team.TeamDashboardDto;
import com.projectguard.dto.team.TeamDiscussionRequest;
import com.projectguard.dto.team.TeamDto;
import com.projectguard.dto.team.TeamMemberDto;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Phase16To19IntegrationTest {

    @Autowired private TeamCollaborationService teamService;
    @Autowired private LearningAssistantService learningService;
    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private PlatformAdminService platformAdminService;
    @Autowired private AdminService adminService;
    @Autowired private ProjectExecutionService executionService;
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private AssessmentResultRepository assessmentResultRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private ProjectRequirementRepository requirementRepository;
    @Autowired private PasswordService passwordService;

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 16: Team Collaboration
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 16: Full Team Lifecycle, Ownership, Discussions & Security Isolation")
    void testPhase16_TeamCollaborationAndIsolation() {
        User lead = createTestUser("p16_lead@test.com", "p16_lead", Role.STUDENT);
        User member = createTestUser("p16_dev@test.com", "p16_dev", Role.STUDENT);
        User outsider = createTestUser("p16_out@test.com", "p16_out", Role.STUDENT);

        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile leadProfile = createProfile(lead, branch, domain, 2, 12);
        createProfile(member, branch, domain, 2, 12);
        createProfile(outsider, branch, domain, 1, 10);

        Project project = createPrivateProject(leadProfile, domain, "Phase 16 IoT Telemetry Team Project");
        ProjectMilestone milestone = new ProjectMilestone();
        milestone.setProject(project);
        milestone.setStudentProfile(leadProfile);
        milestone.setTitle("Hardware Integration");
        milestone.setOrderIndex(1);
        milestone.setStatus(MilestoneStatus.UPCOMING);
        milestone.setDueDate(LocalDate.now().plusDays(14));
        milestone = milestoneRepository.save(milestone);

        ProjectTask task = new ProjectTask();
        task.setProject(project);
        task.setMilestone(milestone);
        task.setStudentProfile(leadProfile);
        task.setTitle("Configure ESP32 MQTT Publisher");
        task.setEstimatedHours(6.0);
        task.setStatus(TaskStatus.NOT_STARTED);
        task.setPriority(TaskPriority.HIGH);
        task.setDueDate(LocalDate.now().plusDays(7));
        task = taskRepository.save(task);

        // 1. Create team linked to project
        CreateTeamRequest createReq = new CreateTeamRequest();
        createReq.setName("Telemetry Squad");
        createReq.setDescription("Phase 16 integration team");
        createReq.setProjectId(project.getId());
        TeamDto created = teamService.createTeam(lead.getUsername(), createReq);

        assertNotNull(created.getId());
        assertNotNull(created.getInviteCode());
        assertEquals("LEAD", created.getCurrentUserRole());
        assertEquals(1, created.getActiveMemberCount());

        // 2. Invite developer & verify pending state
        InviteMemberRequest inviteReq = new InviteMemberRequest();
        inviteReq.setIdentifier(member.getUsername());
        inviteReq.setRole(TeamRole.DEVELOPER);
        TeamMemberDto invitedDto = teamService.inviteMember(lead.getUsername(), created.getId(), inviteReq);
        assertEquals(TeamInviteStatus.PENDING, invitedDto.getInvitationStatus());

        // Non-active member cannot view dashboard before accepting
        assertThrows(AccessDeniedException.class,
                () -> teamService.getTeamDashboard(member.getUsername(), created.getId()));

        // 3. Accept invitation
        TeamDto accepted = teamService.acceptInvitation(member.getUsername(), created.getId());
        assertEquals(2, accepted.getActiveMemberCount());

        // 4. Assign milestone & task to member
        teamService.assignMilestone(lead.getUsername(), created.getId(), milestone.getId(), member.getId());
        teamService.assignTask(lead.getUsername(), created.getId(), task.getId(), member.getId());

        // Member updates assigned task status
        TaskRequest progressReq = new TaskRequest();
        progressReq.setTitle(task.getTitle());
        progressReq.setStatus(TaskStatus.COMPLETED);
        var updatedTask = teamService.updateTeamTaskProgress(member.getUsername(), created.getId(), task.getId(), progressReq);
        assertEquals(TaskStatus.COMPLETED, updatedTask.getStatus());

        // 5. Shared discussion
        TeamDiscussionRequest discReq = new TeamDiscussionRequest();
        discReq.setTitle("Broker TLS Setup");
        discReq.setContent("Switched MQTT broker to port 8883.");
        discReq.setCategory("TECHNICAL");
        discReq.setTaskId(task.getId());
        var discDto = teamService.postDiscussion(member.getUsername(), created.getId(), discReq);
        assertEquals("Broker TLS Setup", discDto.getTitle());

        // 6. Dashboard reflects dynamic state & activity logs
        TeamDashboardDto dashboard = teamService.getTeamDashboard(lead.getUsername(), created.getId());
        assertEquals(1, dashboard.getTotalTasks());
        assertEquals(1, dashboard.getCompletedTasks());
        assertFalse(dashboard.getDiscussions().isEmpty());
        assertTrue(dashboard.getActivityLogs().size() >= 4);

        // 7. Outsider isolation & non-lead role guard
        assertThrows(AccessDeniedException.class,
                () -> teamService.getTeamDashboard(outsider.getUsername(), created.getId()));
        assertThrows(AccessDeniedException.class,
                () -> teamService.inviteMember(member.getUsername(), created.getId(), inviteReq));
    }

    @Test
    @DisplayName("Phase 16: Join Team By Invite Code")
    void testPhase16_JoinByInviteCode() {
        User lead = createTestUser("p16_code_lead@test.com", "p16_code_lead", Role.STUDENT);
        User joiner = createTestUser("p16_code_join@test.com", "p16_code_join", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        createProfile(lead, branch, domain, 2, 12);
        createProfile(joiner, branch, domain, 2, 12);

        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Code Join Team");
        TeamDto team = teamService.createTeam(lead.getUsername(), req);

        TeamDto joined = teamService.joinByInviteCode(joiner.getUsername(), team.getInviteCode());
        assertEquals(2, joined.getActiveMemberCount());
        assertEquals("ACTIVE", joined.getCurrentUserInviteStatus());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 17: Intelligent Learning Assistant
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 17: Rule-Based Learning Path, Progress Tracking, Adaptation & Isolation")
    void testPhase17_LearningPathGenerationAdaptationAndIsolation() {
        User studentA = createTestUser("p17_a@test.com", "p17_a", Role.STUDENT);
        User studentB = createTestUser("p17_b@test.com", "p17_b", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profileA = createProfile(studentA, branch, domain, 1, 10);
        createProfile(studentB, branch, domain, 1, 10);

        Project project = createPrivateProject(studentA, profileA, domain);

        // Seed low quiz score so learning path identifies real gap
        Skill skill = skillRepository.findAll().stream().findFirst().orElseThrow();
        AssessmentResult weakResult = new AssessmentResult();
        weakResult.setStudentProfile(profileA);
        weakResult.setSkill(skill);
        weakResult.setScore(4);
        weakResult.setPercentage(40.0);
        weakResult.setLevel(ProficiencyLevel.BEGINNER);
        assessmentResultRepository.save(weakResult);

        GenerateLearningPathRequest genReq = new GenerateLearningPathRequest();
        genReq.setProjectId(project.getId());
        genReq.setDailyStudyHours(2.0);
        LearningPathResponse path = learningService.generateLearningPath(studentA.getUsername(), genReq);

        assertNotNull(path.getId());
        assertFalse(path.getItems().isEmpty());
        // Must honestly disclose rule-based vs AI when no AI provider key is active
        assertNotNull(path.getGenerationSource());
        assertNotNull(path.getAiProviderUsed());
        assertTrue(path.getTotalEstimatedHours() > 0.0);

        // Update first item to COMPLETED with post-learning score
        Long firstItemId = path.getItems().get(0).getId();
        UpdateLearningItemRequest updateReq = new UpdateLearningItemRequest();
        updateReq.setStatus(LearningItemStatus.COMPLETED);
        updateReq.setPostLearningAssessmentScore(85.0);
        LearningPathResponse updatedPath = learningService.updateLearningItemProgress(
                studentA.getUsername(), firstItemId, updateReq);

        assertTrue(updatedPath.getCompletedHours() > 0.0);
        assertTrue(updatedPath.getCompletionPercentage() > 0.0);

        // Adapt learning path
        LearningPathResponse adapted = learningService.adaptLearningPath(studentA.getUsername(), path.getId());
        assertEquals(path.getId(), adapted.getId());
        assertFalse(adapted.getItems().isEmpty());

        // Student B isolation check
        assertThrows(AccessDeniedException.class,
                () -> learningService.getLearningPath(studentB.getUsername(), path.getId()));
        assertThrows(AccessDeniedException.class,
                () -> learningService.updateLearningItemProgress(studentB.getUsername(), firstItemId, updateReq));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 18: Project Quality & Defense Preparation
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 18: Automated vs Manual Quality Audit, Defense Prep & Viva Q&A")
    void testPhase18_QualityAuditAndDefensePrep() {
        User student = createTestUser("p18_stu@test.com", "p18_stu", Role.STUDENT);
        User other = createTestUser("p18_other@test.com", "p18_other", Role.STUDENT);
        EngineeringBranch branch = getAnyBranch();
        ProjectDomain domain = getAnyDomain(branch);
        StudentProfile profile = createProfile(student, branch, domain, 1, 12);
        createProfile(other, branch, domain, 1, 12);

        Project project = createPrivateProject(student, profile, domain);

        // Seed 1 project requirement so automated check evaluates real DB count
        ProjectRequirement req = new ProjectRequirement();
        req.setProject(project);
        req.setRequirementText("System must generate real-time sensor anomaly threshold alerts within 5s.");
        requirementRepository.save(req);

        QualityAuditResponse audit = qualityDefenseService.evaluateQualityAudit(student.getUsername(), project.getId());
        assertNotNull(audit.getId());
        assertFalse(audit.getItems().isEmpty());

        long autoCount = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.AUTOMATED).count();
        long manualCount = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL).count();
        assertTrue(autoCount >= 4, "Should include automated DB-verified checks");
        assertTrue(manualCount >= 4, "Should clearly separate manual verification checks");

        // Update a MANUAL check item
        QualityCheckItemDto manualItem = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL)
                .findFirst().orElseThrow();
        UpdateQualityItemRequest manualUpdate = new UpdateQualityItemRequest();
        manualUpdate.setStatus(QualityCheckStatus.PASSED);
        manualUpdate.setEvidenceNotes("Verified regression suite and architecture doc.");
        manualUpdate.setArtifactReference("docs/architecture.md");
        QualityAuditResponse afterManual = qualityDefenseService.updateManualCheckItem(
                student.getUsername(), manualItem.getId(), manualUpdate);
        assertTrue(afterManual.getManualScore() > 0.0);

        // Cannot directly mark AUTOMATED item as manual override
        QualityCheckItemDto autoItem = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.AUTOMATED)
                .findFirst().orElseThrow();
        assertThrows(BadRequestException.class,
                () -> qualityDefenseService.updateManualCheckItem(student.getUsername(), autoItem.getId(), manualUpdate));

        // Defense Prep & Viva
        DefensePrepResponse prep = qualityDefenseService.generateOrGetDefensePrep(student.getUsername(), project.getId());
        assertFalse(prep.getReportSections().isEmpty());
        assertFalse(prep.getSlideDeckOutline().isEmpty());
        assertFalse(prep.getVivaQuestions().isEmpty());

        String firstSectionKey = prep.getReportSections().get(0).get("key");
        DefensePrepResponse toggled = qualityDefenseService.toggleReportSection(
                student.getUsername(), project.getId(), firstSectionKey);
        assertTrue(toggled.getCompletedSections().contains(firstSectionKey));

        Long firstVivaId = prep.getVivaQuestions().get(0).getId();
        UpdateVivaQuestionRequest vivaReq = new UpdateVivaQuestionRequest();
        vivaReq.setIsMastered(true);
        vivaReq.setStudentPracticeNotes("Explain MQTT + FastAPI latency pipeline.");
        DefensePrepResponse vivaUpdated = qualityDefenseService.updateVivaQuestion(
                student.getUsername(), firstVivaId, vivaReq);
        assertEquals(1, vivaUpdated.getMasteredQuestionsCount());
        assertTrue(vivaUpdated.getPreparationProgressPercentage() > 0.0);

        // Isolation
        assertThrows(AccessDeniedException.class,
                () -> qualityDefenseService.evaluateQualityAudit(other.getUsername(), project.getId()));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phase 19: Production Readiness & Platform Administration
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Phase 19: Readiness Checks, Backup Manifest, Audit Logs, Sanitized Users & RBAC")
    void testPhase19_PlatformAdminAndSecurity() throws Exception {
        User admin = createTestUser("p19_admin@test.com", "p19_admin", Role.ADMIN);
        User student = createTestUser("p19_stu@test.com", "p19_stu", Role.STUDENT);

        List<Map<String, Object>> checks = platformAdminService.runDeploymentReadinessChecks(admin.getUsername());
        assertFalse(checks.isEmpty());

        Map<String, Object> backup = platformAdminService.createDatabaseBackupRecord(admin.getUsername(), admin);
        assertNotNull(backup.get("backupName"));
        assertEquals("SNAPSHOT_MANIFEST", backup.get("backupType"));

        PlatformOverviewResponse overview = platformAdminService.getPlatformOverview();
        assertEquals("UP", overview.getServiceHealth().get("backendStatus"));
        assertEquals("UP", overview.getServiceHealth().get("dbConnectivity"));
        assertFalse(overview.getReadinessChecks().isEmpty());
        assertFalse(overview.getRecentAuditLogs().isEmpty());
        assertFalse(overview.getBackups().isEmpty());

        // Sanitized users — verify serialized JSON contains zero password/secret strings
        List<AdminUserDto> users = platformAdminService.getAllUsers();
        assertFalse(users.isEmpty());
        String usersJson = objectMapper.writeValueAsString(users);
        assertFalse(usersJson.contains("password"), "AdminUserDto JSON must never expose password");

        // Admin cannot deactivate self
        assertThrows(IllegalStateException.class,
                () -> platformAdminService.toggleUserActive(admin.getId(), false, admin.getUsername()));

        // Toggle student active -> false -> true
        AdminUserDto deactivated = platformAdminService.toggleUserActive(student.getId(), false, admin.getUsername());
        assertFalse(deactivated.getIsActive());
        AdminUserDto reactivated = platformAdminService.toggleUserActive(student.getId(), true, admin.getUsername());
        assertTrue(reactivated.getIsActive());

        // Admin stats include Phase 16-19 counters
        var stats = adminService.getStats();
        assertTrue(stats.getTotalDeploymentChecks() >= checks.size());
        assertTrue(stats.getTotalBackupRecords() >= 1);
        assertTrue(stats.getTotalAuditLogs() >= 2);
    }

    @Test
    @DisplayName("Phase 16-19 Security: Unauthenticated and Non-Admin RBAC Checks via MockMvc")
    void testPhase16To19_MockMvcRbac() throws Exception {
        mockMvc.perform(get("/api/teams"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/learning-assistant/paths"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/platform"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "rbac_student", roles = {"STUDENT"})
    @DisplayName("Phase 19 Security: Student Role Denied /api/admin/platform")
    void testPhase19_StudentDeniedAdminPlatform() throws Exception {
        mockMvc.perform(get("/api/admin/platform"))
                .andExpect(status().isForbidden());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private User createTestUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setUsername(username);
            u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(role);
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain, int teamSize, int weeks) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(user);
            p.setBranch(branch);
            p.setDomain(domain);
            p.setAcademicLevel("UG");
            p.setTeamSize(teamSize);
            p.setAvailableTimeWeeks(weeks);
            p.setInterests("IoT, Predictive Maintenance, Full Stack Systems");
            return studentProfileRepository.save(p);
        });
    }

    private EngineeringBranch getAnyBranch() {
        return branchRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No branches in DB"));
    }

    private ProjectDomain getAnyDomain(EngineeringBranch branch) {
        List<ProjectDomain> domains = domainRepository.findByBranches_Id(branch.getId());
        return domains.isEmpty() ? domainRepository.findAll().get(0) : domains.get(0);
    }

    private Project createPrivateProject(User owner, StudentProfile profile, ProjectDomain domain) {
        return createPrivateProject(profile, domain, "Synthetic Phase 16-19 Engineering Project");
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project p = new Project();
        p.setTitle(title);
        p.setDescription("Synthetic engineering project for integration test verification");
        p.setDomain(domain);
        p.setIsCatalog(false);
        p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM");
        p.setMinTeamSize(1);
        p.setMaxTeamSize(4);
        p.setProblemStatement("Real-time sensor monitoring problem statement");
        p.setTargetStakeholders("Plant engineers");
        p.setProposedSolution("ESP32 + FastAPI + Spring Boot dashboard");
        p.setExpectedOutcomeKpis("Alert latency < 5s");
        p.setTestingValidation("Automated integration tests");
        p.setQualityScore(85.0);
        p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}
