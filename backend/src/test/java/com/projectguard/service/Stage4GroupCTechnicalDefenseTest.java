package com.projectguard.service;

import com.projectguard.dto.quality.DefensePrepResponse;
import com.projectguard.dto.quality.VivaQuestionDto;
import com.projectguard.dto.traceability.CreateRequirementRequest;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Stage4GroupCTechnicalDefenseTest {

    @Autowired private QualityDefenseService qualityDefenseService;
    @Autowired private TraceabilityService traceabilityService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private PasswordService passwordService;

    private static final List<String> FORBIDDEN_INTERNAL_NAMES = List.of(
            "SecurityConfig", "JwtAuthenticationFilter", "ProjectRiskAnalysisService",
            "ApiMonitoringFilter", "ChangeImpactService", "MlModelService",
            "ProjectTechValidation", "Project.problemStatement", "Project.deploymentAcademicDepth",
            "MySQL projectguard Schema", "ProjectGuard's"
    );

    @Test
    @DisplayName("Stage 4 Group C: Viva questions reflect distinct project requirements/tech and expose zero internal Java class names")
    void vivaQuestionsAreProjectSpecificWithoutInternalJavaNames() {
        User stu = createUser("test_s4c_stu@test.com", "test_s4c_stu", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        List<ProjectDomain> domains = domainRepository.findAll();
        ProjectDomain domainA = domains.get(0);
        ProjectDomain domainB = domains.size() > 1 ? domains.get(1) : domains.get(0);
        StudentProfile profile = createProfile(stu, branch, domainA);

        List<Technology> allTech = technologyRepository.findAll();
        Technology tech1 = allTech.get(0);
        Technology tech2 = allTech.size() > 1 ? allTech.get(1) : allTech.get(0);

        Project iotProject = createProjectWithDetails(
                profile, domainA,
                "Test ESP32 Vibration Predictive Maintenance",
                "Industrial motor bearing fault alerts via accelerometer telemetry.",
                "Factory bearings fail unexpectedly without continuous temperature and vibration sampling.",
                "ESP32 samples sensor telemetry over MQTT and runs anomaly detection alerts.",
                "Encrypt MQTT payloads with TLS, isolate device tokens, and sanitize ingestion endpoints.",
                "Unit test FFT extraction and end-to-end replay against labeled bearing faults.",
                List.of(tech1)
        );
        CreateRequirementRequest reqIoT = new CreateRequirementRequest();
        reqIoT.setTitle("High-Frequency Vibration Sampling");
        reqIoT.setRequirementText("Sample triaxial vibration at 1kHz and buffer packet windows cleanly.");
        traceabilityService.createRequirement(stu.getUsername(), iotProject.getId(), reqIoT);

        Project portalProject = createProjectWithDetails(
                profile, domainB,
                "Test Clinical Appointment Scheduler",
                "Hospital outpatient clinic slot allocation portal.",
                "Clinic double-bookings cause long waiting times.",
                "Constraint solver assigns outpatient doctors and sends reminders.",
                "Enforce HIPAA role boundaries, encrypted patient identifiers, and audit trails.",
                "Integration test concurrent slot booking locks and notification delivery.",
                List.of(tech2)
        );
        CreateRequirementRequest reqPortal = new CreateRequirementRequest();
        reqPortal.setTitle("Concurrent Slot Reservation");
        reqPortal.setRequirementText("Prevent double-booking under concurrent patient checkouts.");
        traceabilityService.createRequirement(stu.getUsername(), portalProject.getId(), reqPortal);

        DefensePrepResponse prepIot = qualityDefenseService.generateOrGetDefensePrep(stu.getUsername(), iotProject.getId());
        DefensePrepResponse prepPortal = qualityDefenseService.generateOrGetDefensePrep(stu.getUsername(), portalProject.getId());

        assertEquals(15, prepIot.getTotalQuestionsCount());
        assertEquals(15, prepPortal.getTotalQuestionsCount());

        String joinedIot = flattenQuestions(prepIot);
        String joinedPortal = flattenQuestions(prepPortal);

        for (String forbidden : FORBIDDEN_INTERNAL_NAMES) {
            assertFalse(joinedIot.contains(forbidden), "IoT viva prep leaked internal symbol: " + forbidden);
            assertFalse(joinedPortal.contains(forbidden), "Portal viva prep leaked internal symbol: " + forbidden);
        }

        // Different projects must reference their own real requirements/technologies/titles
        assertTrue(joinedIot.contains("Test ESP32 Vibration Predictive Maintenance"));
        assertTrue(joinedIot.contains("High-Frequency Vibration Sampling")
                || joinedIot.contains(tech1.getName()));
        assertTrue(joinedPortal.contains("Test Clinical Appointment Scheduler"));
        assertTrue(joinedPortal.contains("Concurrent Slot Reservation")
                || joinedPortal.contains(tech2.getName()));
        assertNotEquals(
                prepIot.getVivaQuestions().stream().map(VivaQuestionDto::getQuestion).toList(),
                prepPortal.getVivaQuestions().stream().map(VivaQuestionDto::getQuestion).toList()
        );

        // Required topic coverage across Architecture, Requirements, Technologies, Database, Testing, Security, Limitations
        Set<String> categories = prepIot.getVivaQuestions().stream()
                .map(VivaQuestionDto::getCategory).collect(Collectors.toSet());
        assertTrue(categories.contains("ARCHITECTURE"));
        assertTrue(categories.contains("TECHNOLOGY_SELECTION"));
        assertTrue(categories.contains("DATABASE_DESIGN"));
        assertTrue(categories.contains("TESTING"));
        assertTrue(categories.contains("AUTH_SECURITY"));
        assertTrue(categories.contains("REQUIREMENT_CHANGES"));
        assertTrue(categories.contains("LIMITATIONS"));
    }

    private String flattenQuestions(DefensePrepResponse prep) {
        return prep.getVivaQuestions().stream()
                .map(q -> String.join(" | ",
                        nullSafe(q.getCategory()),
                        nullSafe(q.getQuestion()),
                        nullSafe(q.getSuggestedAnswer()),
                        nullSafe(q.getRelatedComponent()),
                        nullSafe(q.getSourceOfInformation())))
                .collect(Collectors.joining("\n"));
    }

    private String nullSafe(String s) { return s != null ? s : ""; }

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

    private Project createProjectWithDetails(StudentProfile profile, ProjectDomain domain, String title,
                                             String desc, String problem, String solution, String security, String testing,
                                             List<Technology> techs) {
        Project p = new Project();
        p.setTitle(title); p.setDescription(desc); p.setProblemStatement(problem);
        p.setProposedSolution(solution); p.setSecurityPrivacySafety(security); p.setTestingValidation(testing);
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(82.0); p.setQualityApproved(true);
        Project saved = projectRepository.save(p);
        for (Technology t : techs) {
            ProjectTechnology pt = new ProjectTechnology();
            pt.setProject(saved);
            pt.setTechnology(t);
            saved.getProjectTechnologies().add(pt);
        }
        return projectRepository.save(saved);
    }
}
