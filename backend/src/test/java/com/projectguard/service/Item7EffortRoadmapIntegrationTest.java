package com.projectguard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.entity.EngineeringBranch;
import com.projectguard.entity.Project;
import com.projectguard.entity.ProjectDomain;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.Technology;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.EngineeringBranchRepository;
import com.projectguard.repository.ProjectDomainRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.StudentProfileRepository;
import com.projectguard.repository.TechnologyRepository;
import com.projectguard.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Item7EffortRoadmapIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void effortFallbackDisclosesAssumed6RequirementsAndRoadmapAlignsTotalHoursAndDuration() throws Exception {
        String ts = String.valueOf(System.currentTimeMillis());
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        Technology tech = technologyRepository.findAll().get(0);

        User student = new User();
        student.setUsername("test_item7_student_" + ts);
        student.setEmail("test_item7_student_" + ts + "@projectguard.local");
        student.setName("Test Item7 Student");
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
        profile.setAvailableTimeWeeks(16);
        profile.setTeamSize(2);
        profile = studentProfileRepository.save(profile);

        Project project = new Project();
        project.setStudentProfile(profile);
        project.setIsCatalog(false);
        project.setDomain(domain);
        project.setComplexityLevel("ADVANCED");
        project.setTitle("Test Item7 Integrated Effort Roadmap Project " + ts);
        project.setDescription("Synthetic test project with 0 requirements to verify fallback disclosure and effort alignment");
        project = projectRepository.save(project);

        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());
        LocalDate start = LocalDate.now();

        MvcResult estRes = mockMvc.perform(post("/api/projects/" + project.getId() + "/effort-estimation")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"" + start + "\",\"teamSizeOverride\":2,\"weeklyHoursOverride\":10.0,\"complexityOverride\":\"ADVANCED\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode estJson = objectMapper.readTree(estRes.getResponse().getContentAsString());

        assertTrue(estJson.path("noRequirements").asBoolean(false),
                "Effort estimation with 0 requirements must explicitly flag noRequirements=true");
        assertFalse(estJson.path("requirementCountFallbackUsed").asBoolean(true),
                "Effort estimation must NOT silently assume 6 requirements when none exist");
        assertTrue(!estJson.has("assumedRequirementCount") || estJson.path("assumedRequirementCount").isNull(),
                "assumedRequirementCount must be null when no fallback assumption is made");
        assertEquals(0, estJson.path("actualRequirementCount").asInt(-1));
        assertTrue(estJson.path("assumptions").asText("").toLowerCase().contains("no requirements recorded"),
                "Assumptions text must disclose the no-requirements state: " + estJson.path("assumptions").asText(""));
        assertFalse(estJson.path("assumptions").asText("").toLowerCase().contains("assumes 6 requirements"),
                "Assumptions text must NOT claim an assumed 6-requirement fallback");

        double expectedEffortHours = estJson.path("totalEstimatedHours").asDouble();
        LocalDate expectedEndDate = LocalDate.parse(estJson.path("estimatedCompletionDate").asText());

        MvcResult roadmapRes = mockMvc.perform(post("/api/projects/" + project.getId() + "/roadmap")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"" + start + "\",\"regenerateExisting\":true}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode roadmapJson = objectMapper.readTree(roadmapRes.getResponse().getContentAsString());

        assertEquals(expectedEffortHours, roadmapJson.path("totalEstimatedHours").asDouble(), 0.5,
                "Roadmap totalEstimatedHours must match Effort Estimation realisticHours instead of hardcoded 169h");
        LocalDate roadmapEndDate = LocalDate.parse(roadmapJson.path("projectedCompletionDate").asText());
        long dayDiff = Math.abs(ChronoUnit.DAYS.between(expectedEndDate, roadmapEndDate));
        assertTrue(dayDiff <= 2,
                "Roadmap projectedCompletionDate (" + roadmapEndDate + ") must align with Effort completionDate (" + expectedEndDate + ")");
        assertEquals(estJson.path("assumptions").asText(), roadmapJson.path("effortAssumptions").asText());
    }
}
