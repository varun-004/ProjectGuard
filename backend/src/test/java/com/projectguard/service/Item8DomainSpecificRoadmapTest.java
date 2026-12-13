package com.projectguard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.entity.EngineeringBranch;
import com.projectguard.entity.Project;
import com.projectguard.entity.ProjectDomain;
import com.projectguard.entity.ProjectRequirement;
import com.projectguard.entity.ProjectTechnology;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.Technology;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.EngineeringBranchRepository;
import com.projectguard.repository.ProjectDomainRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.ProjectRequirementRepository;
import com.projectguard.repository.ProjectTechnologyRepository;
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

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Item8DomainSpecificRoadmapTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectTechnologyRepository projectTechnologyRepository;
    @Autowired private ProjectRequirementRepository projectRequirementRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;

    private ProjectDomain findOrFailDomain(String keyword) {
        return domainRepository.findAll().stream()
                .filter(d -> d.getName() != null && d.getName().toLowerCase().contains(keyword.toLowerCase()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing seeded domain matching: " + keyword));
    }

    private Project createProject(StudentProfile profile, ProjectDomain domain, String title,
                                  String techKeyword, List<String> reqTitles) {
        Project p = new Project();
        p.setStudentProfile(profile);
        p.setIsCatalog(false);
        p.setDomain(domain);
        p.setComplexityLevel("INTERMEDIATE");
        p.setTitle(title);
        p.setDescription("Synthetic test project for domain-specific roadmap");
        p = projectRepository.save(p);

        if (techKeyword != null) {
            Technology tech = technologyRepository.findAll().stream()
                    .filter(t -> t.getName() != null && t.getName().toLowerCase().contains(techKeyword.toLowerCase()))
                    .findFirst()
                    .orElse(technologyRepository.findAll().get(0));
            ProjectTechnology pt = new ProjectTechnology();
            pt.setProject(p);
            pt.setTechnology(tech);
            projectTechnologyRepository.save(pt);
            p.getProjectTechnologies().add(pt);
        }

        for (int i = 0; i < reqTitles.size(); i++) {
            ProjectRequirement req = new ProjectRequirement();
            req.setProject(p);
            req.setStudentProfile(profile);
            req.setReqCode("REQ-0" + (i + 1));
            req.setTitle(reqTitles.get(i));
            req.setRequirementText(reqTitles.get(i));
            req.setCategory("FUNCTIONAL");
            req = projectRequirementRepository.save(req);
            p.getRequirements().add(req);
        }
        return projectRepository.save(p);
    }

    private String flattenMilestoneAndTaskText(JsonNode roadmapJson) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode m : roadmapJson.path("milestones")) {
            sb.append(m.path("title").asText("")).append(" | ")
              .append(m.path("deliverables").asText("")).append(" | ");
            for (JsonNode t : m.path("tasks")) {
                sb.append(t.path("title").asText("")).append(" | ")
                  .append(t.path("description").asText("")).append(" | ");
            }
        }
        return sb.toString();
    }

    @Test
    void roadmapDiffersByDomainAndTechnologiesAndLabelsGenericFallbackWhenDomainMissing() throws Exception {
        String ts = String.valueOf(System.currentTimeMillis());
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain aiDomain = findOrFailDomain("AI");
        ProjectDomain iotDomain = findOrFailDomain("IoT");
        ProjectDomain webDomain = findOrFailDomain("Web");
        Technology defaultTech = technologyRepository.findAll().get(0);

        User student = new User();
        student.setUsername("test_item8_student_" + ts);
        student.setEmail("test_item8_student_" + ts + "@projectguard.local");
        student.setName("Test Item8 Student");
        student.setPassword(passwordEncoder.encode("StrongPass!123"));
        student.setRole(Role.STUDENT);
        student.setAuthProvider(AuthProvider.LOCAL);
        student.setIsActive(true);
        student = userRepository.save(student);

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setBranch(branch);
        profile.setDomain(aiDomain);
        profile.setTechnology(defaultTech);
        profile.setAvailableTimeWeeks(14);
        profile.setTeamSize(2);
        profile = studentProfileRepository.save(profile);

        Project aiProject = createProject(profile, aiDomain, "Test Item8 ML " + ts,
                "Python", List.of("Anomaly Model Training", "Feature Drift Evaluation"));
        Project iotProject = createProject(profile, iotDomain, "Test Item8 IoT " + ts,
                "ESP32", List.of("Edge Telemetry Acquisition", "MQTT Alert Dispatch"));
        Project webProject = createProject(profile, webDomain, "Test Item8 Web " + ts,
                "React", List.of("Tenant Billing Portal", "Role Audit Trail"));
        Project noDomainProject = createProject(profile, null, "Test Item8 NoDomain " + ts,
                null, List.of());

        String auth = "Bearer " + jwtService.generateToken(student.getUsername(), Role.STUDENT.name());

        JsonNode aiRoad = objectMapper.readTree(mockMvc.perform(post("/api/projects/" + aiProject.getId() + "/roadmap")
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regenerateExisting\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        JsonNode iotRoad = objectMapper.readTree(mockMvc.perform(post("/api/projects/" + iotProject.getId() + "/roadmap")
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regenerateExisting\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        JsonNode webRoad = objectMapper.readTree(mockMvc.perform(post("/api/projects/" + webProject.getId() + "/roadmap")
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regenerateExisting\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        JsonNode genericRoad = objectMapper.readTree(mockMvc.perform(post("/api/projects/" + noDomainProject.getId() + "/roadmap")
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regenerateExisting\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        String aiText = flattenMilestoneAndTaskText(aiRoad);
        String iotText = flattenMilestoneAndTaskText(iotRoad);
        String webText = flattenMilestoneAndTaskText(webRoad);

        // Distinct phase content across 3 domains
        assertNotEquals(aiText, iotText, "AI/ML and IoT roadmaps must have different domain phase content");
        assertNotEquals(iotText, webText, "IoT and Web roadmaps must have different domain phase content");
        assertNotEquals(aiText, webText, "AI/ML and Web roadmaps must have different domain phase content");

        // Each domain roadmap reflects its domain, technologies, and stored requirements
        assertTrue(aiText.toLowerCase().contains("dataset") || aiText.toLowerCase().contains("model"),
                "AI/ML roadmap must include dataset/model phases");
        assertTrue(aiText.contains("Anomaly Model Training") || aiText.contains("Feature Drift Evaluation"),
                "AI/ML roadmap must reference project requirements");
        assertTrue(iotText.toLowerCase().contains("hardware") || iotText.toLowerCase().contains("sensor") || iotText.toLowerCase().contains("firmware") || iotText.toLowerCase().contains("telemetry"),
                "IoT roadmap must include hardware/firmware/telemetry phases");
        assertTrue(iotText.contains("Edge Telemetry Acquisition") || iotText.contains("MQTT Alert Dispatch"),
                "IoT roadmap must reference project requirements");
        assertTrue(webText.toLowerCase().contains("api") || webText.toLowerCase().contains("frontend") || webText.toLowerCase().contains("ui"),
                "Web roadmap must include web API/UI phases");

        // Missing domain returns clear generic label
        assertTrue(genericRoad.path("genericFallbackUsed").asBoolean(false),
                "Missing domain must flag genericFallbackUsed=true");
        assertTrue(genericRoad.path("summary").asText("").toLowerCase().contains("generic"),
                "Missing domain summary must clearly state generic roadmap fallback: " + genericRoad.path("summary").asText(""));
    }
}
