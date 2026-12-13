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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;

@SpringBootTest
@Transactional
class Item9AiGeneratorSkillsAndRequirementsTest {

    @Autowired private AiProjectGeneratorService aiProjectGeneratorService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectRequirementRepository projectRequirementRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Skill findOrCreateSkill(String name) {
        return skillRepository.findAll().stream()
                .filter(s -> s.getName() != null && s.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    Skill s = new Skill();
                    s.setName(name);
                    return skillRepository.save(s);
                });
    }

    private StudentProfile createStudentWithSkills(String ts) {
        User u = new User();
        u.setUsername("test_item9_student_" + ts);
        u.setEmail("test_item9_student_" + ts + "@projectguard.local");
        u.setName("Test Item9 Student");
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

        Skill cSkill = findOrCreateSkill("C");
        Skill cssSkill = findOrCreateSkill("CSS");
        Skill pySkill = findOrCreateSkill("Python");

        for (Skill sk : List.of(cSkill, cssSkill, pySkill)) {
            StudentSkill ss = new StudentSkill();
            ss.setStudentProfile(p);
            ss.setSkill(sk);
            ss.setProficiencyLevel(ProficiencyLevel.INTERMEDIATE);
            ss.setYearsOfExperience(1.0);
            studentSkillRepository.save(ss);
            p.getStudentSkills().add(ss);
        }
        return studentProfileRepository.save(p);
    }

    @Test
    void whenAiProviderIsNone_returnsClearUnavailableMessageAndDoesNotFabricateProjects() {
        String ts = String.valueOf(System.currentTimeMillis());
        StudentProfile profile = createStudentWithSkills(ts);
        String origProvider = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "aiProvider");
        String origKey = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "geminiApiKey");
        try {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", "none");
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", "dummy-ignored-when-none");

            GenerateFreshProjectsResponse resp = aiProjectGeneratorService.generateForUser(profile.getUser().getEmail(), 2);

            assertFalse(resp.isGeminiContributed());
            assertEquals(0, resp.getSavedCount());
            assertTrue(resp.getRecommendations().isEmpty());
            assertNotNull(resp.getMessage());
            assertTrue(resp.getMessage().toLowerCase().contains("ai_provider")
                            || resp.getMessage().toLowerCase().contains("disabled")
                            || resp.getMessage().toLowerCase().contains("not configured"),
                    "Message must clearly report AI is disabled/unconfigured: " + resp.getMessage());
        } finally {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", origProvider);
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", origKey);
        }
    }

    @Test
    void generatedProjectMatchesExactSkillsWithoutSubstringFalsePositivesAndPersistsRequirements() {
        String ts = String.valueOf(System.currentTimeMillis() + 1);
        StudentProfile profile = createStudentWithSkills(ts);

        String origProvider = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "aiProvider");
        String origKey = (String) ReflectionTestUtils.getField(aiProjectGeneratorService, "geminiApiKey");
        try {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", "gemini");
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", "test-key-item9");

            AiProjectGeneratorService targetBean =
                    AopTestUtils.getUltimateTargetObject(aiProjectGeneratorService);
            AiProjectGeneratorService spyService = Mockito.spy(targetBean);
            String title = "Test Item9 Telemetry Monitor " + ts;
            String geminiJson = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "parts": [
                              {
                                "text": "[{\\"title\\":\\"%s\\",\\"problemStatement\\":\\"Industrial equipment develops thermal anomalies causing high downtime loss and safety risk.\\",\\"proposedSolution\\":\\"Sensor streaming service with Python analytics and dashboard alerts for facility operators.\\",\\"targetBranches\\":[\\"Computer Science\\"],\\"technologies\\":[\\"Python\\"],\\"requiredSkills\\":[\\"CSS\\",\\"Python\\"],\\"optionalSkills\\":[],\\"mvpScope\\":\\"Live dashboard visualization; Threshold breach alerting; Historical telemetry logging.\\",\\"requirements\\":[\\"Real-time Equipment Temperature Telemetry\\",\\"Automated Maintenance Alert Dispatch\\"],\\"targetStakeholders\\":\\"Plant reliability engineers, maintenance technicians, and factory operations managers.\\",\\"evaluationMetrics\\":\\"Sub-200ms alert latency and >92%% fault detection precision with reduced unplanned downtime cost.\\",\\"testingValidation\\":\\"Hardware bench simulation, integration suite verification, and sensor calibration benchmarking.\\",\\"complexityLevel\\":\\"INTERMEDIATE\\",\\"estimatedWeeks\\":12,\\"minTeamSize\\":2,\\"maxTeamSize\\":4,\\"industryValue\\":\\"Reduces unplanned manufacturing downtime.\\"}]"
                              }
                            ]
                          }
                        }
                      ]
                    }
                    """.formatted(title);
            doReturn(geminiJson).when(spyService).callGeminiApi(anyString());

            GenerateFreshProjectsResponse resp = spyService.generateForUser(profile.getUser().getEmail(), 1);
            assertEquals(1, resp.getSavedCount(), "Valid generated idea should be saved");

            ProjectRecommendationResponse rec = resp.getRecommendations().get(0);
            Project saved = projectRepository.findById(rec.getProjectId()).orElseThrow();

            Set<String> matchedSkillNames = saved.getRequiredSkills().stream()
                    .map(Skill::getName)
                    .collect(Collectors.toSet());
            assertTrue(matchedSkillNames.contains("CSS"), "Expected CSS skill to match: " + matchedSkillNames);
            assertTrue(matchedSkillNames.contains("Python"), "Expected Python skill to match: " + matchedSkillNames);
            assertFalse(matchedSkillNames.contains("C"),
                    "Skill 'C' must NOT false-match 'CSS': " + matchedSkillNames);

            List<ProjectRequirement> savedReqs = projectRequirementRepository.findByProjectId(saved.getId());
            assertFalse(savedReqs.isEmpty(), "Generated project must persist ProjectRequirement rows");
            List<String> reqTitles = savedReqs.stream().map(ProjectRequirement::getTitle).toList();
            assertTrue(reqTitles.stream().anyMatch(t -> t.contains("Real-time Equipment Temperature Telemetry")),
                    "Saved requirements must preserve generated requirements: " + reqTitles);
        } finally {
            ReflectionTestUtils.setField(aiProjectGeneratorService, "aiProvider", origProvider);
            ReflectionTestUtils.setField(aiProjectGeneratorService, "geminiApiKey", origKey);
        }
    }
}
