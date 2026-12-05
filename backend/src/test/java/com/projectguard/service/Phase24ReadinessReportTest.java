package com.projectguard.service;

import com.projectguard.dto.quality.UpdateQualityItemRequest;
import com.projectguard.dto.readiness.ProjectReadinessReportDto;
import com.projectguard.dto.readiness.ReadinessComparisonDto;
import com.projectguard.dto.readiness.ReadinessReportConfigDto;
import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Phase24ReadinessReportTest {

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
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Phase 24: INSUFFICIENT_DATA Guard -> Populated Readiness Report, Comparison, PDF Export & Isolation")
    void testPhase24_ReadinessReportAndPdfExport() {
        User stuA = createUser("p24_a@test.com", "p24_a", Role.STUDENT);
        User stuB = createUser("p24_b@test.com", "p24_b", Role.STUDENT);
        User admin = createUser("p24_admin@test.com", "p24_admin", Role.ADMIN);

        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profA = createProfile(stuA, branch, domain);
        createProfile(stuB, branch, domain);
        Project project = createPrivateProject(profA, domain);

        // 1. Fresh project with sparse evidence MUST return INSUFFICIENT_DATA (never fake 0/100)
        ProjectReadinessReportDto emptyReport = readinessService.generateReport(stuA.getUsername(), project.getId());
        assertEquals(ReadinessVerdict.INSUFFICIENT_DATA, emptyReport.getFinalVerdict());
        assertFalse(emptyReport.getMissingEvidence().isEmpty());

        // 2. Populate authentic telemetry across Phases 13, 14, 11, 21, 22, 23
        ProjectTechValidation tv = new ProjectTechValidation();
        tv.setProject(project); tv.setStudentProfile(profA);
        tv.setOverallScore(88.0); tv.setStatus(TechValidationStatus.VALIDATED);
        tv.setValidatedAt(LocalDateTime.now());
        techValidationRepository.save(tv);

        ProjectEffortEstimation est = new ProjectEffortEstimation();
        est.setProject(project); est.setStudentProfile(profA);
        est.setTotalEstimatedHours(120.0); est.setEstimatedDurationWeeks(6.0);
        est.setEstimatedCompletionDate(LocalDate.now().plusWeeks(6));
        est.setEstimatedAt(LocalDateTime.now());
        effortEstimationRepository.save(est);

        ProjectRiskAssessment ra = new ProjectRiskAssessment();
        ra.setProject(project); ra.setStudentProfile(profA);
        ra.setOverallRiskScore(18.0); ra.setRiskLevel(RiskSeverity.LOW);
        ra.setScheduleRiskScore(15.0); ra.setTechnicalRiskScore(20.0);
        ra.setResourceRiskScore(15.0); ra.setRequirementRiskScore(20.0); ra.setQualityRiskScore(20.0);
        riskAssessmentRepository.save(ra);

        // Phase 21 full trace
        CreateRequirementRequest req = new CreateRequirementRequest();
        req.setTitle("Sensor Anomaly Detection"); req.setRequirementText("Detect anomaly events accurately");
        var r1 = traceabilityService.createRequirement(stuA.getUsername(), project.getId(), req);
        var d1 = traceabilityService.createDesignItem(stuA.getUsername(), project.getId(), designDto("Stream Design"));
        var i1 = traceabilityService.createImplItem(stuA.getUsername(), project.getId(), implDto("TelemetryService"));
        var t1 = traceabilityService.createTestItem(stuA.getUsername(), project.getId(), testDto("TelemetryTest"));
        link(stuA.getUsername(), project.getId(), "REQUIREMENT", r1.getId(), "DESIGN", d1.getId());
        link(stuA.getUsername(), project.getId(), "DESIGN", d1.getId(), "IMPLEMENTATION", i1.getId());
        link(stuA.getUsername(), project.getId(), "IMPLEMENTATION", i1.getId(), "TEST", t1.getId());

        // Phase 22 & 23
        qualityEvaluationService.evaluateProjectQuality(stuA.getUsername(), project.getId());
        var prep = qualityDefenseService.generateOrGetDefensePrep(stuA.getUsername(), project.getId());
        qualityDefenseService.toggleReportSection(stuA.getUsername(), project.getId(), prep.getReportSections().get(0).get("key"));

        // 3. Re-generate report -> should meet minimum dimensions and compute weighted verdict
        ProjectReadinessReportDto fullReport = readinessService.generateReport(stuA.getUsername(), project.getId());
        assertNotEquals(ReadinessVerdict.INSUFFICIENT_DATA, fullReport.getFinalVerdict());
        assertNotNull(fullReport.getOverallWeightedScore());
        assertTrue(fullReport.getAvailableDimensionsCount() >= 5);

        // Compare latest vs previous report
        ReadinessComparisonDto cmp = readinessService.compareReports(stuA.getUsername(), project.getId());
        assertNotNull(cmp.getCurrentReport());
        assertNotNull(cmp.getPreviousReport());

        // 4. Genuine PDF export verification (%PDF-1.4 header)
        byte[] pdfBytes = readinessService.exportReportPdf(stuA.getUsername(), fullReport.getId());
        assertTrue(pdfBytes.length > 500);
        String header = new String(pdfBytes, 0, 8, StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF-1.4"), "Exported bytes must be a valid PDF 1.4 document");

        // 5. Ownership isolation
        assertThrows(AccessDeniedException.class,
                () -> readinessService.getReportById(stuB.getUsername(), fullReport.getId()));
        assertThrows(AccessDeniedException.class,
                () -> readinessService.exportReportPdf(stuB.getUsername(), fullReport.getId()));

        // 6. Admin config update
        ReadinessReportConfigDto cfg = readinessService.getActiveConfig();
        cfg.setReadyThreshold(82.0);
        assertEquals(82.0, readinessService.updateConfig(admin.getUsername(), cfg).getReadyThreshold());
    }

    @Test
    @WithMockUser(username = "p24_stu_rbac", roles = {"STUDENT"})
    @DisplayName("Phase 24 Security: Student Cannot Update Readiness Threshold Config")
    void testPhase24_StudentDeniedAdminConfig() throws Exception {
        mockMvc.perform(put("/api/readiness-reports/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"feasibilityWeight\":10,\"skillReadinessWeight\":12,\"techFitWeight\":12,\"timelineReadinessWeight\":12,\"riskStatusWeight\":12,\"reqCoverageWeight\":10,\"traceabilityWeight\":12,\"qualityWeight\":12,\"defenseWeight\":8}"))
                .andExpect(status().isForbidden());
    }

    private DesignItemDto designDto(String t) { DesignItemDto d = new DesignItemDto(); d.setTitle(t); return d; }
    private ImplItemDto implDto(String t) { ImplItemDto i = new ImplItemDto(); i.setTitle(t); i.setFileOrClassRef("TelemetryService.java"); return i; }
    private TestItemDto testDto(String t) { TestItemDto tt = new TestItemDto(); tt.setTitle(t); tt.setTestReference("TelemetryTest"); tt.setExecutionStatus("PASSED"); return tt; }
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

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain) {
        Project p = new Project(); p.setTitle("Phase 24 Unified Telemetry"); p.setDescription("Synthetic Phase 24 project");
        p.setProblemStatement("Unified readiness validation"); p.setProposedSolution("Integrated Spring + ML dashboard");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(85.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

