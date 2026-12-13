package com.projectguard.service;

import com.projectguard.dto.quality.QualityScoringConfigDto;
import com.projectguard.dto.readiness.ReadinessReportConfigDto;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Intentionally NOT annotated with @Transactional at class level so MockMvc HTTP calls
 * execute with real @Transactional(readOnly = true) MySQL JDBC connections.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class Item1ReadOnlyTransactionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private ProjectQualityAuditRepository qualityAuditRepository;
    @Autowired private PasswordService passwordService;
    @Autowired private JwtService jwtService;

    private String uniqueSuffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private User createTestStudent(String suffix) {
        User u = new User();
        u.setUsername("test_ro_" + suffix);
        u.setEmail("test_ro_" + suffix + "@test.local");
        u.setName("Test RO Student");
        u.setPassword(passwordService.encode("TestPass!123"));
        u.setRole(Role.STUDENT);
        u.setAuthProvider(AuthProvider.LOCAL);
        u.setIsActive(true);
        return userRepository.save(u);
    }

    private StudentProfile createTestProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        StudentProfile p = new StudentProfile();
        p.setUser(user);
        p.setBranch(branch);
        p.setDomain(domain);
        p.setAcademicLevel("UG");
        p.setTeamSize(2);
        p.setAvailableTimeWeeks(12);
        return studentProfileRepository.save(p);
    }

    private Project createTestProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project proj = new Project();
        proj.setTitle(title);
        proj.setDescription("Test project for readOnly transaction verification");
        proj.setProblemStatement("Verify readOnly GET endpoints do not crash with read-only MySQL error");
        proj.setProposedSolution("Real persistence separation");
        proj.setDomain(domain);
        proj.setIsCatalog(false);
        proj.setStudentProfile(profile);
        proj.setComplexityLevel("MEDIUM");
        proj.setQualityScore(82.0);
        proj.setQualityApproved(true);
        proj.setEstimatedWeeks(10);
        proj.setMinTeamSize(1);
        proj.setMaxTeamSize(4);
        return projectRepository.save(proj);
    }

    @Test
    @DisplayName("Item 1.1: GET /api/projects/{id}/risk-score on fresh project must not fail with MySQL read-only 500")
    void testGetRiskScoreOnFreshProject_DoesNotFailReadOnly() throws Exception {
        String s = uniqueSuffix();
        User student = createTestStudent(s);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createTestProfile(student, branch, domain);
        Project project = createTestProject(profile, domain, "test_ro_risk_" + s);
        String token = jwtService.generateToken(student.getUsername(), student.getRole().name());

        mockMvc.perform(get("/api/projects/" + project.getId() + "/risk-score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(project.getId()));
    }

    @Test
    @DisplayName("Item 1.2 & 1.4: Config GET endpoints must return valid config without writing inside readOnly TX")
    void testConfigGettersNeverWriteWhenTableEmpty() {
        QualityScoringConfigRepository qRepo = mock(QualityScoringConfigRepository.class);
        when(qRepo.findTopByIsActiveTrueOrderByUpdatedAtDesc()).thenReturn(Optional.empty());
        QualityEvaluationService qService = new QualityEvaluationService(
                qRepo, mock(ProjectQualityEvaluationRepository.class), mock(ProjectQualityAuditRepository.class),
                mock(ProjectQualityCheckItemRepository.class), mock(ProjectTechValidationRepository.class),
                mock(ProjectRiskRepository.class), mock(PlatformAuditLogRepository.class),
                mock(QualityDefenseService.class), mock(TraceabilityService.class),
                mock(ProjectExecutionService.class), new com.fasterxml.jackson.databind.ObjectMapper()
        );
        QualityScoringConfigDto qDto = qService.getActiveConfig();
        assertNotNull(qDto);
        assertEquals(20.0, qDto.getReqCoverageWeight());
        verify(qRepo, never()).save(any());

        ReadinessReportConfigRepository rRepo = mock(ReadinessReportConfigRepository.class);
        when(rRepo.findTopByIsActiveTrueOrderByUpdatedAtDesc()).thenReturn(Optional.empty());
        ProjectReadinessReportService rService = new ProjectReadinessReportService(
                rRepo, mock(ProjectReadinessReportRepository.class), mock(StudentProjectRecommendationRepository.class),
                mock(ProjectTechValidationRepository.class), mock(ProjectEffortEstimationRepository.class),
                mock(ProjectMilestoneRepository.class), mock(ProjectTaskRepository.class),
                mock(ProjectRiskAssessmentRepository.class), mock(ProjectRiskRepository.class),
                mock(RequirementChangeRequestRepository.class), mock(ProjectQualityEvaluationRepository.class),
                mock(ProjectDefensePrepRepository.class), mock(MlModelService.class),
                mock(TraceabilityService.class), mock(ProjectExecutionService.class),
                mock(PlatformAuditLogRepository.class), new com.fasterxml.jackson.databind.ObjectMapper()
        );
        ReadinessReportConfigDto rDto = rService.getActiveConfig();
        assertNotNull(rDto);
        assertEquals(80.0, rDto.getReadyThreshold());
        verify(rRepo, never()).save(any());
    }

    @Test
    @DisplayName("Item 1.3: GET /api/projects/{id}/quality-audit must not execute SQL UPDATE inside readOnly TX")
    void testGetLatestQualityAudit_DoesNotFlushWriteInReadOnly() throws Exception {
        String s = uniqueSuffix();
        User student = createTestStudent("qa_" + s);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createTestProfile(student, branch, domain);
        Project project = createTestProject(profile, domain, "test_ro_qa_" + s);
        String token = jwtService.generateToken(student.getUsername(), student.getRole().name());

        mockMvc.perform(post("/api/projects/" + project.getId() + "/quality-audit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Force drift on stored audit row so recalculateAuditScoresAndMap dirties the entity if it saves on GET
        ProjectQualityAudit audit = qualityAuditRepository
                .findTopByProjectIdAndStudentProfileIdOrderByLastEvaluatedAtDesc(project.getId(), profile.getId())
                .orElseThrow();
        audit.setSummary("STALE_SUMMARY_" + s);
        qualityAuditRepository.save(audit);

        mockMvc.perform(get("/api/projects/" + project.getId() + "/quality-audit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Item 1.5: GET /api/recommendations/{projectId} must not fail when recommendation is not yet persisted")
    void testGetRecommendationDetail_WhenUnpersisted_DoesNotFailReadOnly() throws Exception {
        String s = uniqueSuffix();
        User student = createTestStudent("rec_" + s);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createTestProfile(student, branch, domain);
        // Set 10 weeks and catalog=false project owned by this student
        Project project = createTestProject(profile, domain, "test_ro_rec_" + s);
        project.setTargetBranches(java.util.List.of(branch));
        project = projectRepository.save(project);
        String token = jwtService.generateToken(student.getUsername(), student.getRole().name());

        mockMvc.perform(get("/api/recommendations/" + project.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(project.getId()));
    }
}

