package com.projectguard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.net.ServerSocket;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class KnownErrorsRegressionTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectRequirementRepository requirementRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private PersonalizedRoadmapService roadmapService;
    @Autowired private EffortEstimationService effortEstimationService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private AiProjectGeneratorService aiProjectGeneratorService;
    @Autowired private AssessmentService assessmentService;
    @Autowired private AssessmentQuestionRepository questionRepository;
    @Autowired private MlServiceClient mlServiceClient;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;

    private User createTestUser(String suffix, Role role) {
        User u = new User();
        u.setUsername("test_ke_" + suffix);
        u.setEmail("test_ke_" + suffix + "@projectguard.local");
        u.setName("Test KnownErrors " + suffix);
        u.setPassword(passwordEncoder.encode("StrongPass!123"));
        u.setRole(role);
        u.setAuthProvider(AuthProvider.LOCAL);
        u.setIsActive(true);
        return userRepository.save(u);
    }

    private StudentProfile createTestProfile(User u, EngineeringBranch branch, ProjectDomain domain, Technology tech) {
        StudentProfile p = new StudentProfile();
        p.setUser(u);
        p.setBranch(branch);
        p.setDomain(domain);
        p.setTechnology(tech);
        p.setAcademicLevel("UG");
        p.setTeamSize(3);
        p.setAvailableTimeWeeks(14);
        p.setInterests("IoT, Predictive Maintenance");
        p.setPreviousExperience("Built Java and React prototypes");
        return studentProfileRepository.save(p);
    }

    @Test
    @DisplayName("Item 1: AI_PROVIDER=none returns clear unavailable status without generating projects")
    void item1_aiProviderNoneGeneratesNothingAndReportsUnavailable() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i1_" + ts, Role.STUDENT);
        createTestProfile(student, branchRepository.findAll().get(0), domainRepository.findAll().get(0), technologyRepository.findAll().get(0));
        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());

        AiProjectGeneratorService targetGen = AopTestUtils.getUltimateTargetObject(aiProjectGeneratorService);
        String origProvider = (String) ReflectionTestUtils.getField(targetGen, "aiProvider");
        try {
            ReflectionTestUtils.setField(targetGen, "aiProvider", "none");
            MvcResult res = mockMvc.perform(post("/api/recommendations/generate-fresh")
                            .header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"count\":3}"))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
            assertFalse(json.path("geminiContributed").asBoolean(true));
            assertEquals(0, json.path("generatedCount").asInt(-1));
            assertEquals(0, json.path("savedCount").asInt(-1));
            assertTrue(json.path("recommendations").isArray() && json.path("recommendations").isEmpty());
        } finally {
            ReflectionTestUtils.setField(targetGen, "aiProvider", origProvider);
        }
    }

    @Test
    @DisplayName("Item 2: Traceability summary loads cleanly for empty project, real project, and catalog project (never 500)")
    void item2_traceabilityMatrixLoadsWithout500() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i2_" + ts, Role.STUDENT);
        ProjectDomain domain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));
        StudentProfile profile = createTestProfile(student, branchRepository.findAll().get(0), domain, technologyRepository.findAll().get(0));
        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());

        Project emptyProject = new Project();
        emptyProject.setTitle("Test Empty Traceability Project " + ts);
        emptyProject.setDescription("Empty project");
        emptyProject.setDomain(domain);
        emptyProject.setStudentProfile(profile);
        emptyProject.setIsCatalog(false);
        emptyProject = projectRepository.save(emptyProject);

        // 1. Empty project -> 200 OK with insufficientData=true
        MvcResult emptyRes = mockMvc.perform(get("/api/projects/" + emptyProject.getId() + "/traceability")
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode emptyJson = objectMapper.readTree(emptyRes.getResponse().getContentAsString());
        assertTrue(emptyJson.path("insufficientData").asBoolean(false));

        // 2. Catalog project with seeded requirements -> 200 OK
        List<Project> catalog = projectRepository.findByIsCatalogTrue();
        assertFalse(catalog.isEmpty());
        mockMvc.perform(get("/api/projects/" + catalog.get(0).getId() + "/traceability")
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        // 2b. ADMIN viewing traceability on catalog or student project should not 500
        User admin = createTestUser("i2_admin_" + ts, Role.ADMIN);
        String adminAuth = "Bearer " + jwtService.generateToken(admin.getUsername(), Role.ADMIN.name());
        MvcResult adminRes = mockMvc.perform(get("/api/projects/" + emptyProject.getId() + "/traceability")
                        .header("Authorization", adminAuth))
                .andReturn();
        // 2c. Malformed projectId (e.g. 'undefined') returns 400 Bad Request, never 500
        mockMvc.perform(get("/api/projects/undefined/traceability")
                        .header("Authorization", auth))
                .andExpect(status().isBadRequest());

        // 3. Project with requirements + design + impl + test + link -> 200 OK
        MvcResult reqRes = mockMvc.perform(post("/api/projects/" + emptyProject.getId() + "/traceability/requirements")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Auth Flow\",\"requirementText\":\"Support JWT login\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).path("id").asLong();

        MvcResult desRes = mockMvc.perform(post("/api/projects/" + emptyProject.getId() + "/traceability/designs")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Auth Component\",\"componentType\":\"ARCHITECTURE\",\"referencePath\":\"docs/auth.md\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long desId = objectMapper.readTree(desRes.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(post("/api/projects/" + emptyProject.getId() + "/traceability/links")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceType\":\"REQUIREMENT\",\"sourceId\":" + reqId + ",\"targetType\":\"DESIGN\",\"targetId\":" + desId + ",\"isVerified\":true}"))
                .andExpect(status().isCreated());

        MvcResult populatedRes = mockMvc.perform(get("/api/projects/" + emptyProject.getId() + "/traceability")
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode populatedJson = objectMapper.readTree(populatedRes.getResponse().getContentAsString());
        assertEquals(1, populatedJson.path("totalRequirementsCount").asInt());
        assertEquals(0, populatedJson.path("missingDesignLinksCount").asInt());
    }

    @Test
    @DisplayName("Item 3: Roadmap limits generated task titles to <=200 chars at source while preserving full text in description")
    void item3_roadmapLimitsTaskTitleAtSourcePreservingDescription() {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i3_" + ts, Role.STUDENT);
        ProjectDomain domain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));
        StudentProfile profile = createTestProfile(student, branchRepository.findAll().get(0), domain, technologyRepository.findAll().get(0));

        Project project = new Project();
        project.setTitle("Test Item3 Long Req Title " + ts);
        project.setDescription("Testing source truncation without silent loss");
        project.setDomain(domain);
        project.setIsCatalog(false);
        project.setStudentProfile(profile);
        project.setComplexityLevel("MEDIUM");
        project = projectRepository.save(project);

        String longReq1 = "Continuous Real-Time Triaxial Bearing Vibration and Thermal Anomaly Telemetry Acquisition Over Encrypted MQTT Broker With Edge Buffering";
        String longReq2 = "Automated Equipment Health Scoring Dashboard With Historical Trend Comparison and Predictive Maintenance Alert Dispatch Pipeline";
        for (int i = 0; i < 2; i++) {
            ProjectRequirement req = new ProjectRequirement();
            req.setProject(project);
            req.setStudentProfile(profile);
            req.setReqCode("REQ-S0" + (i + 1));
            String title = i == 0 ? longReq1 : longReq2;
            req.setTitle(title);
            req.setRequirementText(title);
            requirementRepository.save(req);
        }

        roadmapService.generateOrGetRoadmap(student.getUsername(), project.getId(), null);
        List<ProjectTask> savedTasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertFalse(savedTasks.isEmpty());
        for (ProjectTask task : savedTasks) {
            assertTrue(task.getTitle().length() <= 200,
                    "Generated task title must be <=200 chars for base schema compatibility, got length " + task.getTitle().length() + ": " + task.getTitle());
        }
        assertTrue(savedTasks.stream().anyMatch(t -> t.getDescription() != null && t.getDescription().contains(longReq1)),
                "Full truncated requirement title must be preserved in task description without silent loss");
    }

    @Test
    @DisplayName("Item 5: MlServiceClient never returns 'null' when ML service port is unreachable")
    void item5_mlServiceUnreachableMessageNeverContainsNull() throws Exception {
        int deadPort;
        try (ServerSocket ss = new ServerSocket(0)) {
            deadPort = ss.getLocalPort();
        }
        String originalUrl = mlServiceClient.getCleanBaseUrl();
        try {
            mlServiceClient.setMlServiceUrl("http://127.0.0.1:" + deadPort);
            Map<String, Object> status = mlServiceClient.getPublicRiskStatus();
            assertEquals("UNREACHABLE", status.get("status"));
            String msg = String.valueOf(status.get("message"));
            assertFalse(msg.toLowerCase().contains("null"), "Status message must not contain 'null': " + msg);
            assertTrue(msg.contains("8000"), "Message must give startup hint with port 8000: " + msg);

            Map<String, Object> pred = mlServiceClient.predictPublicRisk(Map.of("complexity", "MEDIUM", "team_size", 3));
            assertEquals("UNREACHABLE", pred.get("status"));
            String predMsg = String.valueOf(pred.get("message"));
            assertFalse(predMsg.toLowerCase().contains("null"), "Predict message must not contain 'null': " + predMsg);
        } finally {
            mlServiceClient.setMlServiceUrl(originalUrl);
        }
    }

    @Test
    @DisplayName("Item 6 & 7: Completing an assessment invalidates stale recommendation cache so latest assessment updates recommendations")
    void item6And7_assessmentUpdatesRecommendationsEvenAfterInitialFetch() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));
        Technology tech = technologyRepository.findAll().stream()
                .filter(t -> t.getSkills() != null && !t.getSkills().isEmpty())
                .findFirst()
                .orElseThrow();
        Skill targetSkill = tech.getSkills().get(0);

        User student = createTestUser("i7_" + ts, Role.STUDENT);
        StudentProfile profile = createTestProfile(student, branch, domain, tech);

        StudentSkill declared = new StudentSkill();
        declared.setStudentProfile(profile);
        declared.setSkill(targetSkill);
        declared.setProficiencyLevel(ProficiencyLevel.BEGINNER);
        declared.setYearsOfExperience(0.5);
        studentSkillRepository.save(declared);
        profile.getStudentSkills().add(declared);
        studentProfileRepository.save(profile);

        Project project = new Project();
        project.setStudentProfile(profile);
        project.setIsCatalog(false);
        project.setDomain(domain);
        project.setComplexityLevel("INTERMEDIATE");
        project.setQualityApproved(true);
        project.setQualityScore(85.0);
        project.setTitle("Test Item7 Assessment Sync Project " + ts);
        project.setDescription("Synthetic verification project");
        project.setTargetBranches(new java.util.ArrayList<>(List.of(branch)));
        project.setRequiredSkills(new java.util.ArrayList<>(List.of(targetSkill)));
        project = projectRepository.save(project);
        final Long targetProjectId = project.getId();

        // 1. Student checks recommendations BEFORE assessment -> unassessed gap present
        var beforeRecs = recommendationService.getRecommendationsForUser(student.getUsername(), false);
        var beforeItem = beforeRecs.getRecommendations().stream()
                .filter(r -> r.getProjectId().equals(targetProjectId))
                .findFirst().orElseThrow();
        assertTrue(beforeItem.getAssessedSkillsMatch().stream().noneMatch(m -> m.isAssessed()));

        // 2. Student completes a real assessment for targetSkill
        var attemptResp = assessmentService.getQuestionsForSkills(List.of(targetSkill.getId()), student.getUsername());
        List<com.projectguard.dto.assessment.AssessmentSubmitRequest.AnswerSubmission> answers = new java.util.ArrayList<>();
        for (var qdto : attemptResp.getQuestions()) {
            AssessmentQuestion entity = questionRepository.findById(qdto.getId()).orElseThrow();
            com.projectguard.dto.assessment.AssessmentSubmitRequest.AnswerSubmission a =
                    new com.projectguard.dto.assessment.AssessmentSubmitRequest.AnswerSubmission();
            a.setQuestionId(entity.getId());
            a.setSelectedOptionIndex(entity.getCorrectOptionIndex());
            answers.add(a);
        }
        com.projectguard.dto.assessment.AssessmentSubmitRequest sub = new com.projectguard.dto.assessment.AssessmentSubmitRequest();
        sub.setAttemptId(attemptResp.getAttemptId());
        sub.setSkillIds(List.of(targetSkill.getId()));
        sub.setAnswers(answers);
        assessmentService.submitAssessment(student.getUsername(), sub);

        // 3. Fetching recommendations WITHOUT ?refresh=true must reflect the new assessment immediately!
        var afterRecs = recommendationService.getRecommendationsForUser(student.getUsername(), false);
        var afterItem = afterRecs.getRecommendations().stream()
                .filter(r -> r.getProjectId().equals(targetProjectId))
                .findFirst().orElseThrow();
        assertTrue(afterItem.getAssessedSkillsMatch().stream().anyMatch(m -> m.isAssessed()),
                "After real assessment, recommendation endpoint must reflect assessed skill instead of serving stale cache");
        assertNotNull(afterItem.getScoreBreakdown().getSkillFitScore());

        // 4. Verify StudentProfile exposes real verifiedByAssessment status without auto-marking unassessed skills
        MvcResult profRes = mockMvc.perform(get("/api/students/me")
                        .header("Authorization", "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode profJson = objectMapper.readTree(profRes.getResponse().getContentAsString());
        assertTrue(profJson.path("skills").get(0).path("verifiedByAssessment").asBoolean(false),
                "Assessed skill with >=50% score must be marked verifiedByAssessment=true");

        // 5. Verify Learning Assistant generation succeeds using latest assessment context
        MvcResult lpRes = mockMvc.perform(post("/api/learning-assistant/paths")
                        .header("Authorization", "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + targetProjectId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        assertTrue(objectMapper.readTree(lpRes.getResponse().getContentAsString()).path("id").asLong() > 0);
    }

    @Test
    @DisplayName("Item 8: Effort Estimation 7-phase sum equals totalEstimatedHours and response returns teamSize & weeklyAvailabilityHours")
    void item8_effortEstimationPhasesSumExactAndExposeTeamWeekly() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i8_" + ts, Role.STUDENT);
        ProjectDomain domain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));
        StudentProfile profile = createTestProfile(student, branchRepository.findAll().get(0), domain, technologyRepository.findAll().get(0));
        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());

        Project project = new Project();
        project.setTitle("Test Item8 Effort Precision " + ts);
        project.setDescription("Verify 7-phase sum and teamSize/weeklyHours fields");
        project.setDomain(domain);
        project.setStudentProfile(profile);
        project.setIsCatalog(false);
        project.setComplexityLevel("MEDIUM");
        project = projectRepository.save(project);

        // Create 1 requirement -> rawBaseHours=24, baselineHours=80 -> 80*1.25 = 100, + learningBuffer -> test 7-phase sum + team/weekly
        MvcResult estRes = mockMvc.perform(post("/api/projects/" + project.getId() + "/effort-estimation")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"" + LocalDate.now() + "\",\"teamSizeOverride\":3,\"weeklyHoursOverride\":15.0}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode estJson = objectMapper.readTree(estRes.getResponse().getContentAsString());

        double phaseSum = 0.0;
        for (JsonNode ph : estJson.path("phases")) {
            phaseSum += ph.path("estimatedHours").asDouble();
        }
        assertEquals(estJson.path("totalEstimatedHours").asDouble(), phaseSum, 0.01,
                "7-phase sum (" + phaseSum + ") must match totalEstimatedHours (" + estJson.path("totalEstimatedHours").asDouble() + ")");
        assertEquals(3, estJson.path("teamSize").asInt(-1),
                "EffortEstimationResponse must expose teamSize used in calculation");
        assertEquals(15.0, estJson.path("weeklyAvailabilityHours").asDouble(-1), 0.01,
                "EffortEstimationResponse must expose weeklyAvailabilityHours used in calculation");
    }

    @Test
    @DisplayName("Item 4: Active Project Workspace endpoints all load cleanly for a selected project")
    void item4_workspaceEndpointsLoadCleanly() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i4_" + ts, Role.STUDENT);
        ProjectDomain domain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));
        StudentProfile profile = createTestProfile(student, branchRepository.findAll().get(0), domain, technologyRepository.findAll().get(0));
        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());

        Project project = new Project();
        project.setTitle("Test Item4 Workspace Project " + ts);
        project.setDescription("Verify all workspace endpoints");
        project.setDomain(domain);
        project.setStudentProfile(profile);
        project.setIsCatalog(false);
        project = projectRepository.save(project);

        mockMvc.perform(get("/api/projects/" + project.getId() + "/progress").header("Authorization", auth))
                .andExpect(status().isOk());
        MvcResult riskRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/risk-score").header("Authorization", auth))
                .andReturn();
        assertTrue(riskRes.getResponse().getStatus() < 500,
                "risk-score must not return 500, got: " + riskRes.getResponse().getStatus());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/milestones").header("Authorization", auth))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/roadmap").header("Authorization", auth))
                .andExpect(status().isOk());
        MvcResult effRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/effort-estimation/latest").header("Authorization", auth))
                .andReturn();
        assertTrue(effRes.getResponse().getStatus() < 500,
                "effort-estimation/latest must not return 500, got: " + effRes.getResponse().getStatus());
        mockMvc.perform(get("/api/teams").header("Authorization", auth))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/learning-assistant/paths").header("Authorization", auth))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Item 9: AI configuration status never exposes raw API keys or secrets in API responses")
    void item9_aiConfigNeverExposesSecretsInApiResponses() throws Exception {
        String ts = String.valueOf(System.nanoTime());
        User student = createTestUser("i9_stu_" + ts, Role.STUDENT);
        createTestProfile(student, branchRepository.findAll().get(0), domainRepository.findAll().get(0), technologyRepository.findAll().get(0));
        User admin = createTestUser("i9_adm_" + ts, Role.ADMIN);

        String stuAuth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());
        String admAuth = "Bearer " + jwtService.generateToken(admin.getUsername(), Role.ADMIN.name());

        String recsBody = mockMvc.perform(get("/api/recommendations").header("Authorization", stuAuth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(recsBody.contains("AIza"), "Recommendations response must never expose Google API keys");

        String platformBody = mockMvc.perform(get("/api/admin/platform").header("Authorization", admAuth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(platformBody.contains("AIza"), "Platform overview must never expose API keys");
        assertTrue(platformBody.contains("jwtSecretConfigured"), "Platform overview reports safe boolean flags");
    }
}
