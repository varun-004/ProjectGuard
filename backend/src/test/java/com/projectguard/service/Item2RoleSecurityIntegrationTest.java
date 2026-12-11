package com.projectguard.service;

import com.projectguard.entity.User;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class Item2RoleSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordService passwordService;
    @Autowired private JwtService jwtService;

    private String studentToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        User student = userRepository.findByUsername("test_rbac_student").orElseGet(() -> {
            User u = new User();
            u.setUsername("test_rbac_student");
            u.setEmail("test_rbac_student@test.local");
            u.setName("Test RBAC Student");
            u.setPassword(passwordService.encode("TestPass!123"));
            u.setRole(Role.STUDENT);
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setIsActive(true);
            return userRepository.save(u);
        });
        User admin = userRepository.findByUsername("test_rbac_admin").orElseGet(() -> {
            User u = new User();
            u.setUsername("test_rbac_admin");
            u.setEmail("test_rbac_admin@test.local");
            u.setName("Test RBAC Admin");
            u.setPassword(passwordService.encode("TestPass!123"));
            u.setRole(Role.ADMIN);
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setIsActive(true);
            return userRepository.save(u);
        });
        studentToken = jwtService.generateToken(student.getUsername(), student.getRole().name());
        adminToken = jwtService.generateToken(admin.getUsername(), admin.getRole().name());
    }

    @Test
    @DisplayName("Item 2: Unauthenticated requests receive 401 on protected admin and student APIs")
    void testUnauthenticatedReceives401() throws Exception {
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/risks/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/platform")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ml-dataset/governance/quality")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ml-model/train")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/assessments/skills")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/recommendations")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Item 2: STUDENT receives 403 Forbidden on every admin endpoint family")
    void testStudentDeniedOnAllAdminEndpoints() throws Exception {
        String auth = "Bearer " + studentToken;
        mockMvc.perform(get("/api/admin/stats").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/risks/overview").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/platform").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/deployment-checks").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/database-backup").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/audit-logs").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-dataset/governance/quality").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-dataset/pending-outcomes").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-dataset/outcome/pending-verifications").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ml-dataset/prepare").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-dataset/split").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ml-dataset/pipeline/trigger").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ml-model/train").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-model/versions").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/quality-evaluation/config").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reqCoverageWeight\":20,\"testingWeight\":20,\"documentationWeight\":15,\"architectureWeight\":20,\"securityWeight\":15,\"codeQualityWeight\":10}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/readiness-reports/config").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"feasibilityWeight\":10,\"skillReadinessWeight\":12,\"techFitWeight\":12,\"timelineReadinessWeight\":12,\"riskStatusWeight\":12,\"reqCoverageWeight\":10,\"traceabilityWeight\":12,\"qualityWeight\":12,\"defenseWeight\":8}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Item 2: ADMIN receives 403 Forbidden on student-only endpoints")
    void testAdminDeniedOnStudentOnlyEndpoints() throws Exception {
        String auth = "Bearer " + adminToken;
        mockMvc.perform(get("/api/students/me").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/assessments/skills").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/assessments/my-results").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/recommendations").header("Authorization", auth)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ml-dataset/register").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":1,\"availableHoursPerWeek\":15}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ml-dataset/outcome/my-submissions").header("Authorization", auth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/learning-assistant/paths").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isForbidden());
    }
}

