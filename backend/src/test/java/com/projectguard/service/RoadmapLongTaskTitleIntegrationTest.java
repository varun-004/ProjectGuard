package com.projectguard.service;

import com.projectguard.dto.roadmap.RoadmapResponse;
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

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class RoadmapLongTaskTitleIntegrationTest {

    @Autowired private PersonalizedRoadmapService roadmapService;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectRequirementRepository requirementRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private PasswordService passwordService;

    @Test
    @DisplayName("Roadmap limits generated task titles to <=200 chars while preserving full requirement text in description")
    void generatesRoadmapWithLongRequirementTitlesWithoutTruncation() {
        User stu = userRepository.findByEmail("test_longtitle@test.com").orElseGet(() -> {
            User u = new User();
            u.setEmail("test_longtitle@test.com");
            u.setUsername("test_longtitle");
            u.setName("Test Long Title Student");
            u.setPassword(passwordService.encode("P@ssword123"));
            u.setRole(Role.STUDENT);
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setIsActive(true);
            return userRepository.save(u);
        });

        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain iotDomain = domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && (d.getName().toLowerCase().contains("iot") || d.getName().toLowerCase().contains("embedded")))
                .findFirst()
                .orElseGet(() -> domainRepository.findAll().get(0));

        StudentProfile profile = studentProfileRepository.findByUserId(stu.getId()).orElseGet(() -> {
            StudentProfile p = new StudentProfile();
            p.setUser(stu); p.setBranch(branch); p.setDomain(iotDomain);
            p.setAcademicLevel("UG"); p.setTeamSize(3); p.setAvailableTimeWeeks(14);
            return studentProfileRepository.save(p);
        });

        Project project = new Project();
        project.setTitle("Test Long Requirement Roadmap Project");
        project.setDescription("Synthetic test verifying roadmap generation handles long requirement titles.");
        project.setDomain(iotDomain);
        project.setIsCatalog(false);
        project.setStudentProfile(profile);
        project.setComplexityLevel("MEDIUM");
        project.setEstimatedWeeks(12);
        project.setQualityScore(85.0);
        project.setQualityApproved(true);
        project = projectRepository.save(project);

        String longReq1 = "Continuous Real-Time Triaxial Bearing Vibration & Thermal Anomaly Telemetry Acquisition Over Encrypted MQTT";
        String longReq2 = "Automated Equipment Health Scoring Dashboard With Historical Trend Comparison & Maintenance Alert Dispatch";
        String longReq3 = "Edge Buffer Synchronization and Fault-Tolerant MicroSD Fallback Persistence Across Factory Network Outages";

        for (int i = 0; i < 3; i++) {
            String title = i == 0 ? longReq1 : (i == 1 ? longReq2 : longReq3);
            ProjectRequirement req = new ProjectRequirement();
            req.setProject(project);
            req.setStudentProfile(profile);
            req.setReqCode("REQ-L0" + (i + 1));
            req.setTitle(title);
            req.setRequirementText(title);
            requirementRepository.save(req);
        }

        RoadmapResponse roadmap = roadmapService.generateOrGetRoadmap(stu.getUsername(), project.getId(), null);
        taskRepository.flush();
        assertNotNull(roadmap);

        List<ProjectTask> savedTasks = taskRepository.findByProjectIdAndStudentProfileIdOrderByDueDateAsc(project.getId(), profile.getId());
        assertFalse(savedTasks.isEmpty());
        assertTrue(
                savedTasks.stream().allMatch(t -> t.getTitle().length() <= 200),
                "Expected all generated task titles to fit within VARCHAR(200)"
        );
        assertTrue(
                savedTasks.stream().anyMatch(t -> t.getDescription() != null && t.getDescription().contains(longReq1)),
                "Expected full requirement title text preserved in task description without silent loss"
        );
    }
}
