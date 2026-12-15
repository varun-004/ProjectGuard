package com.projectguard.service;

import com.projectguard.dto.recommendation.GenerateFreshProjectsResponse;
import com.projectguard.dto.recommendation.ProjectRecommendationResponse;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.ProficiencyLevel;
import com.projectguard.repository.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Stubbed HTTP server regression tests for {@link AiProjectGeneratorService} retry/backoff,
 * error categorization, secret sanitization, safety blocks, and unified property fallback.
 */
@ExtendWith(MockitoExtension.class)
class AiProjectGeneratorHttpRetryTest {

    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private AssessmentResultRepository assessmentResultRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private TechnologyRepository technologyRepository;
    @Mock private EngineeringBranchRepository branchRepository;
    @Mock private RecommendationEngineService recommendationEngineService;
    @Mock private StudentRecommendationHistoryRepository historyRepository;
    @Mock private StudentProjectRecommendationRepository recommendationRepository;

    private AiProjectGeneratorService service;
    private HttpServer server;
    private User testUser;
    private StudentProfile testProfile;
    private EngineeringBranch testBranch;
    private ProjectDomain testDomain;
    private Technology testTech;
    private Skill testSkill;

    @BeforeEach
    void setUp() throws Exception {
        service = new AiProjectGeneratorService(
                userRepository, studentProfileRepository, assessmentResultRepository,
                projectRepository, skillRepository, technologyRepository,
                branchRepository, recommendationEngineService, historyRepository, recommendationRepository
        );
        ReflectionTestUtils.setField(service, "aiProvider", "gemini");
        ReflectionTestUtils.setField(service, "geminiApiKey", "stub-secret-key-xyz999");
        ReflectionTestUtils.setField(service, "geminiModel", "gemini-3.5-flash-lite");
        ReflectionTestUtils.setField(service, "timeoutSeconds", 5);
        ReflectionTestUtils.setField(service, "maxGenerateCount", 5);
        ReflectionTestUtils.setField(service, "maxRetryAttempts", 3);
        ReflectionTestUtils.setField(service, "retryBaseDelayMs", 15L);
        ReflectionTestUtils.setField(service, "projectQualityGateService", new ProjectQualityGateService());

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta";
        ReflectionTestUtils.setField(service, "geminiBaseUrl", baseUrl);

        testUser = new User();
        testUser.setId(501L);
        testUser.setUsername("test_retry_stu");
        testUser.setEmail("test_retry_stu@example.com");

        testBranch = new EngineeringBranch();
        testBranch.setId(1L);
        testBranch.setName("Computer Science & Engineering");

        testDomain = new ProjectDomain();
        testDomain.setId(2L);
        testDomain.setName("AI / Machine Learning");

        testTech = new Technology();
        testTech.setId(3L);
        testTech.setName("Python");

        testSkill = new Skill();
        testSkill.setId(4L);
        testSkill.setName("Machine Learning");

        testProfile = new StudentProfile();
        testProfile.setId(50L);
        testProfile.setUser(testUser);
        testProfile.setBranch(testBranch);
        testProfile.setDomain(testDomain);
        testProfile.setTechnology(testTech);
        testProfile.setTeamSize(3);
        testProfile.setAvailableTimeWeeks(14);
        StudentSkill ss = new StudentSkill();
        ss.setSkill(testSkill);
        ss.setProficiencyLevel(ProficiencyLevel.INTERMEDIATE);
        testProfile.setStudentSkills(List.of(ss));

        lenient().when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        lenient().when(studentProfileRepository.findByUserId(testUser.getId())).thenReturn(Optional.of(testProfile));
        lenient().when(assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(testProfile.getId()))
                .thenReturn(Collections.emptyList());
        lenient().when(projectRepository.findByStudentProfileId(testProfile.getId())).thenReturn(Collections.emptyList());
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void stubEndpoint(BiFunction<Integer, com.sun.net.httpserver.HttpExchange, StubReply> handler) {
        AtomicInteger calls = new AtomicInteger(0);
        server.createContext("/v1beta/models/", exchange -> {
            int n = calls.incrementAndGet();
            StubReply reply = handler.apply(n, exchange);
            if (reply.retryAfter != null) {
                exchange.getResponseHeaders().set("Retry-After", reply.retryAfter);
            }
            byte[] bytes = reply.body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(reply.status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
    }

    private record StubReply(int status, String body, String retryAfter) {}

    private static String validGeminiPayload(String title) {
        return """
                {
                  "candidates": [
                    {
                      "finishReason": "STOP",
                      "content": {
                        "parts": [
                          {
                            "text": "[{\\"title\\":\\"%s\\",\\"problemStatement\\":\\"Frequent transformer thermal failures cause unplanned regional power outages, grid instability, and expensive downtime.\\",\\"proposedSolution\\":\\"Streaming substation telemetry analytics using gradient boosted regression and automated early warning dispatch.\\",\\"targetBranches\\":[\\"Computer Science & Engineering\\"],\\"technologies\\":[\\"Python\\"],\\"requiredSkills\\":[\\"Machine Learning\\"],\\"mvpScope\\":\\"Telemetry ingestion service, thermal drift risk dashboard, and REST alert API.\\",\\"requirements\\":[\\"Real-time substation ingestion\\",\\"Overheat anomaly alerts\\"],\\"targetStakeholders\\":\\"Substation operators, grid reliability engineers, and maintenance crews.\\",\\"evaluationMetrics\\":\\"Sub-300ms alert latency and >=90%% precision on historical fault traces.\\",\\"testingValidation\\":\\"Temporal cross-validation, integration tests, and precision-recall benchmarking.\\",\\"personalizationRationale\\":\\"Built around Python and Machine Learning assessments.\\",\\"complexityLevel\\":\\"INTERMEDIATE\\",\\"estimatedWeeks\\":14,\\"minTeamSize\\":2,\\"maxTeamSize\\":4,\\"industryValue\\":\\"Reduces transformer outage costs.\\"}]"
                          }
                        ]
                      }
                    }
                  ]
                }
                """.formatted(title);
    }

    @Test
    @DisplayName("503 transient errors retry up to 3 attempts and succeed without duplicate saves")
    void transient503_retriesAndSucceedsOnThirdAttempt() {
        AtomicInteger attempts = new AtomicInteger(0);
        stubEndpoint((n, ex) -> {
            attempts.incrementAndGet();
            if (n < 3) {
                return new StubReply(503, "{\"error\":{\"code\":503,\"message\":\"This model is currently experiencing high demand.\"}}", "1");
            }
            return new StubReply(200, validGeminiPayload("Substation Thermal Fault Predictor"), null);
        });

        when(projectRepository.existsByTitleIgnoreCase("Substation Thermal Fault Predictor")).thenReturn(false);
        when(branchRepository.findAll()).thenReturn(List.of(testBranch));
        when(technologyRepository.findAll()).thenReturn(List.of(testTech));
        when(skillRepository.findAll()).thenReturn(List.of(testSkill));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            if (p.getId() == null) p.setId(801L);
            return p;
        });
        ProjectRecommendationResponse rec = new ProjectRecommendationResponse();
        rec.setProjectId(801L);
        rec.setTitle("Substation Thermal Fault Predictor");
        rec.setMatchScore(86.0);
        when(recommendationEngineService.scoreProject(any(), eq(testProfile), anyMap(), anyMap())).thenReturn(rec);

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 1);

        assertEquals(3, attempts.get(), "Must make 3 bounded attempts on 503");
        assertTrue(resp.isGeminiContributed());
        assertEquals(1, resp.getSavedCount());
        assertEquals("Substation Thermal Fault Predictor", resp.getRecommendations().getFirst().getTitle());
    }

    @Test
    @DisplayName("Persistent 503 exhausts 3 attempts cleanly without persisting partial projects")
    void persistent503_exhaustsRetriesAndReturnsProviderBusyCategory() {
        AtomicInteger attempts = new AtomicInteger(0);
        stubEndpoint((n, ex) -> {
            attempts.incrementAndGet();
            return new StubReply(503, "{\"error\":{\"code\":503,\"message\":\"This model is currently experiencing high demand.\"}}", null);
        });

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 2);

        assertEquals(3, attempts.get(), "Must attempt 3 times before reporting 503 failure");
        assertFalse(resp.isGeminiContributed());
        assertEquals(0, resp.getSavedCount());
        assertEquals("PROVIDER_BUSY", resp.getErrorCategory());
        assertTrue(resp.isRetryable());
        assertTrue(resp.getMessage().contains("busy"));
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("429 quota retries cleanly up to 3 attempts honoring Retry-After and exposes QUOTA_EXCEEDED")
    void quota429_retriesAndReturnsQuotaCategory() {
        AtomicInteger attempts = new AtomicInteger(0);
        stubEndpoint((n, ex) -> {
            attempts.incrementAndGet();
            return new StubReply(429, "{\"error\":{\"code\":429,\"message\":\"Quota exceeded for requests per minute.\"}}", "1");
        });

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 2);

        assertEquals(3, attempts.get());
        assertFalse(resp.isGeminiContributed());
        assertEquals("QUOTA_EXCEEDED", resp.getErrorCategory());
        assertTrue(resp.isRetryable());
        assertTrue(resp.getMessage().toLowerCase().contains("quota"));
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("400 invalid request fails immediately on attempt 1 without retrying")
    void badRequest400_neverRetries() {
        AtomicInteger attempts = new AtomicInteger(0);
        stubEndpoint((n, ex) -> {
            attempts.incrementAndGet();
            return new StubReply(400, "{\"error\":{\"code\":400,\"message\":\"Invalid generationConfig parameter\"}}", null);
        });

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 2);

        assertEquals(1, attempts.get(), "400 must NEVER retry");
        assertFalse(resp.isGeminiContributed());
        assertEquals("INVALID_REQUEST", resp.getErrorCategory());
        assertFalse(resp.isRetryable());
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("401/403 auth failure fails immediately without retrying and redacts leaked key material")
    void auth403_neverRetriesAndRedactsKey() {
        AtomicInteger attempts = new AtomicInteger(0);
        stubEndpoint((n, ex) -> {
            attempts.incrementAndGet();
            return new StubReply(403, "{\"error\":{\"code\":403,\"message\":\"API key stub-secret-key-xyz999 rejected\"}}", null);
        });

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 2);

        assertEquals(1, attempts.get(), "403 must NEVER retry");
        assertFalse(resp.isGeminiContributed());
        assertEquals("AUTH_ERROR", resp.getErrorCategory());
        assertFalse(resp.isRetryable());
        assertNotNull(resp.getErrorDetail());
        assertFalse(resp.getErrorDetail().contains("stub-secret-key-xyz999"), "API key must be redacted");
        assertTrue(resp.getErrorDetail().contains("[REDACTED]"));
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("Candidate finishReason SAFETY is detected cleanly as BLOCKED")
    void safetyBlockedCandidate_returnsBlockedCategory() {
        stubEndpoint((n, ex) -> new StubReply(200,
                "{\"candidates\":[{\"finishReason\":\"SAFETY\",\"content\":{\"parts\":[]}}]}", null));

        GenerateFreshProjectsResponse resp = service.generateForUser(testUser.getEmail(), 1);

        assertFalse(resp.isGeminiContributed());
        assertEquals("BLOCKED", resp.getErrorCategory());
        assertFalse(resp.isRetryable());
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("Unified property resolution accepts AI_API_KEY/AI_MODEL fallback when GEMINI_* unset")
    void unifiedPropertyFallback_resolvesKeyAndModel() {
        AiProjectGeneratorService fallbackSvc = new AiProjectGeneratorService(
                userRepository, studentProfileRepository, assessmentResultRepository,
                projectRepository, skillRepository, technologyRepository,
                branchRepository, recommendationEngineService, historyRepository, recommendationRepository
        );
        ReflectionTestUtils.setField(fallbackSvc, "aiProvider", "gemini");
        ReflectionTestUtils.setField(fallbackSvc, "geminiApiKey", "");
        ReflectionTestUtils.setField(fallbackSvc, "fallbackProjectGuardApiKey", "unified-ai-key");
        ReflectionTestUtils.setField(fallbackSvc, "geminiModel", "");
        ReflectionTestUtils.setField(fallbackSvc, "fallbackProjectGuardModel", "gemini-3.5-flash-lite");

        assertTrue(fallbackSvc.isGeminiConfigured());
        assertEquals("unified-ai-key", fallbackSvc.getResolvedApiKey());
        assertEquals("gemini-3.5-flash-lite", fallbackSvc.getResolvedModel());
    }
}

