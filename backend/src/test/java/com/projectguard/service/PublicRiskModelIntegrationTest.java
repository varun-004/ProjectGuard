package com.projectguard.service;

import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class PublicRiskModelIntegrationTest {

    private static final String REQUIRED_LABEL = "Estimated from public IT-project data. Not a ProjectGuard-verified model.";

    @Autowired private MlModelService mlModelService;
    @Autowired private MlDatasetService mlDatasetService;
    @Autowired private MlDatasetRepository mlDatasetRepository;
    @Autowired private MockMvc mockMvc;

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectEffortEstimationRepository effortEstimationRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Public Risk Model: missing effort returns INSUFFICIENT_INPUT cleanly and never touches production ml_dataset gate")
    void publicRiskMissingEffortAndGateIsolation() {
        User stu = createUser("test_pubrisk_stu1@test.com", "test_pubrisk_stu1", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Public Risk Sparse Project");

        long dsBefore = mlDatasetRepository.count();
        long readyBefore = mlDatasetService.getStatistics().getTrainingReadyRecords();

        Map<String, Object> result = mlModelService.predictPublicRiskForStudent(stu.getUsername(), project.getId());
        assertEquals("INSUFFICIENT_INPUT", result.get("status"));
        assertEquals(REQUIRED_LABEL, result.get("label"));
        assertEquals(Boolean.TRUE, result.get("production_gate_isolated"));
        @SuppressWarnings("unchecked")
        var missing = (java.util.List<String>) result.get("missing_features");
        assertNotNull(missing);
        assertTrue(missing.contains("planned_effort_hours"));

        assertEquals(dsBefore, mlDatasetRepository.count(), "Public risk model must never create ml_dataset records");
        assertEquals(readyBefore, mlDatasetService.getStatistics().getTrainingReadyRecords());
    }

    @Test
    @WithMockUser(username = "test_pubrisk_stu2", roles = {"STUDENT"})
    @DisplayName("Public Risk Model: HTTP endpoints accessible by STUDENT, unreachable degrades honestly, zero DB writes")
    void publicRiskHttpEndpointsAndDegradedState() throws Exception {
        User stu = createUser("test_pubrisk_stu2@test.com", "test_pubrisk_stu2", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Public Risk Full Effort Project");

        ProjectEffortEstimation est = new ProjectEffortEstimation();
        est.setProject(project);
        est.setStudentProfile(profile);
        est.setTotalEstimatedHours(180.0);
        est.setEstimatedDurationWeeks(10.0);
        est.setEstimatedCompletionDate(LocalDate.now().plusWeeks(10));
        est.setEstimatedAt(LocalDateTime.now());
        effortEstimationRepository.save(est);

        long dsBefore = mlDatasetRepository.count();

        mockMvc.perform(get("/api/ml-model/public-risk/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value(REQUIRED_LABEL))
                .andExpect(jsonPath("$.production_gate_isolated").value(true));

        mockMvc.perform(get("/api/ml-model/public-risk/project/" + project.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value(REQUIRED_LABEL))
                .andExpect(jsonPath("$.production_gate_isolated").value(true))
                .andExpect(jsonPath("$.project_id").value(project.getId()));

        assertEquals(dsBefore, mlDatasetRepository.count(), "Public risk HTTP calls must never write to ml_dataset");
    }

    @Test
    @DisplayName("Public Risk Model: unauthenticated callers receive 401")
    void publicRiskRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/ml-model/public-risk/status"))
                .andExpect(status().isUnauthorized());
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email); u.setUsername(username); u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(role); u.setAuthProvider(AuthProvider.LOCAL); u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(user); p.setBranch(branch); p.setDomain(domain);
            p.setAcademicLevel("UG"); p.setTeamSize(3); p.setAvailableTimeWeeks(12);
            return studentProfileRepository.save(p);
        });
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project p = new Project();
        p.setTitle(title); p.setDescription("Synthetic public risk model integration test project");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setEstimatedWeeks(12);
        p.setQualityScore(82.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

