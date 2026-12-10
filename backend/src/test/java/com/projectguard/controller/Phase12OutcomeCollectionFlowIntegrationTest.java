package com.projectguard.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import com.projectguard.service.MlDatasetService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Item 6.2: Confirms the complete end-to-end outcome collection and verification flow
 * in the test database: register project -> student submits outcome ->
 * admin lists pending verifications -> admin verifies with evidence ->
 * record becomes training-eligible (and student cannot self-verify).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Phase12OutcomeCollectionFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MlDatasetService mlDatasetService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EngineeringBranchRepository branchRepository;

    @Autowired
    private ProjectDomainRepository domainRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private TechnologyRepository technologyRepository;

    @Autowired
    private MlDatasetRepository mlDatasetRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("6.2 Register -> Submit Outcome -> Pending Verifications -> Admin Verify -> Training Eligible")
    void testFullOutcomeCollectionAndVerificationFlowOnTestDb() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String studentEmail = "test_62_student_" + suffix + "@test.local";
        String adminEmail = "test_62_admin_" + suffix + "@test.local";

        TransactionTemplate writeTx = new TransactionTemplate(transactionManager);
        long[] ids = writeTx.execute(status -> {
            EngineeringBranch branch = branchRepository.findAll().stream().findFirst().orElseThrow();
            ProjectDomain domain = domainRepository.findAll().stream().findFirst().orElseThrow();
            Skill skill = skillRepository.findAll().stream().findFirst().orElseThrow();
            Technology tech = technologyRepository.findAll().stream().findFirst().orElseThrow();

            User student = new User();
            student.setUsername("test_62_stu_" + suffix);
            student.setEmail(studentEmail);
            student.setName("Test 6.2 Student");
            student.setPassword("$2a$10$testOnlyHashPlaceholder000000000000000000000000");
            student.setRole(Role.STUDENT);
            student.setAuthProvider(AuthProvider.LOCAL);
            student = userRepository.save(student);

            User admin = new User();
            admin.setUsername("test_62_adm_" + suffix);
            admin.setEmail(adminEmail);
            admin.setName("Test 6.2 Admin");
            admin.setPassword("$2a$10$testOnlyHashPlaceholder000000000000000000000000");
            admin.setRole(Role.ADMIN);
            admin.setAuthProvider(AuthProvider.LOCAL);
            admin = userRepository.save(admin);

            StudentProfile sp = new StudentProfile();
            sp.setUser(student);
            sp.setBranch(branch);
            sp.setDomain(domain);
            sp.setTeamSize(2);
            sp.setPreviousExperience("2.0");
            sp.setAvailableTimeWeeks(12);
            StudentSkill ss = new StudentSkill();
            ss.setStudentProfile(sp);
            ss.setSkill(skill);
            ss.setProficiencyLevel(ProficiencyLevel.ADVANCED);
            ss.setYearsOfExperience(2.0);
            sp.getStudentSkills().add(ss);
            sp = studentProfileRepository.save(sp);

            Project p = new Project();
            p.setTitle("TEST_62_OutcomeFlow_" + suffix);
            p.setDescription("Test database verification project for Item 6.2");
            p.setDomain(domain);
            p.setComplexityLevel("MEDIUM");
            p.setMinTeamSize(1);
            p.setEstimatedWeeks(12);
            p.setIsCatalog(false);
            p.setStudentProfile(sp);
            p.getRequiredSkills().add(skill);

            ProjectTechnology pt = new ProjectTechnology();
            pt.setProject(p);
            pt.setTechnology(tech);
            p.getProjectTechnologies().add(pt);

            ProjectRequirement req = new ProjectRequirement();
            req.setProject(p);
            req.setStudentProfile(sp);
            req.setReqCode("REQ-62-1");
            req.setTitle("Verify Outcome Persistence");
            req.setRequirementText("Verify end-to-end outcome persistence in test DB");
            req.setPriority("HIGH");
            p.getRequirements().add(req);

            p = projectRepository.save(p);
            return new long[]{student.getId(), admin.getId(), sp.getId(), p.getId()};
        });

        assertNotNull(ids);
        Long datasetId = null;

        try {
            // 1. Register project as student
            MvcResult regRes = mockMvc.perform(post("/api/ml-dataset/register")
                            .with(SecurityMockMvcRequestPostProcessors.user(studentEmail).roles("STUDENT"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "projectId", ids[3],
                                    "availableHoursPerWeek", 15.0,
                                    "teamSize", 2,
                                    "previousExperience", 2.0,
                                    "numberOfFeatures", 3
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.validationStatus").value("PENDING"))
                    .andExpect(jsonPath("$.outcomeStatus").value("PENDING_OUTCOME"))
                    .andReturn();

            datasetId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asLong();
            assertNotNull(datasetId);

            // Not training-ready yet
            Long finalDatasetIdBefore = datasetId;
            assertFalse(mlDatasetService.getTrainingReadyRecords().stream()
                    .anyMatch(r -> finalDatasetIdBefore.equals(r.getId())));

            // 2. Student submits outcome
            mockMvc.perform(post("/api/ml-dataset/outcome/submit")
                            .with(SecurityMockMvcRequestPostProcessors.user(studentEmail).roles("STUDENT"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "projectId", ids[3],
                                    "finalCompletionStatus", "COMPLETED",
                                    "actualEffortHours", 165.0,
                                    "requirementsAchieved", 1,
                                    "featuresCompleted", 3,
                                    "timelineVarianceDays", 0,
                                    "evidence", "https://example.local/repo/test-62-tag-v1 verified report"
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.validationStatus").value("SUBMITTED_FOR_VERIFICATION"))
                    .andExpect(jsonPath("$.outcomeStatus").value("PENDING_OUTCOME"));

            // 3. Student must not view pending-verifications queue or verify their own outcome
            mockMvc.perform(get("/api/ml-dataset/outcome/pending-verifications")
                            .with(SecurityMockMvcRequestPostProcessors.user(studentEmail).roles("STUDENT")))
                    .andExpect(status().is4xxClientError());

            mockMvc.perform(put("/api/ml-dataset/outcome/" + datasetId + "/verify")
                            .with(SecurityMockMvcRequestPostProcessors.user(studentEmail).roles("STUDENT"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "approved", true,
                                    "outcome", "FEASIBLE",
                                    "labelEvidence", "Attempting self-approval should fail"
                            ))))
                    .andExpect(status().is4xxClientError());

            // 4. Admin lists pending verifications and sees our submitted record
            MvcResult queueRes = mockMvc.perform(get("/api/ml-dataset/outcome/pending-verifications")
                            .with(SecurityMockMvcRequestPostProcessors.user(adminEmail).roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode content = objectMapper.readTree(queueRes.getResponse().getContentAsString()).get("content");
            assertNotNull(content);
            boolean foundInQueue = false;
            for (JsonNode row : content) {
                if (row.get("id").asLong() == datasetId) {
                    foundInQueue = true;
                    break;
                }
            }
            assertTrue(foundInQueue, "Submitted record must appear in admin pending-verifications queue");

            // 5. Admin verifies with evidence -> becomes VALIDATED + training-eligible
            mockMvc.perform(put("/api/ml-dataset/outcome/" + datasetId + "/verify")
                            .with(SecurityMockMvcRequestPostProcessors.user(adminEmail).roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "approved", true,
                                    "outcome", "FEASIBLE",
                                    "labelEvidence", "Faculty panel confirmed completion report and tagged repo commit"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.validationStatus").value("VALIDATED"))
                    .andExpect(jsonPath("$.outcomeStatus").value("FEASIBLE"))
                    .andExpect(jsonPath("$.actualOutcome").value("FEASIBLE"))
                    .andExpect(jsonPath("$.verifiedByUsername").value("test_62_adm_" + suffix));

            // 6. Confirm record is now training-eligible and included in cleaned CSV export
            Long verifiedId = datasetId;
            assertTrue(mlDatasetService.getTrainingReadyRecords().stream()
                    .anyMatch(r -> verifiedId.equals(r.getId())));

            MvcResult exportRes = mockMvc.perform(get("/api/ml-dataset/export")
                            .with(SecurityMockMvcRequestPostProcessors.user(adminEmail).roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andReturn();
            String csv = exportRes.getResponse().getContentAsString();
            assertTrue(csv.contains(",MEDIUM,2,15.0,"), "Exported CSV must contain the verified record row");
        } finally {
            Long dsToDelete = datasetId;
            writeTx.execute(status -> {
                if (dsToDelete != null) {
                    mlDatasetRepository.findById(dsToDelete).ifPresent(mlDatasetRepository::delete);
                }
                projectRepository.findById(ids[3]).ifPresent(projectRepository::delete);
                studentProfileRepository.findById(ids[2]).ifPresent(studentProfileRepository::delete);
                userRepository.findById(ids[0]).ifPresent(userRepository::delete);
                userRepository.findById(ids[1]).ifPresent(userRepository::delete);
                return null;
            });
        }
    }
}
