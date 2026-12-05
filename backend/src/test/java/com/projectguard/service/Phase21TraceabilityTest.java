package com.projectguard.service;

import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Phase21TraceabilityTest {

    @Autowired private TraceabilityService traceabilityService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Phase 21: Bidirectional Traceability Matrix, Missing Links, Orphan Detection & Isolation")
    void testPhase21_TraceabilityMatrixAndGaps() {
        User stuA = createUser("p21_a@test.com", "p21_a", Role.STUDENT);
        User stuB = createUser("p21_b@test.com", "p21_b", Role.STUDENT);
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profA = createProfile(stuA, branch, domain);
        createProfile(stuB, branch, domain);

        Project project = createPrivateProject(profA, domain);

        // Requirement 1: Will be fully traced (REQ -> DES -> IMP -> TST)
        CreateRequirementRequest req1Dto = new CreateRequirementRequest();
        req1Dto.setReqCode("REQ-001");
        req1Dto.setTitle("Student Registration");
        req1Dto.setRequirementText("Register new student accounts with BCrypt password hashing.");
        var req1 = traceabilityService.createRequirement(stuA.getUsername(), project.getId(), req1Dto);

        // Requirement 2: Will stay unlinked (missing design/impl/test)
        CreateRequirementRequest req2Dto = new CreateRequirementRequest();
        req2Dto.setReqCode("REQ-002");
        req2Dto.setTitle("Export Audit CSV");
        req2Dto.setRequirementText("Export filtered platform audit records as CSV.");
        traceabilityService.createRequirement(stuA.getUsername(), project.getId(), req2Dto);

        DesignItemDto desDto = new DesignItemDto();
        desDto.setTitle("Authentication Design");
        desDto.setComponentType("ARCHITECTURE");
        desDto.setReferencePath("docs/auth-design.md");
        var des = traceabilityService.createDesignItem(stuA.getUsername(), project.getId(), desDto);

        ImplItemDto imp1Dto = new ImplItemDto();
        imp1Dto.setTitle("AuthController");
        imp1Dto.setArtifactType("CONTROLLER");
        imp1Dto.setFileOrClassRef("com.projectguard.controller.AuthController");
        var imp1 = traceabilityService.createImplItem(stuA.getUsername(), project.getId(), imp1Dto);

        // Orphan untested implementation
        ImplItemDto impOrphanDto = new ImplItemDto();
        impOrphanDto.setTitle("LegacyHelper");
        impOrphanDto.setFileOrClassRef("com.projectguard.util.LegacyHelper");
        traceabilityService.createImplItem(stuA.getUsername(), project.getId(), impOrphanDto);

        TestItemDto tst1Dto = new TestItemDto();
        tst1Dto.setTitle("Registration Test");
        tst1Dto.setTestReference("Phase1To12EndToEndRegressionTest#testRegistration");
        tst1Dto.setExecutionStatus("PASSED");
        var tst1 = traceabilityService.createTestItem(stuA.getUsername(), project.getId(), tst1Dto);

        // Unmapped orphan test
        TestItemDto tstOrphanDto = new TestItemDto();
        tstOrphanDto.setTitle("Orphan Smoke Test");
        tstOrphanDto.setTestReference("SmokeTest#ping");
        traceabilityService.createTestItem(stuA.getUsername(), project.getId(), tstOrphanDto);

        // Build REQ-001 -> DES -> IMP -> TST links
        CreateTraceabilityLinkRequest l1 = new CreateTraceabilityLinkRequest();
        l1.setSourceType("REQUIREMENT"); l1.setSourceId(req1.getId());
        l1.setTargetType("DESIGN"); l1.setTargetId(des.getId());
        l1.setIsVerified(true);
        traceabilityService.createLink(stuA.getUsername(), project.getId(), l1);

        CreateTraceabilityLinkRequest l2 = new CreateTraceabilityLinkRequest();
        l2.setSourceType("DESIGN"); l2.setSourceId(des.getId());
        l2.setTargetType("IMPLEMENTATION"); l2.setTargetId(imp1.getId());
        l2.setIsVerified(true);
        traceabilityService.createLink(stuA.getUsername(), project.getId(), l2);

        CreateTraceabilityLinkRequest l3 = new CreateTraceabilityLinkRequest();
        l3.setSourceType("IMPLEMENTATION"); l3.setSourceId(imp1.getId());
        l3.setTargetType("TEST"); l3.setTargetId(tst1.getId());
        l3.setIsVerified(false);
        var unverifiedLink = traceabilityService.createLink(stuA.getUsername(), project.getId(), l3);

        TraceabilitySummaryResponse summary = traceabilityService.getTraceabilitySummary(stuA.getUsername(), project.getId());
        assertEquals(2, summary.getTotalRequirementsCount());
        assertEquals(1, summary.getFullyTracedRequirementsCount());
        assertEquals(0, summary.getVerifiedTracedRequirementsCount()); // l3 not verified yet
        assertEquals(50.0, summary.getOverallTraceabilityCoveragePercentage());
        assertEquals(1, summary.getMissingDesignLinksCount());
        assertEquals(1, summary.getMissingImplLinksCount());
        assertEquals(1, summary.getMissingTestLinksCount());
        assertEquals(1, summary.getUnverifiedLinksCount());
        assertEquals(1, summary.getRequirementsWithoutImplementation().size());
        assertEquals(1, summary.getUntestedImplementationComponents().size());
        assertEquals(1, summary.getUnmappedTestCases().size());

        // Verify link l3 -> verifiedTraced becomes 1
        traceabilityService.verifyLink(stuA.getUsername(), unverifiedLink.getId(), true);
        TraceabilitySummaryResponse afterVerify = traceabilityService.getTraceabilitySummary(stuA.getUsername(), project.getId());
        assertEquals(1, afterVerify.getVerifiedTracedRequirementsCount());
        assertEquals(0, afterVerify.getUnverifiedLinksCount());

        // Multi-user isolation
        assertThrows(AccessDeniedException.class,
                () -> traceabilityService.getTraceabilitySummary(stuB.getUsername(), project.getId()));
        assertThrows(AccessDeniedException.class,
                () -> traceabilityService.verifyLink(stuB.getUsername(), unverifiedLink.getId(), false));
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

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain) {
        Project p = new Project();
        p.setTitle("Phase 21 Traceable Project"); p.setDescription("Synthetic test project");
        p.setDomain(domain); p.setIsCatalog(false); p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM"); p.setQualityScore(80.0); p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

