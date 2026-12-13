package com.projectguard.service;

import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.exception.BadRequestException;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Stage4GroupATraceabilityTest {

    @Autowired private TraceabilityService traceabilityService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Stage 4 Group A: Rejects blank or placeholder artifact references")
    void rejectsBlankOrPlaceholderArtifactReferences() {
        User stu = createUser("test_s4a_stu1@test.com", "test_s4a_stu1", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Traceability Validation Project");

        DesignItemDto badDesign = new DesignItemDto();
        badDesign.setTitle("Architecture Spec");
        badDesign.setReferencePath("n/a");
        assertThrows(BadRequestException.class,
                () -> traceabilityService.createDesignItem(stu.getUsername(), project.getId(), badDesign));

        ImplItemDto badImplNull = new ImplItemDto();
        badImplNull.setTitle("Sensor Controller");
        badImplNull.setFileOrClassRef(null);
        assertThrows(BadRequestException.class,
                () -> traceabilityService.createImplItem(stu.getUsername(), project.getId(), badImplNull));

        ImplItemDto badImplTodo = new ImplItemDto();
        badImplTodo.setTitle("Sensor Controller");
        badImplTodo.setFileOrClassRef("todo");
        assertThrows(BadRequestException.class,
                () -> traceabilityService.createImplItem(stu.getUsername(), project.getId(), badImplTodo));

        TestItemDto badTestRef = new TestItemDto();
        badTestRef.setTitle("Sensor Integration Test");
        badTestRef.setTestReference("none");
        assertThrows(BadRequestException.class,
                () -> traceabilityService.createTestItem(stu.getUsername(), project.getId(), badTestRef));

        TestItemDto badTestStatus = new TestItemDto();
        badTestStatus.setTitle("Sensor Integration Test");
        badTestStatus.setTestReference("SensorIntegrationTest.java");
        badTestStatus.setExecutionStatus("UNKNOWN_STATE");
        assertThrows(BadRequestException.class,
                () -> traceabilityService.createTestItem(stu.getUsername(), project.getId(), badTestStatus));
    }

    @Test
    @DisplayName("Stage 4 Group A: Detects orphan design components and separates missing vs unverified coverage")
    void detectsOrphanDesignComponentsAndSeparatesVerifiedCoverage() {
        User stu = createUser("test_s4a_stu2@test.com", "test_s4a_stu2", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(stu, branch, domain);
        Project project = createPrivateProject(profile, domain, "Test Traceability Orphans Project");

        CreateRequirementRequest req = new CreateRequirementRequest();
        req.setTitle("ESP32 Temperature Ingestion");
        req.setRequirementText("Read temperature sensor every 5 seconds and persist telemetry.");
        var r1 = traceabilityService.createRequirement(stu.getUsername(), project.getId(), req);

        DesignItemDto dLinkedDto = new DesignItemDto();
        dLinkedDto.setTitle("Telemetry Ingestion Sequence");
        dLinkedDto.setReferencePath("docs/architecture/telemetry-seq.md");
        var d1 = traceabilityService.createDesignItem(stu.getUsername(), project.getId(), dLinkedDto);

        DesignItemDto dOrphanDto = new DesignItemDto();
        dOrphanDto.setTitle("Orphan Notification Design");
        dOrphanDto.setReferencePath("docs/architecture/orphan-alerts.md");
        var dOrphan = traceabilityService.createDesignItem(stu.getUsername(), project.getId(), dOrphanDto);
        assertNotNull(dOrphan.getId());

        ImplItemDto iDto = new ImplItemDto();
        iDto.setTitle("Telemetry Service");
        iDto.setFileOrClassRef("backend/telemetry/TelemetryIngestionHandler.java");
        var i1 = traceabilityService.createImplItem(stu.getUsername(), project.getId(), iDto);

        TestItemDto tDto = new TestItemDto();
        tDto.setTitle("Telemetry Persistence Test");
        tDto.setTestReference("TelemetryPersistenceIntegrationTest#savesReading");
        tDto.setExecutionStatus("PASSED");
        var t1 = traceabilityService.createTestItem(stu.getUsername(), project.getId(), tDto);

        // Link R1 -> D1 -> I1 -> T1 with isVerified = false (traced structurally, NOT verified yet)
        var l1 = link(stu.getUsername(), project.getId(), "REQUIREMENT", r1.getId(), "DESIGN", d1.getId(), false);
        var l2 = link(stu.getUsername(), project.getId(), "DESIGN", d1.getId(), "IMPLEMENTATION", i1.getId(), false);
        var l3 = link(stu.getUsername(), project.getId(), "IMPLEMENTATION", i1.getId(), "TEST", t1.getId(), false);

        TraceabilitySummaryResponse summary = traceabilityService.getTraceabilitySummary(stu.getUsername(), project.getId());
        assertEquals(1, summary.getFullyTracedRequirementsCount());
        assertEquals(0, summary.getVerifiedTracedRequirementsCount());
        assertEquals(100.0, summary.getOverallTraceabilityCoveragePercentage());
        assertEquals(0.0, summary.getVerifiedTraceabilityCoveragePercentage());
        assertEquals(3, summary.getUnverifiedLinksCount());
        assertEquals(0, summary.getMissingDesignLinksCount());
        assertEquals(0, summary.getMissingImplLinksCount());
        assertEquals(0, summary.getMissingTestLinksCount());
        assertEquals("FULLY_TRACED_UNVERIFIED", summary.getMatrix().get(0).getCompletionStatus());
        assertEquals(1, summary.getOrphanDesignComponents().size());
        assertTrue(summary.getOrphanDesignComponents().get(0).contains("Orphan Notification Design"));

        traceabilityService.verifyLink(stu.getUsername(), l1.getId(), true);
        traceabilityService.verifyLink(stu.getUsername(), l2.getId(), true);
        traceabilityService.verifyLink(stu.getUsername(), l3.getId(), true);

        TraceabilitySummaryResponse verified = traceabilityService.getTraceabilitySummary(stu.getUsername(), project.getId());
        assertEquals(100.0, verified.getVerifiedTraceabilityCoveragePercentage());
        assertEquals(0, verified.getUnverifiedLinksCount());
        assertEquals("FULLY_TRACED_VERIFIED", verified.getMatrix().get(0).getCompletionStatus());
    }

    private TraceabilityLinkDto link(String username, Long pid, String srcType, Long srcId, String tgtType, Long tgtId, boolean verified) {
        CreateTraceabilityLinkRequest req = new CreateTraceabilityLinkRequest();
        req.setSourceType(srcType);
        req.setSourceId(srcId);
        req.setTargetType(tgtType);
        req.setTargetId(tgtId);
        req.setIsVerified(verified);
        return traceabilityService.createLink(username, pid, req);
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email); u.setUsername(username); u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(role); u.setAuthProvider(AuthProvider.LOCAL); u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(user); p.setBranch(branch); p.setDomain(domain);
            p.setAcademicLevel("UG"); p.setTeamSize(1); p.setAvailableTimeWeeks(10);
            return studentProfileRepository.save(p);
        });
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project p = new Project();
        p.setTitle(title); p.setDescription("Synthetic traceability test project");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(80.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}
