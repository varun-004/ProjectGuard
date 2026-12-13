package com.projectguard.service;

import com.projectguard.dto.readiness.ProjectReadinessReportDto;
import com.projectguard.dto.readiness.ReadinessDimensionDto;
import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Stage4GroupDReadinessReportTest {

    @Autowired private ProjectReadinessReportService readinessService;
    @Autowired private TraceabilityService traceabilityService;
    @Autowired private QualityEvaluationService qualityEvaluationService;
    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private MockMvc mockMvc;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private ProjectTechValidationRepository techValidationRepository;
    @Autowired private ProjectEffortEstimationRepository effortEstimationRepository;
    @Autowired private ProjectRiskAssessmentRepository riskAssessmentRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectReadinessReportRepository reportRepository;
    @Autowired private ReadinessReportConfigRepository configRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Stage 4 Group D: Never hardcodes 85.0 timeline score when tasks are absent and preserves versions + PDF parity")
    void noHardcodedTimeline85AndPreservesVersionsAndPdfParity() {
        User stu = createUser("test_s4d_stu1@test.com", "test_s4d_stu1", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Readiness Real Data Project");

        ProjectTechValidation tv = new ProjectTechValidation();
        tv.setProject(project); tv.setStudentProfile(profile);
        tv.setOverallScore(88.0); tv.setStatus(TechValidationStatus.VALIDATED);
        tv.setValidatedAt(LocalDateTime.now());
        techValidationRepository.save(tv);

        ProjectEffortEstimation est = new ProjectEffortEstimation();
        est.setProject(project); est.setStudentProfile(profile);
        est.setTotalEstimatedHours(100.0); est.setEstimatedDurationWeeks(5.0);
        est.setEstimatedCompletionDate(LocalDate.now().plusWeeks(5));
        est.setEstimatedAt(LocalDateTime.now());
        effortEstimationRepository.save(est);

        ProjectRiskAssessment ra = new ProjectRiskAssessment();
        ra.setProject(project); ra.setStudentProfile(profile);
        ra.setOverallRiskScore(20.0); ra.setRiskLevel(RiskSeverity.LOW);
        ra.setScheduleRiskScore(20.0); ra.setTechnicalRiskScore(20.0);
        ra.setResourceRiskScore(20.0); ra.setRequirementRiskScore(20.0); ra.setQualityRiskScore(20.0);
        riskAssessmentRepository.save(ra);

        CreateRequirementRequest req = new CreateRequirementRequest();
        req.setTitle("Telemetry Collection"); req.setRequirementText("Read metrics reliably");
        var r1 = traceabilityService.createRequirement(stu.getUsername(), project.getId(), req);
        var d1 = traceabilityService.createDesignItem(stu.getUsername(), project.getId(), designDto("Stream Design"));
        var i1 = traceabilityService.createImplItem(stu.getUsername(), project.getId(), implDto("TelemetryHandler.java"));
        var t1 = traceabilityService.createTestItem(stu.getUsername(), project.getId(), testDto("TelemetryHandlerTest"));
        link(stu.getUsername(), project.getId(), "REQUIREMENT", r1.getId(), "DESIGN", d1.getId());
        link(stu.getUsername(), project.getId(), "DESIGN", d1.getId(), "IMPLEMENTATION", i1.getId());
        link(stu.getUsername(), project.getId(), "IMPLEMENTATION", i1.getId(), "TEST", t1.getId());
        qualityEvaluationService.evaluateProjectQuality(stu.getUsername(), project.getId());
        qualityDefenseService.generateOrGetDefensePrep(stu.getUsername(), project.getId());

        // With 0 execution tasks, Timeline Readiness MUST NOT return hardcoded 85.0
        ProjectReadinessReportDto rptNoTasks = readinessService.generateReport(stu.getUsername(), project.getId());
        ReadinessDimensionDto timelineNoTasks = rptNoTasks.getDimensions().stream()
                .filter(d -> "Timeline Readiness".equals(d.getDimensionName())).findFirst().orElseThrow();
        assertNull(timelineNoTasks.getScore(), "Timeline Readiness must be null/INSUFFICIENT_DATA when no tasks exist, never hardcoded 85.0");
        assertEquals("INSUFFICIENT_DATA", timelineNoTasks.getStatus());

        // Now add 2 real tasks under a milestone: 1 completed, 1 pending on-time -> 50% completion * 0.5 + 100% healthy * 0.5 = 75.0
        ProjectMilestone milestone = new ProjectMilestone();
        milestone.setProject(project); milestone.setStudentProfile(profile);
        milestone.setTitle("Milestone 1"); milestone.setOrderIndex(1);
        milestone.setDueDate(LocalDate.now().plusWeeks(2));
        milestone = milestoneRepository.save(milestone);

        ProjectTask taskDone = new ProjectTask();
        taskDone.setProject(project); taskDone.setStudentProfile(profile); taskDone.setMilestone(milestone);
        taskDone.setTitle("Task Done"); taskDone.setStatus(TaskStatus.COMPLETED);
        taskDone.setDueDate(LocalDate.now().plusDays(3)); taskDone.setEstimatedHours(8.0);
        taskRepository.save(taskDone);

        ProjectTask taskOpen = new ProjectTask();
        taskOpen.setProject(project); taskOpen.setStudentProfile(profile); taskOpen.setMilestone(milestone);
        taskOpen.setTitle("Task Open"); taskOpen.setStatus(TaskStatus.IN_PROGRESS);
        taskOpen.setDueDate(LocalDate.now().plusDays(7)); taskOpen.setEstimatedHours(8.0);
        taskRepository.save(taskOpen);

        ProjectReadinessReportDto rptWithTasks = readinessService.generateReport(stu.getUsername(), project.getId());
        ReadinessDimensionDto timelineWithTasks = rptWithTasks.getDimensions().stream()
                .filter(d -> "Timeline Readiness".equals(d.getDimensionName())).findFirst().orElseThrow();
        assertEquals("AVAILABLE", timelineWithTasks.getStatus());
        assertEquals(75.0, timelineWithTasks.getScore());

        // Report versions preserved
        assertEquals(2, readinessService.getReportHistory(stu.getUsername(), project.getId()).size());

        // PDF parity checks: %PDF-1.4 document contains same report code and weighted score text
        byte[] pdfBytes = readinessService.exportReportPdf(stu.getUsername(), rptWithTasks.getId());
        String pdfContent = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        assertTrue(pdfContent.startsWith("%PDF-1.4"));
        assertTrue(pdfContent.contains(rptWithTasks.getReportCode()));
        assertTrue(pdfContent.contains(String.valueOf(rptWithTasks.getOverallWeightedScore())));
    }

    @Test
    @WithMockUser(username = "test_s4d_get", roles = {"STUDENT"})
    @DisplayName("Stage 4 Group D: GET readiness endpoints do not write default rows")
    void getReadinessEndpointsPersistZeroRows() throws Exception {
        User stu = createUser("test_s4d_get@test.com", "test_s4d_get", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Readiness ReadOnly Project");

        long rptBefore = reportRepository.count();
        long cfgBefore = configRepository.count();

        mockMvc.perform(get("/api/readiness-reports/config")).andExpect(status().isOk());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/readiness-reports/history")).andExpect(status().isOk());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/readiness-reports/compare")).andExpect(status().isNotFound());

        assertEquals(rptBefore, reportRepository.count());
        assertEquals(cfgBefore, configRepository.count());
    }

    private DesignItemDto designDto(String t) { DesignItemDto d = new DesignItemDto(); d.setTitle(t); return d; }
    private ImplItemDto implDto(String ref) { ImplItemDto i = new ImplItemDto(); i.setTitle("Component"); i.setFileOrClassRef(ref); return i; }
    private TestItemDto testDto(String ref) { TestItemDto t = new TestItemDto(); t.setTitle("Suite"); t.setTestReference(ref); t.setExecutionStatus("PASSED"); return t; }
    private void link(String u, Long pid, String st, Long sid, String tt, Long tid) {
        CreateTraceabilityLinkRequest l = new CreateTraceabilityLinkRequest();
        l.setSourceType(st); l.setSourceId(sid); l.setTargetType(tt); l.setTargetId(tid); l.setIsVerified(true);
        traceabilityService.createLink(u, pid, l);
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User(); u.setEmail(email); u.setUsername(username); u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123")); u.setRole(role);
            u.setAuthProvider(AuthProvider.LOCAL); u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile(); p.setUser(user); p.setBranch(branch); p.setDomain(domain);
            p.setAcademicLevel("UG"); p.setTeamSize(1); p.setAvailableTimeWeeks(10);
            return studentProfileRepository.save(p);
        });
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project p = new Project(); p.setTitle(title); p.setDescription("Synthetic readiness test project");
        p.setProblemStatement("Readiness test problem"); p.setProposedSolution("Readiness solution");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(82.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}
