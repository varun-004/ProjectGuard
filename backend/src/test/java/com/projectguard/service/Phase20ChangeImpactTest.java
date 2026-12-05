package com.projectguard.service;

import com.projectguard.dto.change.ChangeImpactResponseDto;
import com.projectguard.dto.change.ReviewChangeRequestDto;
import com.projectguard.dto.change.SubmitChangeRequestDto;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.*;
import com.projectguard.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class Phase20ChangeImpactTest {

    @Autowired private ChangeImpactService changeImpactService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private ProjectRequirementRepository requirementRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private ProjectEffortEstimationRepository effortEstimationRepository;
    @Autowired private ProjectRiskRepository riskRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Phase 20: Scale Change 100 -> 10,000 Users Impact, Self-Approval Blocked, Admin Approval Updates Phases 11/14/15")
    void testPhase20_ChangeImpactAndApprovalIntegration() {
        User student = createUser("p20_stu@test.com", "p20_stu", Role.STUDENT);
        User otherStudent = createUser("p20_other@test.com", "p20_other", Role.STUDENT);
        User admin = createUser("p20_admin@test.com", "p20_admin", Role.ADMIN);

        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        StudentProfile profile = createProfile(student, branch, domain);
        createProfile(otherStudent, branch, domain);

        Project project = createPrivateProject(profile, domain, "Phase 20 High-Concurrency Platform");

        ProjectRequirement req = new ProjectRequirement();
        req.setProject(project);
        req.setStudentProfile(profile);
        req.setReqCode("REQ-101");
        req.setTitle("Concurrent Request Capacity");
        req.setRequirementText("System must handle 100 concurrent users reliably.");
        req.setComplexityLevel("LOW");
        req.setPriority("MEDIUM");
        req.setVersionNumber(1);
        req = requirementRepository.save(req);

        LocalDate initialDue = LocalDate.now().plusDays(14);
        ProjectMilestone ms = new ProjectMilestone();
        ms.setProject(project);
        ms.setStudentProfile(profile);
        ms.setTitle("Backend Core Delivery");
        ms.setOrderIndex(1);
        ms.setDueDate(initialDue);
        ms.setStatus(MilestoneStatus.IN_PROGRESS);
        ms = milestoneRepository.save(ms);

        ProjectTask baseTask = new ProjectTask();
        baseTask.setMilestone(ms);
        baseTask.setProject(project);
        baseTask.setStudentProfile(profile);
        baseTask.setTitle("Build REST endpoints");
        baseTask.setEstimatedHours(20.0);
        baseTask.setDueDate(initialDue);
        taskRepository.save(baseTask);

        // 1. Submit scale change 100 -> 10,000 concurrent users
        SubmitChangeRequestDto submitDto = new SubmitChangeRequestDto();
        submitDto.setProjectId(project.getId());
        submitDto.setRequirementId(req.getId());
        submitDto.setRequirementTitleAfter("High-Throughput Concurrent Request Capacity");
        submitDto.setRequirementTextAfter("System must support 10,000 concurrent users using distributed Redis caching and load balancing.");
        submitDto.setComplexityAfter("HIGH");
        submitDto.setPriorityAfter("CRITICAL");
        submitDto.setChangeReason("Target campus-wide launch spike requires 100x concurrency.");

        ChangeImpactResponseDto submitted = changeImpactService.submitChangeRequest(student.getUsername(), submitDto);
        assertNotNull(submitted.getId());
        assertEquals(ChangeRequestStatus.PENDING_REVIEW, submitted.getStatus());
        assertTrue(submitted.getImpactLevel() == ImpactLevel.HIGH || submitted.getImpactLevel() == ImpactLevel.CRITICAL);
        assertTrue(submitted.getAdditionalEffortHours() >= 40.0);
        assertTrue(submitted.getTimelineImpactDays() > 0);
        assertFalse(submitted.getNewTechnicalRisks().isEmpty());
        assertFalse(submitted.getRecommendedMitigations().isEmpty());
        assertTrue(submitted.getAssumptionsExplanation().contains("Formula breakdown"));
        assertFalse(submitted.getAffectedMilestones().isEmpty());

        // 2. Security isolation checks: other student denied, student cannot self-approve
        assertThrows(AccessDeniedException.class,
                () -> changeImpactService.getChangeDetails(otherStudent.getUsername(), submitted.getId()));

        ReviewChangeRequestDto selfReview = new ReviewChangeRequestDto();
        selfReview.setDecision("APPROVED");
        assertThrows(AccessDeniedException.class,
                () -> changeImpactService.reviewChangeRequest(student.getUsername(), submitted.getId(), selfReview));

        // 3. Admin approves and applies to planning
        ReviewChangeRequestDto adminReview = new ReviewChangeRequestDto();
        adminReview.setDecision("APPROVED");
        adminReview.setReviewComments("Verified architecture scaling plan; approved.");
        adminReview.setApplyToPlanning(true);
        ChangeImpactResponseDto approved = changeImpactService.reviewChangeRequest(admin.getUsername(), submitted.getId(), adminReview);

        assertEquals(ChangeRequestStatus.APPLIED, approved.getStatus());
        assertTrue(approved.getAppliedToPlanning());
        assertEquals(3, approved.getHistory().size()); // SUBMITTED, APPROVED, APPLIED

        // Requirement version incremented
        ProjectRequirement updatedReq = requirementRepository.findById(req.getId()).orElseThrow();
        assertEquals(2, updatedReq.getVersionNumber());
        assertTrue(updatedReq.getRequirementText().contains("10,000"));

        // Phase 11 milestone shifted & task added
        ProjectMilestone updatedMs = milestoneRepository.findById(ms.getId()).orElseThrow();
        assertTrue(updatedMs.getDueDate().isAfter(initialDue));
        List<ProjectTask> tasksAfter = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertTrue(tasksAfter.size() >= 2);

        // Phase 14 estimation created
        assertTrue(effortEstimationRepository
                .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(project.getId(), profile.getId())
                .isPresent());

        // Phase 11 risk created
        assertFalse(riskRepository.findByProjectIdOrderByDetectedAtDesc(project.getId()).isEmpty());
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setUsername(username);
            u.setName(username);
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(role);
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setIsActive(true);
            return userRepository.save(u);
        });
    }

    private StudentProfile createProfile(User user, EngineeringBranch branch, ProjectDomain domain) {
        return studentProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(user);
            p.setBranch(branch);
            p.setDomain(domain);
            p.setAcademicLevel("UG");
            p.setTeamSize(2);
            p.setAvailableTimeWeeks(12);
            return studentProfileRepository.save(p);
        });
    }

    private Project createPrivateProject(StudentProfile profile, ProjectDomain domain, String title) {
        Project p = new Project();
        p.setTitle(title);
        p.setDescription("Synthetic test project for Phase 20");
        p.setDomain(domain);
        p.setIsCatalog(false);
        p.setStudentProfile(profile);
        p.setComplexityLevel("MEDIUM");
        p.setQualityScore(80.0);
        p.setQualityApproved(true);
        return projectRepository.save(p);
    }
}

