package com.projectguard.service;

import com.projectguard.config.DataSeeder;
import com.projectguard.config.ProjectCatalogSeeder;
import com.projectguard.entity.Project;
import com.projectguard.repository.AssessmentQuestionRepository;
import com.projectguard.repository.EngineeringBranchRepository;
import com.projectguard.repository.ProjectDomainRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.SkillRepository;
import com.projectguard.repository.TechnologyRepository;
import com.projectguard.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class Item4SeederIdempotencyTest {

    @Autowired
    private DataSeeder dataSeeder;

    @Autowired
    private ProjectCatalogSeeder projectCatalogSeeder;

    @Autowired
    private EngineeringBranchRepository branchRepository;

    @Autowired
    private ProjectDomainRepository domainRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private TechnologyRepository technologyRepository;

    @Autowired
    private AssessmentQuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void dataSeederHasExplicitOrderBeforeProjectCatalogSeeder() {
        Order dataOrder = DataSeeder.class.getAnnotation(Order.class);
        Order catalogOrder = ProjectCatalogSeeder.class.getAnnotation(Order.class);
        assertNotNull(dataOrder, "DataSeeder must have explicit @Order annotation");
        assertNotNull(catalogOrder, "ProjectCatalogSeeder must have explicit @Order annotation");
        assertTrue(dataOrder.value() < catalogOrder.value(),
                "DataSeeder @Order (" + dataOrder.value() + ") must execute before ProjectCatalogSeeder @Order (" + catalogOrder.value() + ")");
    }

    @Test
    @Transactional
    void catalogHasExactly25ValidUniqueProjectsAndReRunningSeedersIsIdempotent() throws Exception {
        List<Project> beforeCatalog = projectRepository.findByIsCatalogTrue();
        assertEquals(25, beforeCatalog.size(), "Expected exactly 25 catalog projects, found " + beforeCatalog.size());

        Set<String> titles = new HashSet<>();
        for (Project p : beforeCatalog) {
            assertTrue(titles.add(p.getTitle()), "Duplicate catalog project title: " + p.getTitle());
            assertNotNull(p.getDomain(), "Missing domain on catalog project: " + p.getTitle());
            assertFalse(p.getRequiredSkills().isEmpty(), "Missing requiredSkills on catalog project: " + p.getTitle());
            assertFalse(p.getProjectTechnologies().isEmpty(), "Missing technologies on catalog project: " + p.getTitle());
            assertFalse(p.getRequirements().isEmpty(), "Missing requirements on catalog project: " + p.getTitle());
            assertNotNull(p.getComplexityLevel(), "Missing complexityLevel on catalog project: " + p.getTitle());
            assertFalse(p.getComplexityLevel().isBlank(), "Blank complexityLevel on catalog project: " + p.getTitle());
            assertFalse(p.getTargetBranches().isEmpty(), "Missing targetBranches on catalog project: " + p.getTitle());
            System.out.println("CATALOG_ROW|" + p.getId() + "|" + p.getTitle() + "|" + p.getDomain().getName()
                    + "|" + p.getComplexityLevel()
                    + "|" + p.getRequiredSkills().size()
                    + "|" + p.getProjectTechnologies().size()
                    + "|" + p.getRequirements().size()
                    + "|" + p.getTargetBranches().size());
        }

        Project sample = beforeCatalog.get(0);
        String originalDescription = sample.getDescription();
        String markerDescription = originalDescription + " [CUSTOM_PRESERVE_CHECK]";
        sample.setDescription(markerDescription);
        projectRepository.saveAndFlush(sample);

        long branchesBefore = branchRepository.count();
        long domainsBefore = domainRepository.count();
        long skillsBefore = skillRepository.count();
        long techsBefore = technologyRepository.count();
        long questionsBefore = questionRepository.count();
        long usersBefore = userRepository.count();
        long projectsBefore = projectRepository.count();

        dataSeeder.run();
        projectCatalogSeeder.run();
        entityManager.flush();
        entityManager.clear();

        Project reloaded = projectRepository.findById(sample.getId()).orElseThrow();
        assertEquals(markerDescription, reloaded.getDescription(),
                "Re-running ProjectCatalogSeeder must not overwrite existing catalog project fields");

        List<Project> afterCatalog = projectRepository.findByIsCatalogTrue();
        assertEquals(25, afterCatalog.size(), "Re-running seeders changed catalog project count");
        assertEquals(branchesBefore, branchRepository.count(), "Re-running DataSeeder duplicated branches");
        assertEquals(domainsBefore, domainRepository.count(), "Re-running DataSeeder duplicated domains");
        assertEquals(skillsBefore, skillRepository.count(), "Re-running DataSeeder duplicated skills");
        assertEquals(techsBefore, technologyRepository.count(), "Re-running DataSeeder duplicated technologies");
        assertEquals(questionsBefore, questionRepository.count(), "Re-running DataSeeder duplicated assessment questions");
        assertEquals(usersBefore, userRepository.count(), "Re-running DataSeeder duplicated users");
        assertEquals(projectsBefore, projectRepository.count(), "Re-running seeders changed total project count");
    }
}

