package com.projectguard.service;

import com.projectguard.dto.quality.DefensePrepResponse;
import com.projectguard.dto.quality.VivaPracticeAttemptDto;
import com.projectguard.dto.quality.VivaPracticeRequest;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Phase23TechnicalDefenseTest {

    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Phase 23: Enhanced 15-Category Grounded Viva Questions, Practice Submission, Feedback & Isolation")
    void testPhase23_EnhancedDefenseAndPractice() {
        User stuA = createUser("p23_a@test.com", "p23_a", Role.STUDENT);
        User stuB = createUser("p23_b@test.com", "p23_b", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profA = createProfile(stuA, branch, domain);
        createProfile(stuB, branch, domain);
        Project project = createPrivateProject(profA, domain);

        DefensePrepResponse prep = qualityDefenseService.generateOrGetDefensePrep(stuA.getUsername(), project.getId());
        assertEquals(15, prep.getTotalQuestionsCount());

        Set<String> categories = prep.getVivaQuestions().stream()
                .map(q -> q.getCategory()).collect(Collectors.toSet());
        assertTrue(categories.contains("REQUIREMENT_CHANGES"));
        assertTrue(categories.contains("MACHINE_LEARNING"));
        assertTrue(categories.contains("AUTH_SECURITY"));
        assertTrue(categories.contains("LIMITATIONS"));

        var authQ = prep.getVivaQuestions().stream()
                .filter(q -> "AUTH_SECURITY".equals(q.getCategory()))
                .findFirst().orElseThrow();
        assertFalse(authQ.getKeyPoints().isEmpty());
        assertNotNull(authQ.getRelatedComponent());
        assertNotNull(authQ.getSourceOfInformation());
        assertEquals("RULE_BASED", authQ.getGenerationSource());

        // Submit practice answer covering JWT, RBAC, and ownership isolation
        VivaPracticeRequest practiceReq = new VivaPracticeRequest();
        practiceReq.setSubmittedAnswer("We use stateless JWT authentication filters, Spring Security RBAC roles, and ownership isolation checks.");
        VivaPracticeAttemptDto attempt = qualityDefenseService.submitVivaPractice(stuA.getUsername(), authQ.getId(), practiceReq);

        assertTrue(attempt.getScorePercentage() >= 60.0);
        assertFalse(attempt.getMatchedKeyPoints().isEmpty());
        assertNotNull(attempt.getFeedbackSummary());

        // Reload & verify practice history persisted + progress updated
        DefensePrepResponse afterPractice = qualityDefenseService.generateOrGetDefensePrep(stuA.getUsername(), project.getId());
        var reloadedAuthQ = afterPractice.getVivaQuestions().stream()
                .filter(q -> q.getId().equals(authQ.getId())).findFirst().orElseThrow();
        assertFalse(reloadedAuthQ.getPracticeHistory().isEmpty());

        // Regenerate grounded questions preserves report sections
        DefensePrepResponse regen = qualityDefenseService.regenerateEnhancedDefenseQuestions(stuA.getUsername(), project.getId());
        assertEquals(15, regen.getTotalQuestionsCount());

        // Isolation check
        Long newQId = regen.getVivaQuestions().get(0).getId();
        assertThrows(AccessDeniedException.class,
                () -> qualityDefenseService.submitVivaPractice(stuB.getUsername(), newQId, practiceReq));
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User(); u.setEmail(email); u.setUsername(username); u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123")); u.setRole(role);
            u.setAuthProvider(AuthProvider.LOCAL); u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile(); p.setUser(user); p.setBranch(branch); p.setDomain(domain);
            p.setAcademicLevel("UG"); p.setTeamSize(1); p.setAvailableTimeWeeks(10);
            return studentProfileRepository.save(p);
        });
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain) {
        Project p = new Project(); p.setTitle("Phase 23 Predictive Telemetry");
        p.setDescription("Synthetic Phase 23 project"); p.setProblemStatement("Detect industrial anomalies early");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(85.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

