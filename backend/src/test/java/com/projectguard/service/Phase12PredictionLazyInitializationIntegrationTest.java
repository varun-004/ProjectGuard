package com.projectguard.service;

import com.projectguard.dto.mlmodel.ProfileFeasibilityPredictionResponseDto;
import com.projectguard.entity.Project;
import com.projectguard.entity.StudentProfile;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.StudentProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Phase 12 student feasibility prediction executes cleanly when
 * spring.jpa.open-in-view=false and NO outer test transaction is active
 * (proving lazy associations on StudentProfile and Project do not throw
 * LazyInitializationException). Strictly read-only against existing DB data.
 */
@SpringBootTest
class Phase12PredictionLazyInitializationIntegrationTest {

    @Autowired
    private MlModelService mlModelService;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private ProjectRepository projectRepository;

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
}

