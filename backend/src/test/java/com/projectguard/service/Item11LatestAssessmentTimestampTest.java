package com.projectguard.service;

import com.projectguard.dto.recommendation.ProjectRecommendationResponse;
import com.projectguard.dto.techvalidation.TechItemValidationDto;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class Item11LatestAssessmentTimestampTest {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private AssessmentResultRepository assessmentResultRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectTechnologyRepository projectTechnologyRepository;
    @Autowired private RecommendationEngineService recommendationEngineService;
    @Autowired private TechStackValidationService techStackValidationService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void retakingAssessmentWithLowerLatestScoreUpdatesRecommendationAndTechValidationInputs() {
        String ts = String.valueOf(System.currentTimeMillis());
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        Technology tech = technologyRepository.findAll().stream()
                .filter(t -> t.getSkills() != null && !t.getSkills().isEmpty())
                .findFirst()
                .orElseThrow();
        Skill targetSkill = tech.getSkills().get(0);

        User student = new User();
        student.setUsername("test_item11_student_" + ts);
        student.setEmail("test_item11_student_" + ts + "@projectguard.local");
        student.setName("Test Item11 Student");
        student.setPassword(passwordEncoder.encode("StrongPass!123"));
        student.setRole(Role.STUDENT);
        student.setAuthProvider(AuthProvider.LOCAL);
        student.setIsActive(true);
        student = userRepository.save(student);

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setBranch(branch);
        profile.setDomain(domain);
        profile.setTechnology(tech);
        profile.setAvailableTimeWeeks(14);
        profile.setTeamSize(3);
        profile = studentProfileRepository.save(profile);

        StudentSkill ss = new StudentSkill();
        ss.setStudentProfile(profile);
        ss.setSkill(targetSkill);
        ss.setProficiencyLevel(ProficiencyLevel.INTERMEDIATE);
        ss.setYearsOfExperience(1.0);
        studentSkillRepository.save(ss);
        profile.getStudentSkills().add(ss);
        profile = studentProfileRepository.save(profile);

        // Project requiring targetSkill + tech
        Project project = new Project();
        project.setStudentProfile(profile);
        project.setIsCatalog(false);
        project.setDomain(domain);
        project.setComplexityLevel("INTERMEDIATE");
        project.setTitle("Test Item11 Assessment Recency Project " + ts);
        project.setProblemStatement("Synthetic verification project requiring assessed target skill proficiency.");
        project.setProposedSolution("Synthetic solution.");
        project.setTargetBranches(new java.util.ArrayList<>(List.of(branch)));
        project.setRequiredSkills(new java.util.ArrayList<>(List.of(targetSkill)));
        project = projectRepository.save(project);

        ProjectTechnology pt = new ProjectTechnology();
        pt.setProject(project);
        pt.setTechnology(tech);
        projectTechnologyRepository.save(pt);
        project.getProjectTechnologies().add(pt);
        project = projectRepository.save(project);

        // Older attempt (T - 2 days): scored 92% ADVANCED
        AssessmentResult olderHigh = new AssessmentResult();
        olderHigh.setStudentProfile(profile);
        olderHigh.setSkill(targetSkill);
        olderHigh.setScore(18);
        olderHigh.setPercentage(92.0);
        olderHigh.setLevel(ProficiencyLevel.ADVANCED);
        olderHigh.setCreatedAt(LocalDateTime.now().minusDays(2));
        assessmentResultRepository.saveAndFlush(olderHigh);

        // Retake (T - 5 minutes): scored 35% BEGINNER — latest by createdAt!
        AssessmentResult newerLow = new AssessmentResult();
        newerLow.setStudentProfile(profile);
        newerLow.setSkill(targetSkill);
        newerLow.setScore(5);
        newerLow.setPercentage(35.0);
        newerLow.setLevel(ProficiencyLevel.BEGINNER);
        newerLow.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        assessmentResultRepository.saveAndFlush(newerLow);

        // 1. RecommendationEngineService must use the latest 35% BEGINNER attempt, flagging a gap!
        List<ProjectRecommendationResponse> recs = recommendationEngineService.generateRecommendations(profile);
        Long targetProjectId = project.getId();
        ProjectRecommendationResponse rec = recs.stream()
                .filter(r -> targetProjectId.equals(r.getProjectId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected project recommendation to be returned"));

        assertTrue(rec.getIdentifiedGaps().stream().anyMatch(g -> g.contains("35") || g.contains("BEGINNER")),
                "Recommendation gaps must reflect the LATEST 35% BEGINNER retake rather than older 92% ADVANCED score. Gaps: " + rec.getIdentifiedGaps());

        // 2. TechStackValidationService must reflect latest 35% BEGINNER assessment (not older 92% ADVANCED compScore=95)
        TechValidationResponse tv = techStackValidationService.validateProjectTechStack(student.getUsername(), project.getId(), null);
        TechItemValidationDto item = tv.getTechnologies().stream()
                .filter(t -> t.getTechnologyName().equalsIgnoreCase(tech.getName()))
                .findFirst()
                .orElseThrow();
        assertTrue(item.getCompatibilityScore() < 80.0,
                "Tech validation compatibilityScore must reflect latest 35% BEGINNER assessment, not older 92% ADVANCED score (got "
                        + item.getCompatibilityScore() + ", reason=" + item.getFitReason() + ")");
    }
}
