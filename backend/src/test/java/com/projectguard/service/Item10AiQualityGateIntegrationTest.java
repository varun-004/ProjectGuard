package com.projectguard.service;

import com.projectguard.dto.recommendation.GenerateFreshProjectsResponse;
import com.projectguard.dto.recommendation.ProjectRecommendationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class Item10AiQualityGateIntegrationTest {

    @Autowired private AiProjectGeneratorService aiProjectGeneratorService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private StudentProfile createStudent(String ts) {
        User u = new User();
        u.setUsername("test_item10_student_" + ts);
        u.setEmail("test_item10_student_" + ts + "@projectguard.local");
        u.setName("Test Item10 Student");
        u.setPassword(passwordEncoder.encode("StrongPass!123"));
        u.setRole(Role.STUDENT);
        u.setAuthProvider(AuthProvider.LOCAL);
        u.setIsActive(true);
        u = userRepository.save(u);

        StudentProfile p = new StudentProfile();
        p.setUser(u);
        p.setBranch(branchRepository.findAll().get(0));
        p.setDomain(domainRepository.findAll().get(0));
        p.setTechnology(technologyRepository.findAll().get(0));
        p.setAvailableTimeWeeks(14);
        p.setTeamSize(3);
        p = studentProfileRepository.save(p);

        Skill skill = skillRepository.findAll().get(0);
        StudentSkill ss = new StudentSkill();
        ss.setStudentProfile(p);
        ss.setSkill(skill);
        ss.setProficiencyLevel(ProficiencyLevel.INTERMEDIATE);
        ss.setYearsOfExperience(1.5);
        studentSkillRepository.save(ss);
        p.getStudentSkills().add(ss);
        return studentProfileRepository.save(p);
    }

    private String wrapGeminiArray(String innerArrayJson) {
        String escaped = innerArrayJson
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
        return """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "%s"
                          }
                        ]
                      }
                    }
                  ]
                }
                """.formatted(escaped);
    }

    @Test
    void acceptedIdeaPassesQualityGateAndSavesRealEvaluatedScore() {
        String ts = String.valueOf(System.currentTimeMillis());
        StudentProfile profile = createStudent(ts);
        String origProvider = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "aiProvider");
        String origKey = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "geminiApiKey");
        try {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", "gemini");
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", "test-key-item10-ok");

            AiProjectGeneratorService target = AopTestUtils.getUltimateTargetObject(aiProjectGeneratorService);
            AiProjectGeneratorService spyService = Mockito.spy(target);

            String title = "Test Item10 Predictive Thermal Fault Analyzer " + ts;
            String ideaJson = """
                    [{"title":"%s","problemStatement":"Industrial rotating machinery faces unexpected bearing overheating, causing sudden unplanned failure, production latency, and high maintenance loss.","proposedSolution":"Real-time edge temperature ingestion and anomaly prediction service triggering alerts for plant reliability engineers.","targetBranches":["Computer Science"],"technologies":["Python"],"requiredSkills":["Python"],"mvpScope":"Sensor telemetry streaming; Drift anomaly alert rules; Historical fault trend dashboard; Audit logs.","requirements":["Continuous thermal telemetry ingestion","Anomaly threshold alerting"],"targetStakeholders":"Plant reliability engineers, maintenance technicians, and factory operations managers.","evaluationMetrics":"Sub-200ms alert latency and >92%% fault detection precision with 30%% reduction in downtime cost.","testingValidation":"Hardware bench simulation, automated integration test suite, and fault-injection calibration verification.","complexityLevel":"INTERMEDIATE","estimatedWeeks":14,"minTeamSize":2,"maxTeamSize":4,"industryValue":"Reduces unplanned manufacturing downtime."}]
                    """.formatted(title).trim();

            doReturn(wrapGeminiArray(ideaJson)).when(spyService).callGeminiApi(anyString());

            GenerateFreshProjectsResponse resp = spyService.generateForUser(profile.getUser().getEmail(), 1);

            assertEquals(1, resp.getSavedCount(), "Strong idea should pass quality gate and be saved");
            assertEquals(1, resp.getRecommendations().size());
            ProjectRecommendationResponse rec = resp.getRecommendations().get(0);
            Project saved = projectRepository.findById(rec.getProjectId()).orElseThrow();
            assertTrue(Boolean.TRUE.equals(saved.getQualityApproved()));
            assertNotNull(saved.getQualityEvaluation(), "Quality evaluation summary should be stored");
            assertNotEquals(80.0, saved.getQualityScore(),
                    "Quality score should come from ProjectQualityGateService rather than hardcoded 80.0");
            assertTrue(saved.getQualityScore() >= 85.0,
                    "Expected real gate score >= 85 for thorough project, got: " + saved.getQualityScore());
        } finally {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", origProvider);
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", origKey);
        }
    }

    @Test
    void rejectedIdeaFailsQualityGate_isNotSaved_andReturnsGateReasons() {
        String ts = String.valueOf(System.currentTimeMillis() + 1);
        StudentProfile profile = createStudent(ts);
        String origProvider = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "aiProvider");
        String origKey = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "geminiApiKey");
        try {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", "gemini");
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", "test-key-item10-reject");

            AiProjectGeneratorService target = AopTestUtils.getUltimateTargetObject(aiProjectGeneratorService);
            AiProjectGeneratorService spyService = Mockito.spy(target);

            String rejectedTitle = "Test Item10 Student Management CRUD System " + ts;
            String ideaJson = """
                    [{"title":"%s","problemStatement":"Too short problem.","proposedSolution":"Basic CRUD app.","estimatedWeeks":2}]
                    """.formatted(rejectedTitle).trim();

            doReturn(wrapGeminiArray(ideaJson)).when(spyService).callGeminiApi(anyString());

            GenerateFreshProjectsResponse resp = spyService.generateForUser(profile.getUser().getEmail(), 1);

            assertEquals(0, resp.getSavedCount(), "Rejected idea must NOT be saved");
            assertTrue(resp.getRecommendations().isEmpty(), "Rejected idea must NOT be shown in recommendations");
            assertFalse(projectRepository.existsByTitleIgnoreCase(rejectedTitle),
                    "Rejected idea must never be persisted to projects table");
            assertNotNull(resp.getMessage());
            assertTrue(resp.getMessage().toLowerCase().contains("quality gate")
                            || resp.getMessage().toLowerCase().contains("rejected"),
                    "Response message should mention quality gate rejection: " + resp.getMessage());
            assertFalse(resp.getRejectedIdeas().isEmpty(),
                    "Response must return rejectedIdeas with quality gate reasons");
            assertEquals(rejectedTitle, resp.getRejectedIdeas().get(0).getTitle());
            assertFalse(resp.getRejectedIdeas().get(0).getReasons().isEmpty(),
                    "Rejected idea must expose concrete gate failure reasons");
        } finally {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", origProvider);
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", origKey);
        }
    }

    @Test
    void whenQualityGateUnavailable_doesNotSilentlyApproveOrSaveProject() {
        String ts = String.valueOf(System.currentTimeMillis() + 2);
        StudentProfile profile = createStudent(ts);
        AiProjectGeneratorService target = AopTestUtils.getUltimateTargetObject(aiProjectGeneratorService);

        Object origGate = ReflectionTestUtils.getField(target, "projectQualityGateService");
        String origProvider = (String) ReflectionTestUtils.getField(target, "aiProvider");
        String origKey = (String) ReflectionTestUtils.getField(target, "geminiApiKey");
        try {
            ReflectionTestUtils.setField(target, "aiProvider", "gemini");
            ReflectionTestUtils.setField(target, "geminiApiKey", "test-key-item10-nogate");
            ProjectQualityGateService failingGate = mock(ProjectQualityGateService.class);
            when(failingGate.evaluate(any(Project.class))).thenThrow(new IllegalStateException("Quality gate unavailable"));
            ReflectionTestUtils.setField(target, "projectQualityGateService", failingGate);

            AiProjectGeneratorService spyService = Mockito.spy(target);
            String title = "Test Item10 Unverified Idea " + ts;
            String ideaJson = """
                    [{"title":"%s","problemStatement":"Industrial equipment thermal monitoring problem statement with failure loss and safety impact details.","proposedSolution":"Sensor ingestion pipeline with alerting and diagnostic tracking for plant operators.","estimatedWeeks":12}]
                    """.formatted(title).trim();
            doReturn(wrapGeminiArray(ideaJson)).when(spyService).callGeminiApi(anyString());

            GenerateFreshProjectsResponse resp = spyService.generateForUser(profile.getUser().getEmail(), 1);

            assertEquals(0, resp.getSavedCount(), "Must NOT save unverified ideas when quality gate is unavailable");
            assertFalse(projectRepository.existsByTitleIgnoreCase(title),
                    "Project must NOT persist when quality gate fails/unavailable");
            assertFalse(resp.getRejectedIdeas().isEmpty(),
                    "Gate-unavailable rejection should be recorded with reason");
            assertTrue(resp.getRejectedIdeas().get(0).getReasons().stream()
                            .anyMatch(r -> r.toLowerCase().contains("quality gate")),
                    "Rejection reason must explain quality gate unavailability: " + resp.getRejectedIdeas().get(0).getReasons());
        } finally {
            ReflectionTestUtils.setField(target, "projectQualityGateService", origGate);
            ReflectionTestUtils.setField(target, "aiProvider", origProvider);
            ReflectionTestUtils.setField(target, "geminiApiKey", origKey);
        }
    }
}
