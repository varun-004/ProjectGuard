package com.projectguard.service;

import com.projectguard.dto.mlmodel.ProfileFeasibilityPredictionResponseDto;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies Phase 12 student feasibility prediction executes cleanly when
 * spring.jpa.open-in-view=false and NO outer test transaction is active
 * (proving lazy associations on StudentProfile and Project do not throw
 * LazyInitializationException while remaining FetchType.LAZY). Strictly isolated to test DB.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Phase12PredictionLazyInitializationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MlModelService mlModelService;

    @Autowired
    private MlDatasetService mlDatasetService;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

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
    @DisplayName("Phase 12 predictProjectFeasibilityForStudent avoids LazyInitializationException outside outer transaction")
    void testPredictProjectFeasibilityForStudent_NoLazyInitializationExceptionWhenNoOuterTransaction() {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(),
                "Test method must run without an outer transaction to mirror controller execution with open-in-view=false");

        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setReadOnly(true);

        Map.Entry<String, Long> target = txTemplate.execute(status -> {
            List<StudentProfile> profiles = studentProfileRepository.findAll();
            assertFalse(profiles.isEmpty(), "Expected at least one persisted StudentProfile in database");
            StudentProfile profile = profiles.stream()
                    .filter(p -> p.getUser() != null && p.getUser().getEmail() != null)
                    .findFirst()
                    .orElseThrow();

            List<Project> projects = projectRepository.findByIsCatalogTrue();
            Project project = !projects.isEmpty()
                    ? projects.get(0)
                    : projectRepository.findAll().stream().findFirst().orElseThrow();

            return new AbstractMap.SimpleEntry<>(profile.getUser().getEmail(), project.getId());
        });

        assertNotNull(target);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());

        ProfileFeasibilityPredictionResponseDto response = assertDoesNotThrow(
                () -> mlModelService.predictProjectFeasibilityForStudent(target.getKey(), target.getValue()),
                "predictProjectFeasibilityForStudent must initialize lazy collections inside its own @Transactional(readOnly = true) boundary"
        );

        assertNotNull(response);
        assertEquals(target.getValue(), response.getProjectId());
        assertNotNull(response.getFeatureSnapshot());
        assertNotNull(response.getMessage());
    }

    @Test
    @DisplayName("5.4 Persisted Project with populated LAZY relations returns HTTP 200 (never 500)")
    void testPersistedProjectWithLazyRelations_Returns200PendingOrPredictionNever500() throws Exception {
        // Confirm entity relations remain FetchType.LAZY (never switched to EAGER globally)
        assertEquals(FetchType.LAZY, StudentProfile.class.getDeclaredField("studentSkills").getAnnotation(OneToMany.class).fetch());
        assertEquals(FetchType.LAZY, Project.class.getDeclaredField("requiredSkills").getAnnotation(ManyToMany.class).fetch());
        assertEquals(FetchType.LAZY, Project.class.getDeclaredField("projectTechnologies").getAnnotation(OneToMany.class).fetch());
        assertEquals(FetchType.LAZY, Project.class.getDeclaredField("requirements").getAnnotation(OneToMany.class).fetch());

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String testEmail = "test_lazy_" + suffix + "@test.local";
        String testUsername = "test_lazy_" + suffix;

        TransactionTemplate writeTx = new TransactionTemplate(transactionManager);
        Map.Entry<Long, Long[]> ids = writeTx.execute(status -> {
            EngineeringBranch branch = branchRepository.findAll().stream().findFirst().orElseThrow();
            ProjectDomain domain = domainRepository.findAll().stream().findFirst().orElseThrow();
            Skill skill = skillRepository.findAll().stream().findFirst().orElseThrow();
            Technology tech = technologyRepository.findAll().stream().findFirst().orElseThrow();

            User u = new User();
            u.setUsername(testUsername);
            u.setEmail(testEmail);
            u.setName("TEST Lazy Prediction Student");
            u.setPassword("EncodedDummyPassword123!");
            u.setRole(Role.STUDENT);
            u.setAuthProvider(AuthProvider.LOCAL);
            u = userRepository.save(u);

            StudentProfile sp = new StudentProfile();
            sp.setUser(u);
            sp.setBranch(branch);
            sp.setDomain(domain);
            sp.setTechnology(tech);
            sp.setAcademicLevel("UG");
            sp.setTeamSize(3);
            sp.setAvailableTimeWeeks(12);
            sp.setPreviousExperience("TEST ONLY synthetic experience");
            sp.setInterests("TEST ONLY");

            StudentSkill ss = new StudentSkill();
            ss.setStudentProfile(sp);
            ss.setSkill(skill);
            ss.setProficiencyLevel(ProficiencyLevel.INTERMEDIATE);
            ss.setYearsOfExperience(1.5);
            sp.getStudentSkills().add(ss);
            sp = studentProfileRepository.save(sp);

            Project p = new Project();
            p.setStudentProfile(sp);
            p.setIsCatalog(false);
            p.setDomain(domain);
            p.setTitle("TEST Lazy Loaded Persisted Project " + suffix);
            p.setDescription("TEST ONLY project with populated lazy associations");
            p.setComplexityLevel("INTERMEDIATE");
            p.setEstimatedWeeks(12);
            p.getRequiredSkills().add(skill);

            ProjectTechnology pt = new ProjectTechnology();
            pt.setProject(p);
            pt.setTechnology(tech);
            p.getProjectTechnologies().add(pt);

            ProjectRequirement req1 = new ProjectRequirement();
            req1.setProject(p);
            req1.setStudentProfile(sp);
            req1.setReqCode("REQ-TEST-1");
            req1.setTitle("TEST Req 1");
            req1.setRequirementText("TEST requirement text 1");
            p.getRequirements().add(req1);
            p = projectRepository.save(p);

            MlDataset ds = mlDatasetService.recordDatasetSnapshot(
                    sp, p, 18.0, 3, 1.5, null, 4, "TEST_5_4_INTEGRATION"
            );
            return new AbstractMap.SimpleEntry<>(p.getId(), new Long[]{u.getId(), sp.getId(), ds.getId()});
        });

        assertNotNull(ids);
        Long projectId = ids.getKey();
        Long userId = ids.getValue()[0];
        Long profileId = ids.getValue()[1];
        Long datasetId = ids.getValue()[2];

        try {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());

            ProfileFeasibilityPredictionResponseDto directDto = assertDoesNotThrow(
                    () -> mlModelService.predictProjectFeasibilityForStudent(testEmail, projectId)
            );
            assertNotNull(directDto);
            assertEquals(projectId, directDto.getProjectId());
            assertTrue(List.of("MODEL_TRAINING_PENDING", "SUCCESS").contains(directDto.getStatus()));
            assertEquals(18.0, ((Number) directDto.getFeatureSnapshot().get("available_hours_per_week")).doubleValue(), 1e-6);
            assertEquals(216.0, ((Number) directDto.getFeatureSnapshot().get("estimated_effort")).doubleValue(), 1e-6);

            mockMvc.perform(get("/api/ml-model/predict/project/{projectId}", projectId)
                            .with(SecurityMockMvcRequestPostProcessors.user(testEmail).roles("STUDENT")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectId").value(projectId))
                    .andExpect(jsonPath("$.featureSnapshot.available_hours_per_week").value(18.0))
                    .andExpect(jsonPath("$.featureSnapshot.estimated_effort").value(216.0));
        } finally {
            writeTx.executeWithoutResult(status -> {
                mlDatasetRepository.findById(datasetId).ifPresent(mlDatasetRepository::delete);
                projectRepository.findById(projectId).ifPresent(projectRepository::delete);
                studentProfileRepository.findById(profileId).ifPresent(studentProfileRepository::delete);
                userRepository.findById(userId).ifPresent(userRepository::delete);
            });
        }
    }
}
