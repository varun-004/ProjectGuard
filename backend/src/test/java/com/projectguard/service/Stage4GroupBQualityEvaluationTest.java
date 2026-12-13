package com.projectguard.service;

import com.projectguard.dto.quality.QualityEvaluationResponseDto;
import com.projectguard.dto.quality.UpdateQualityItemRequest;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Stage4GroupBQualityEvaluationTest {

    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private QualityEvaluationService qualityEvaluationService;
    @Autowired private MockMvc mockMvc;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;
    @Autowired private ProjectDefensePrepRepository defensePrepRepository;
    @Autowired private ProjectQualityAuditRepository qualityAuditRepository;
    @Autowired private QualityScoringConfigRepository configRepository;
    @Autowired private ProjectQualityEvaluationRepository qualityEvaluationRepository;

    @Test
    @DisplayName("Stage 4 Group B: Rejects meaningless or empty manual evidence for PASSED status")
    void rejectsMeaninglessManualEvidenceOnPassed() {
        User stu = createUser("test_s4b_stu1@test.com", "test_s4b_stu1", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Manual Evidence Project");

        var audit = qualityDefenseService.evaluateQualityAudit(stu.getUsername(), project.getId());
        var manualItem = audit.getItems().stream()
                .filter(i -> i.getVerificationMode() == VerificationMode.MANUAL)
                .findFirst().orElseThrow();

        for (String badNote : new String[]{"", "   ", "ok", "done", "n/a", "todo", "test", "passed", "yes"}) {
            UpdateQualityItemRequest req = new UpdateQualityItemRequest();
            req.setStatus(QualityCheckStatus.PASSED);
            req.setEvidenceNotes(badNote);
            assertThrows(BadRequestException.class,
                    () -> qualityDefenseService.updateManualCheckItem(stu.getUsername(), manualItem.getId(), req),
                    "Should reject PASSED with meaningless note: '" + badNote + "'");
        }

        UpdateQualityItemRequest nullNotesReq = new UpdateQualityItemRequest();
        nullNotesReq.setStatus(QualityCheckStatus.PASSED);
        assertThrows(BadRequestException.class,
                () -> qualityDefenseService.updateManualCheckItem(stu.getUsername(), manualItem.getId(), nullNotesReq));

        UpdateQualityItemRequest validReq = new UpdateQualityItemRequest();
        validReq.setStatus(QualityCheckStatus.PASSED);
        validReq.setEvidenceNotes("Reviewed architecture ERD diagram against entity constraints and foreign keys.");
        validReq.setArtifactReference("docs/architecture/erd-review.md");
        var updated = qualityDefenseService.updateManualCheckItem(stu.getUsername(), manualItem.getId(), validReq);
        assertTrue(updated.getManualScore() > 0.0);
    }

    @Test
    @WithMockUser(username = "test_s4b_get", roles = {"STUDENT"})
    @DisplayName("Stage 4 Group B: GET defense-prep, quality-audit, history and config do not persist default rows")
    void getEndpointsDoNotPersistDefaultRows() throws Exception {
        User stu = createUser("test_s4b_get@test.com", "test_s4b_get", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Read-Only GET Quality Project");

        long prepBefore = defensePrepRepository.count();
        long auditBefore = qualityAuditRepository.count();
        long evalBefore = qualityEvaluationRepository.count();
        long cfgBefore = configRepository.count();

        mockMvc.perform(get("/api/projects/" + project.getId() + "/defense-prep"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/quality-audit"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/quality-evaluation/history"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/quality-evaluation/config"))
                .andExpect(status().isOk());

        assertEquals(prepBefore, defensePrepRepository.count(), "GET defense-prep must not insert a row");
        assertEquals(auditBefore, qualityAuditRepository.count(), "GET quality-audit must not insert a row");
        assertEquals(evalBefore, qualityEvaluationRepository.count(), "GET quality-evaluation/history must not insert a row");
        assertEquals(cfgBefore, configRepository.count(), "GET quality-evaluation/config must not insert default row");

        // Explicit POST generates & persists defense prep
        mockMvc.perform(post("/api/projects/" + project.getId() + "/defense-prep"))
                .andExpect(status().isOk());
        assertEquals(prepBefore + 1, defensePrepRepository.count());

        // Subsequent GET returns 200 without creating duplicates
        mockMvc.perform(get("/api/projects/" + project.getId() + "/defense-prep"))
                .andExpect(status().isOk());
        assertEquals(prepBefore + 1, defensePrepRepository.count());
    }

    @Test
    @DisplayName("Stage 4 Group B: Quality evaluation exposes transparent weights snapshot and preserves history")
    void weightedScoreTransparentAndHistoryPreserved() {
        User stu = createUser("test_s4b_w@test.com", "test_s4b_w", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Weighted History Project");

        QualityEvaluationResponseDto e1 = qualityEvaluationService.evaluateProjectQuality(stu.getUsername(), project.getId());
        QualityEvaluationResponseDto e2 = qualityEvaluationService.evaluateProjectQuality(stu.getUsername(), project.getId());

        assertNotNull(e1.getWeightsSnapshot());
        assertFalse(e1.getWeightsSnapshot().isEmpty());
        double sumWeights = e1.getWeightsSnapshot().values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(100.0, sumWeights, 0.1);
        assertEquals(2, qualityEvaluationService.getEvaluationHistory(stu.getUsername(), project.getId()).size());
        assertEquals(e2.getId(), qualityEvaluationService.getEvaluationHistory(stu.getUsername(), project.getId()).get(0).getId());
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
        Project p = new Project(); p.setTitle(title); p.setDescription("Synthetic quality test project");
        p.setProblemStatement("Quality test problem"); p.setProposedSolution("Quality test solution");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(80.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}
