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
import com.projectguard.repository.ProjectMilestoneRepository;
import com.projectguard.repository.ProjectRepository;
import com.projectguard.repository.ProjectTaskRepository;
import com.projectguard.repository.ProjectTeamRepository;
import com.projectguard.repository.StudentProfileRepository;
import com.projectguard.repository.TaskEffortLogRepository;
import com.projectguard.repository.TeamActivityLogRepository;
import com.projectguard.repository.TeamMemberRepository;
import com.projectguard.repository.TechnologyRepository;
import com.projectguard.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Item6SharedTeamExecutionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private EngineeringBranchRepository branchRepository;
    @Autowired private ProjectDomainRepository domainRepository;
    @Autowired private TechnologyRepository technologyRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectMilestoneRepository milestoneRepository;
    @Autowired private ProjectTaskRepository taskRepository;
    @Autowired private TaskEffortLogRepository effortLogRepository;
    @Autowired private ProjectTeamRepository teamRepository;
    @Autowired private TeamMemberRepository memberRepository;
    @Autowired private TeamActivityLogRepository activityLogRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<Long> createdTeamIds = new ArrayList<>();
    private final List<Long> createdProjectIds = new ArrayList<>();
    private final List<Long> createdProfileIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long pid : createdProjectIds) {
            var tasks = taskRepository.findByProjectIdOrderByDueDateAsc(pid);
            for (var t : tasks) {
                effortLogRepository.deleteAll(effortLogRepository.findByTaskIdOrderByLogDateDesc(t.getId()));
            }
            taskRepository.deleteAll(tasks);
            milestoneRepository.deleteAll(milestoneRepository.findByProjectIdOrderByOrderIndexAsc(pid));
        }
        for (Long tid : createdTeamIds) {
            activityLogRepository.deleteAll(activityLogRepository.findTop50ByTeamIdOrderByCreatedAtDesc(tid));
            memberRepository.deleteAll(memberRepository.findByTeamIdOrderByCreatedAtAsc(tid));
            teamRepository.findById(tid).ifPresent(teamRepository::delete);
        }
        for (Long pid : createdProjectIds) {
            projectRepository.findById(pid).ifPresent(projectRepository::delete);
        }
        for (Long spId : createdProfileIds) {
            studentProfileRepository.findById(spId).ifPresent(studentProfileRepository::delete);
        }
        for (Long uid : createdUserIds) {
            userRepository.findById(uid).ifPresent(userRepository::delete);
        }
    }

    private User createStudent(String username, EngineeringBranch branch, ProjectDomain domain, Technology tech) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(username + "@projectguard.local");
        u.setName(username);
        u.setPassword(passwordEncoder.encode("StrongPass!123"));
        u.setRole(Role.STUDENT);
        u.setAuthProvider(AuthProvider.LOCAL);
        u.setIsActive(true);
        u = userRepository.save(u);
        createdUserIds.add(u.getId());

        StudentProfile sp = new StudentProfile();
        sp.setUser(u);
        sp.setBranch(branch);
        sp.setDomain(domain);
        sp.setTechnology(tech);
        sp.setAvailableTimeWeeks(12);
        sp.setTeamSize(3);
        sp = studentProfileRepository.save(sp);
        createdProfileIds.add(sp.getId());
        return u;
    }

    @Test
    void activeTeamMembersShareMilestonesTasksRoadmapAndEffortAttributionWhileOutsidersGet403() throws Exception {
        String ts = String.valueOf(System.currentTimeMillis());
        EngineeringBranch branch = branchRepository.findAll().get(0);
        ProjectDomain domain = domainRepository.findAll().get(0);
        Technology tech = technologyRepository.findAll().get(0);

        User lead = createStudent("test_item6_lead_" + ts, branch, domain, tech);
        User dev = createStudent("test_item6_dev_" + ts, branch, domain, tech);
        User reviewer = createStudent("test_item6_rev_" + ts, branch, domain, tech);
        User outsider = createStudent("test_item6_out_" + ts, branch, domain, tech);

        StudentProfile leadProfile = studentProfileRepository.findByUserId(lead.getId()).orElseThrow();
        Project project = new Project();
        project.setStudentProfile(leadProfile);
        project.setIsCatalog(false);
        project.setDomain(domain);
        project.setTitle("Test Item6 Shared Team Project " + ts);
        project.setDescription("Synthetic test project for team task sharing");
        project = projectRepository.save(project);
        createdProjectIds.add(project.getId());

        String leadAuth = "Bearer " + jwtService.generateToken(lead.getUsername(), Role.STUDENT.name());
        String devAuth = "Bearer " + jwtService.generateToken(dev.getUsername(), Role.STUDENT.name());
        String revAuth = "Bearer " + jwtService.generateToken(reviewer.getUsername(), Role.STUDENT.name());
        String outsiderAuth = "Bearer " + jwtService.generateToken(outsider.getUsername(), Role.STUDENT.name());

        // Lead creates milestone & task before inviting dev
        MvcResult msRes = mockMvc.perform(post("/api/projects/" + project.getId() + "/milestones")
                        .header("Authorization", leadAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared Architecture Milestone\",\"dueDate\":\"" + LocalDate.now().plusDays(14) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long milestoneId = objectMapper.readTree(msRes.getResponse().getContentAsString()).path("id").asLong();

        MvcResult taskRes = mockMvc.perform(post("/api/milestones/" + milestoneId + "/tasks")
                        .header("Authorization", leadAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared API Endpoint\",\"priority\":\"HIGH\",\"estimatedHours\":10.0,\"dueDate\":\"" + LocalDate.now().plusDays(7) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString()).path("id").asLong();

        // Lead creates team and adds Developer + Reviewer
        MvcResult teamRes = mockMvc.perform(post("/api/teams")
                        .header("Authorization", leadAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Team " + ts + "\",\"projectId\":" + project.getId() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long teamId = objectMapper.readTree(teamRes.getResponse().getContentAsString()).path("id").asLong();
        createdTeamIds.add(teamId);

        mockMvc.perform(post("/api/teams/" + teamId + "/invite")
                        .header("Authorization", leadAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + dev.getUsername() + "\",\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/teams/" + teamId + "/accept")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/teams/" + teamId + "/invite")
                        .header("Authorization", leadAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + reviewer.getUsername() + "\",\"role\":\"REVIEWER\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/teams/" + teamId + "/accept")
                        .header("Authorization", revAuth))
                .andExpect(status().isOk());

        // 1. Developer sees shared milestones, tasks, progress, and roadmap (same tasks as Team dashboard)
        MvcResult devMsRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/milestones")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode devMsJson = objectMapper.readTree(devMsRes.getResponse().getContentAsString());
        assertEquals(1, devMsJson.size(), "Active team member must see shared milestone created by lead");

        MvcResult devTasksRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/tasks")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode devTasksJson = objectMapper.readTree(devTasksRes.getResponse().getContentAsString());
        assertEquals(1, devTasksJson.size(), "Active team member must see shared task created by lead");
        assertEquals(taskId, devTasksJson.get(0).path("id").asLong());

        MvcResult devProgRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/progress")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(1, objectMapper.readTree(devProgRes.getResponse().getContentAsString()).path("totalTasks").asInt());

        MvcResult devRoadmapRes = mockMvc.perform(get("/api/projects/" + project.getId() + "/roadmap")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode devRoadmapJson = objectMapper.readTree(devRoadmapRes.getResponse().getContentAsString());
        assertEquals(1, devRoadmapJson.path("totalMilestones").asInt(),
                "Roadmap for team member must show shared team milestone, not duplicate/empty");
        assertEquals(1, devRoadmapJson.path("totalTasks").asInt());

        // 2. Developer updates task status & logs effort (attributed to developer)
        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", devAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared API Endpoint\",\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/tasks/" + taskId + "/effort-logs")
                        .header("Authorization", devAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hoursSpent\":2.5,\"logDate\":\"" + LocalDate.now() + "\",\"description\":\"Implemented shared API\"}"))
                .andExpect(status().isCreated());

        MvcResult effortRes = mockMvc.perform(get("/api/tasks/" + taskId + "/effort-logs")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode effortJson = objectMapper.readTree(effortRes.getResponse().getContentAsString());
        assertEquals(1, effortJson.size());
        assertEquals(dev.getUsername(), effortJson.get(0).path("loggedByUsername").asText(),
                "Effort log must attribute the logged hours to the member who logged them");

        // Team dashboard attributes loggedHours to dev even if task isn't assigned to dev
        MvcResult dashRes = mockMvc.perform(get("/api/teams/" + teamId + "/dashboard")
                        .header("Authorization", devAuth))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dashJson = objectMapper.readTree(dashRes.getResponse().getContentAsString());
        double devLoggedHours = -1.0;
        for (JsonNode m : dashJson.path("team").path("members")) {
            if (dev.getUsername().equals(m.path("username").asText())) {
                devLoggedHours = m.path("loggedHours").asDouble();
            }
        }
        assertEquals(2.5, devLoggedHours, 0.01, "Team dashboard must credit loggedHours to the member who logged effort");

        // 3. Reviewer can read shared tasks, but cannot mutate unassigned tasks (403)
        mockMvc.perform(get("/api/projects/" + project.getId() + "/tasks")
                        .header("Authorization", revAuth))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", revAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared API Endpoint\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());

        // 4. Outsider cannot read or mutate team project milestones/tasks (403)
        mockMvc.perform(get("/api/projects/" + project.getId() + "/milestones")
                        .header("Authorization", outsiderAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/tasks")
                        .header("Authorization", outsiderAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/projects/" + project.getId() + "/roadmap")
                        .header("Authorization", outsiderAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", outsiderAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared API Endpoint\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
    }
}
