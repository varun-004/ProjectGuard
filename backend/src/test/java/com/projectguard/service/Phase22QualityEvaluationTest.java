package com.projectguard.service;

import com.projectguard.dto.quality.QualityEvaluationResponseDto;
import com.projectguard.dto.quality.QualityScoringConfigDto;
import com.projectguard.dto.quality.UpdateQualityItemRequest;
import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Phase22QualityEvaluationTest {

    @Autowired private QualityEvaluationService evaluationService;
    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private TraceabilityService traceabilityService;
    @Autowired private MockMvc mockMvc;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Phase 22: Integrated Quality Scoring, NOT_AVAILABLE Static Analysis Honesty & Score Delta History")
    void testPhase22_QualityEvaluationAndHistory() {
        User student = createUser("p22_stu@test.com", "p22_stu", Role.STUDENT);
        User admin = createUser("p22_admin@test.com", "p22_admin", Role.ADMIN);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(student, branch, domain);
        Project project = createPrivateProject(profile, domain);

        // Initial evaluation before Phase 18 manual checks or traceability links
        QualityEvaluationResponseDto eval1 = evaluationService.evaluateProjectQuality(student.getUsername(), project.getId());
        assertNotNull(eval1.getId());
        assertNull(eval1.getScoreDeltaFromPrevious());

        var codeQualityCat = eval1.getCategories().stream()
                .filter(c -> c.getCategory().contains("Code Quality")).findFirst().orElseThrow();
        // Must honestly show NOT_AVAILABLE when no static analyzer is configured and manual review pending
        assertNull(codeQualityCat.getScore());
        assertEquals("NOT_AVAILABLE", codeQualityCat.getEvidenceMode());

        // Now add traced requirement -> design -> impl -> PASSED test AND verify Phase 18 Security + Code Review manually
        CreateRequirementRequest req = new CreateRequirementRequest();
        req.setTitle("Quality Auth Flow"); req.setRequirementText("Verify RBAC rules");
        var r1 = traceabilityService.createRequirement(student.getUsername(), project.getId(), req);
        var d1 = traceabilityService.createDesignItem(student.getUsername(), project.getId(), designDto("Auth Design"));
        var i1 = traceabilityService.createImplItem(student.getUsername(), project.getId(), implDto("SecurityConfig"));
        var t1 = traceabilityService.createTestItem(student.getUsername(), project.getId(), testDto("SecurityTest"));

        link(student.getUsername(), project.getId(), "REQUIREMENT", r1.getId(), "DESIGN", d1.getId());
        link(student.getUsername(), project.getId(), "DESIGN", d1.getId(), "IMPLEMENTATION", i1.getId());
        link(student.getUsername(), project.getId(), "IMPLEMENTATION", i1.getId(), "TEST", t1.getId());

        // Verify Phase 18 manual SECURITY_PERFORMANCE check
        var audit = qualityDefenseService.getLatestQualityAudit(student.getUsername(), project.getId());
        var secCheck = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL && "SECURITY_PERFORMANCE".equals(i.getCategory()))
                .findFirst().orElseThrow();
        UpdateQualityItemRequest passReq = new UpdateQualityItemRequest();
        passReq.setStatus(QualityCheckStatus.PASSED);
        passReq.setEvidenceNotes("Verified JWT & RBAC constraints");
        qualityDefenseService.updateManualCheckItem(student.getUsername(), secCheck.getId(), passReq);

        // Re-evaluate -> score should improve and record positive delta
        QualityEvaluationResponseDto eval2 = evaluationService.evaluateProjectQuality(student.getUsername(), project.getId());
        assertNotNull(eval2.getScoreDeltaFromPrevious());
        assertTrue(eval2.getOverallQualityScore() > eval1.getOverallQualityScore());
        assertEquals(2, evaluationService.getEvaluationHistory(student.getUsername(), project.getId()).size());

        // Admin weight validation (reject sum != 100)
        QualityScoringConfigDto badCfg = new QualityScoringConfigDto();
        badCfg.setReqCoverageWeight(50.0);
        assertThrows(BadRequestException.class, () -> evaluationService.updateConfig(admin.getUsername(), badCfg));

        QualityScoringConfigDto validCfg = new QualityScoringConfigDto();
        validCfg.setReqCoverageWeight(25.0);
        validCfg.setTestingWeight(20.0);
        validCfg.setDocumentationWeight(15.0);
        validCfg.setArchitectureWeight(15.0);
        validCfg.setSecurityWeight(15.0);
        validCfg.setCodeQualityWeight(10.0);
        assertEquals(25.0, evaluationService.updateConfig(admin.getUsername(), validCfg).getReqCoverageWeight());
    }

    @Test
    @WithMockUser(username = "p22_stu_rbac", roles = {"STUDENT"})
    @DisplayName("Phase 22 Security: Students Cannot Update Quality Scoring Weights")
    void testPhase22_StudentDeniedAdminConfigUpdate() throws Exception {
        mockMvc.perform(put("/api/quality-evaluation/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reqCoverageWeight\":25,\"testingWeight\":20,\"documentationWeight\":15,\"architectureWeight\":15,\"securityWeight\":15,\"codeQualityWeight\":10}"))
                .andExpect(status().isForbidden());
    }

    private DesignItemDto designDto(String t) { DesignItemDto d = new DesignItemDto(); d.setTitle(t); return d; }
    private ImplItemDto implDto(String t) { ImplItemDto i = new ImplItemDto(); i.setTitle(t); i.setFileOrClassRef("SecurityConfig.java"); return i; }
    private TestItemDto testDto(String t) { TestItemDto tt = new TestItemDto(); tt.setTitle(t); tt.setTestReference("SecTest"); tt.setExecutionStatus("PASSED"); return tt; }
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
        Project p = new Project(); p.setTitle("Phase 22 Quality Project"); p.setDescription("Synthetic test project");
        p.setProblemStatement("Quality test problem"); p.setProposedSolution("Quality solution");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(80.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

