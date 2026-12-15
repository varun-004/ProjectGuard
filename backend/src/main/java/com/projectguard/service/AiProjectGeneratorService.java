package com.projectguard.service;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.recommendation.GenerateFreshProjectsResponse;
import com.projectguard.dto.recommendation.ProjectRecommendationResponse;
import com.projectguard.dto.recommendation.RecommendationHistoryDto;
import com.projectguard.dto.recommendation.ScoreBreakdownDto;
import com.projectguard.entity.*;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AiProjectGeneratorService — Gemini-powered fresh project generation with score-based personalization.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Resolve the authenticated student's profile using the Security Context (never a client-supplied ID).</li>
 *   <li>Assemble the four student input groups (branch, technology, declared skills, actual assessment results).</li>
 *   <li>Retrieve prior generated project ideas to avoid exact-title and semantic duplicates on repeated requests.</li>
 *   <li>Call Google Gemini REST API securely (using x-goog-api-key header; never logging keys or credentials in URLs).</li>
 *   <li>Apply bounded retries for transient HTTP errors (500, 502, 503, 504) and network glitches.</li>
 *   <li>Robustly parse, extract, and validate structured JSON output.</li>
 *   <li>Check for duplicates against existing project titles (case-insensitive and intra-batch).</li>
 *   <li>Persist non-duplicate projects and link them to database Technologies and Skills.</li>
 *   <li>Score each project using the unmodified {@link RecommendationEngineService} so scores reflect actual student inputs.</li>
 *   <li>Track recommendation history in {@link StudentRecommendationHistoryRepository} to preserve history across quiz changes.</li>
 *   <li>Return transparent scoring, breakdown, and generation metadata reporting partial success honestly.</li>
 * </ol>
 */
@Service
public class AiProjectGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(AiProjectGeneratorService.class);

    // ─── Configuration ───────────────────────────────────────────────────────
    @Value("${projectguard.ai.provider:}")
    private String aiProvider;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${projectguard.ai.api-key:}")
    private String fallbackProjectGuardApiKey;

    @Value("${gemini.api.model:gemini-3.5-flash-lite}")
    private String geminiModel;

    @Value("${projectguard.ai.model:}")
    private String fallbackProjectGuardModel;

    /**
     * Explicit optional fallback model. Empty/disabled by default so the app never silently
     * switches models without explicit configuration approval.
     */
    @Value("${gemini.api.fallback-model:}")
    private String fallbackGeminiModel = "";

    @Value("${gemini.api.base-url:https://generativelanguage.googleapis.com/v1beta}")
    private String geminiBaseUrl = "https://generativelanguage.googleapis.com/v1beta";

    @Value("${gemini.api.timeout-seconds:60}")
    private int timeoutSeconds = 60;

    @Value("${gemini.api.max-generate-count:5}")
    private int maxGenerateCount = 5;

    @Value("${gemini.api.max-retry-attempts:3}")
    private int maxRetryAttempts = 3;

    @Value("${gemini.api.retry-base-delay-ms:1000}")
    private long retryBaseDelayMs = 1000L;

    // ─── Dependencies ────────────────────────────────────────────────────────
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final TechnologyRepository technologyRepository;
    private final EngineeringBranchRepository branchRepository;
    private final RecommendationEngineService recommendationEngineService;
    private final StudentRecommendationHistoryRepository historyRepository;
    private final StudentProjectRecommendationRepository recommendationRepository;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private MlDatasetService mlDatasetService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProjectRequirementRepository projectRequirementRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProjectQualityGateService projectQualityGateService;

    @org.springframework.beans.factory.annotation.Autowired
    public AiProjectGeneratorService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            AssessmentResultRepository assessmentResultRepository,
            ProjectRepository projectRepository,
            SkillRepository skillRepository,
            TechnologyRepository technologyRepository,
            EngineeringBranchRepository branchRepository,
            RecommendationEngineService recommendationEngineService,
            StudentRecommendationHistoryRepository historyRepository,
            StudentProjectRecommendationRepository recommendationRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.technologyRepository = technologyRepository;
        this.branchRepository = branchRepository;
        this.recommendationEngineService = recommendationEngineService;
        this.historyRepository = historyRepository;
        this.recommendationRepository = recommendationRepository;
        this.objectMapper = createConfiguredObjectMapper();
    }

    /** Backward-compatible constructor for testing. */
    public AiProjectGeneratorService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            AssessmentResultRepository assessmentResultRepository,
            ProjectRepository projectRepository,
            SkillRepository skillRepository,
            TechnologyRepository technologyRepository,
            EngineeringBranchRepository branchRepository,
            RecommendationEngineService recommendationEngineService) {
        this(userRepository, studentProfileRepository, assessmentResultRepository,
             projectRepository, skillRepository, technologyRepository,
             branchRepository, recommendationEngineService, null, null);
    }

    private static ObjectMapper createConfiguredObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(JsonReadFeature.ALLOW_TRAILING_COMMA.mappedFeature(), true);
        mapper.configure(JsonReadFeature.ALLOW_UNQUOTED_FIELD_NAMES.mappedFeature(), true);
        mapper.configure(JsonReadFeature.ALLOW_SINGLE_QUOTES.mappedFeature(), true);
        mapper.configure(JsonReadFeature.ALLOW_BACKSLASH_ESCAPING_ANY_CHARACTER.mappedFeature(), true);
        mapper.configure(JsonReadFeature.ALLOW_NON_NUMERIC_NUMBERS.mappedFeature(), true);
        return mapper;
    }

    // ─── Public API ──────────────────────────────────────────────────────────

    /**
     * Resolves the configured Gemini API key from {@code gemini.api.key} or unified {@code projectguard.ai.api-key}.
     * Never uses hardcoded keys.
     */
    public String getResolvedApiKey() {
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            return geminiApiKey.trim();
        }
        if (fallbackProjectGuardApiKey != null && !fallbackProjectGuardApiKey.isBlank()) {
            return fallbackProjectGuardApiKey.trim();
        }
        return null;
    }

    /** Resolves the configured Gemini model name from unified properties. */
    public String getResolvedModel() {
        if (geminiModel != null && !geminiModel.isBlank()) {
            return geminiModel.trim();
        }
        if (fallbackProjectGuardModel != null && !fallbackProjectGuardModel.isBlank()) {
            return fallbackProjectGuardModel.trim();
        }
        return "gemini-3.5-flash-lite";
    }

    /** Returns {@code true} when AI_PROVIDER is explicitly set to 'none'. */
    public boolean isAiExplicitlyDisabled() {
        return aiProvider != null && "none".equalsIgnoreCase(aiProvider.trim());
    }

    /** Returns {@code true} when AI provider is enabled and a non-blank Gemini API key is configured. */
    public boolean isGeminiConfigured() {
        return !isAiExplicitlyDisabled() && getResolvedApiKey() != null;
    }

    /**
     * Generates fresh, personalised project ideas for the authenticated student
     * using the Gemini API, validates them, persists non-duplicate projects,
     * scores them via the existing {@link RecommendationEngineService}, and
     * records history.
     *
     * @param usernameOrEmail Principal name from the Security Context
     * @param requestedCount  Number of ideas to request (capped at max-generate-count)
     * @return populated {@link GenerateFreshProjectsResponse}
     */
    @Transactional
    public GenerateFreshProjectsResponse generateForUser(String usernameOrEmail, int requestedCount) {

        // ── 1. Resolve user and profile ────────────────────────────────────
        User user = userRepository.findByEmail(usernameOrEmail)
                .or(() -> userRepository.findByUsername(usernameOrEmail))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + usernameOrEmail));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException(
                        "Please complete your student profile before requesting project generation."));

        // ── 2. Enforce count limits ─────────────────────────────────────────
        int clampedCount = Math.max(1, Math.min(requestedCount, maxGenerateCount));

        // ── 3. Build response metadata ──────────────────────────────────────
        GenerateFreshProjectsResponse response = new GenerateFreshProjectsResponse();
        response.setStudentProfileId(profile.getId());
        response.setStudentName(user.getUsername());
        if (profile.getBranch() != null) response.setBranchName(profile.getBranch().getName());
        if (profile.getDomain() != null) response.setDomainName(profile.getDomain().getName());
        if (profile.getTechnology() != null) response.setTechnologyName(profile.getTechnology().getName());
        response.setRequestedCount(clampedCount);
        response.setGeneratedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // ── 4. Fetch assessment results (Input Group 4: actual quiz scores) ─
        List<AssessmentResult> assessmentResults =
                assessmentResultRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId());

        // ── 5. Fetch prior generated projects to prevent duplicates on repeated requests ─
        List<Project> priorProjects = projectRepository.findByStudentProfileId(profile.getId());

        // ── 6. Check Gemini configuration ───────────────────────────────────
        if (!isGeminiConfigured()) {
            if (isAiExplicitlyDisabled()) {
                log.info("AI generation skipped: AI_PROVIDER=none.");
                response.setMessage("AI generation unavailable: provider not configured (AI_PROVIDER is set to 'none'). " +
                        "Set AI_PROVIDER=gemini and configure GEMINI_API_KEY to enable fresh AI project generation.");
            } else {
                log.warn("Gemini API key not configured; generate-fresh requires GEMINI_API_KEY environment variable.");
                response.setMessage("AI generation unavailable: provider not configured (GEMINI_API_KEY is not set). " +
                        "Please set the GEMINI_API_KEY environment variable and AI_PROVIDER=gemini to enable fresh project generation.");
            }
            response.setErrorCategory("NOT_CONFIGURED");
            response.setRetryable(false);
            response.setGeminiContributed(false);
            response.setGeneratedCount(0);
            response.setSavedCount(0);
            response.setRecommendations(Collections.emptyList());
            return response;
        }

        // ── 7. Call Gemini API ──────────────────────────────────────────────
        List<Map<String, Object>> rawIdeas;
        try {
            String prompt = buildPrompt(profile, assessmentResults, priorProjects, clampedCount);
            String geminiJson = callGeminiApi(prompt);
            rawIdeas = parseGeminiOutput(geminiJson);
        } catch (GeminiQuotaException e) {
            log.warn("Gemini 429 quota exceeded for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "QUOTA_EXCEEDED", true,
                    "AI provider quota or rate limit exceeded. Your inputs are saved. Try again in a minute.",
                    e.getMessage());
        } catch (GeminiBusyException e) {
            log.warn("Gemini service busy (5xx) for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "PROVIDER_BUSY", true,
                    "The AI provider is busy. Your inputs are saved. Try again in a minute.",
                    e.getMessage());
        } catch (GeminiAuthException e) {
            log.error("Gemini authentication/permission failure for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "AUTH_ERROR", false,
                    "AI provider authentication or permission failed. Check server API key configuration.",
                    e.getMessage());
        } catch (GeminiBadRequestException e) {
            log.error("Gemini invalid request/model for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "INVALID_REQUEST", false,
                    "The AI provider rejected the request or configured model (" + getResolvedModel() + ").",
                    e.getMessage());
        } catch (GeminiBlockedException e) {
            log.warn("Gemini response blocked for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "BLOCKED", false,
                    "The AI provider blocked the generation output due to safety filters. Try adjusting your profile or count.",
                    e.getMessage());
        } catch (GeminiNetworkException e) {
            log.warn("Gemini network error for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "NETWORK_ERROR", true,
                    "Unable to reach the AI provider due to a transient network error. Your inputs are saved. Try again shortly.",
                    e.getMessage());
        } catch (GeminiTimeoutException e) {
            log.warn("Gemini request timed out for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "TIMEOUT", true,
                    "Gemini AI service did not respond within the timeout window (" + timeoutSeconds + "s). Your inputs are saved. Please try again.",
                    e.getMessage());
        } catch (GeminiProviderException e) {
            log.error("Gemini provider error for student '{}': {}", user.getUsername(), e.getMessage());
            return failedGenerationResponse(response, "PROVIDER_ERROR", true,
                    "Gemini AI provider returned an error. Please try again later.",
                    e.getMessage());
        }

        if (rawIdeas == null || rawIdeas.isEmpty()) {
            log.warn("Gemini API returned zero valid project ideas for student '{}'", user.getUsername());
            return failedGenerationResponse(response, "PARSE_ERROR", true,
                    "Gemini AI returned a response, but no project ideas passed validation. Please try again.",
                    "No valid structured project objects found in AI response.");
        }

        response.setGeminiContributed(true);
        response.setGeneratedCount(rawIdeas.size());

        // ── 8. Validate with quality gate, de-duplicate, and persist ───────
        List<GenerateFreshProjectsResponse.RejectedIdeaDto> rejectedIdeas = new ArrayList<>();
        List<Project> savedProjects = persistValidatedIdeas(rawIdeas, profile, rejectedIdeas);
        response.setSavedCount(savedProjects.size());
        response.setRejectedCount(rejectedIdeas.size());
        response.setRejectedIdeas(rejectedIdeas);

        // ── 9. Score with the existing recommendation engine (unmodified) ───
        List<ProjectRecommendationResponse> scoredResponses = new ArrayList<>();
        Map<Long, AssessmentResult> latestSkillAssessments = buildLatestSkillAssessments(assessmentResults);
        Map<Long, StudentSkill> declaredSkills = buildDeclaredSkillsMap(profile);

        for (Project saved : savedProjects) {
            ProjectRecommendationResponse scored = recommendationEngineService.scoreProject(
                    saved, profile, latestSkillAssessments, declaredSkills);
            if (scored != null) {
                scored.setIsGeneratedIdea(true);
                scored.setIsFreshAlternative(true);
                scoredResponses.add(scored);
            } else {
                // Below threshold: include with transparent minimal response so student
                // can inspect generated idea without inflating score
                scoredResponses.add(buildMinimalResponse(saved));
            }
        }

        // Rank by match score descending (ties broken by quality score descending)
        scoredResponses.sort((a, b) -> {
            int cmp = Double.compare(b.getMatchScore(), a.getMatchScore());
            if (cmp != 0) return cmp;
            return Double.compare(
                    b.getQualityScore() != null ? b.getQualityScore() : 0.0,
                    a.getQualityScore() != null ? a.getQualityScore() : 0.0
            );
        });

        int rank = 1;
        for (ProjectRecommendationResponse r : scoredResponses) {
            r.setRankOrder(rank++);
        }

        response.setRecommendations(scoredResponses);

        // ── 10. Record in recommendation history ─────────────────────────────
        if (historyRepository != null) {
            for (ProjectRecommendationResponse scored : scoredResponses) {
                Project savedProj = savedProjects.stream()
                        .filter(p -> p.getId() != null && p.getId().equals(scored.getProjectId()))
                        .findFirst().orElse(null);
                if (savedProj != null) {
                    try {
                        historyRepository.save(new StudentRecommendationHistory(
                                profile, savedProj, scored.getMatchScore(), scored.getRankOrder()));
                    } catch (Exception e) {
                        log.warn("Failed to record recommendation history for project {}: {}", savedProj.getId(), e.getMessage());
                    }
                }
            }
        }

        // ── 11. Update active student recommendations ────────────────────────
        if (recommendationRepository != null && !scoredResponses.isEmpty()) {
            try {
                recommendationRepository.deleteByStudentProfileId(profile.getId());
                for (ProjectRecommendationResponse scored : scoredResponses) {
                    Project p = savedProjects.stream()
                            .filter(proj -> proj.getId() != null && proj.getId().equals(scored.getProjectId()))
                            .findFirst().orElse(null);
                    if (p != null) {
                        StudentProjectRecommendation spr = new StudentProjectRecommendation();
                        spr.setStudentProfile(profile);
                        spr.setProject(p);
                        spr.setMatchScore(scored.getMatchScore());
                        spr.setRankOrder(scored.getRankOrder());
                        ScoreBreakdownDto sb = scored.getScoreBreakdown();
                        if (sb != null) {
                            spr.setDomainFitScore(sb.getDomainFitScore());
                            spr.setTechFitScore(sb.getTechFitScore());
                            spr.setSkillFitScore(sb.getSkillFitScore());
                            spr.setProficiencyScore(sb.getProficiencyScore());
                            spr.setExperienceFitScore(sb.getExperienceFitScore());
                            spr.setTeamFitScore(sb.getTeamFitScore());
                            spr.setTimeFitScore(sb.getTimeFitScore());
                            spr.setPenaltyScore(sb.getPenaltyScore());
                        }
                        spr.setScoreExplanation(scored.getScoreExplanation());
                        if (scored.getRecommendationReasons() != null) {
                            spr.setRecommendationReasons(String.join("\n", scored.getRecommendationReasons()));
                        }
                        if (scored.getIdentifiedGaps() != null) {
                            spr.setIdentifiedGaps(String.join("\n", scored.getIdentifiedGaps()));
                        }
                        recommendationRepository.save(spr);
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to update active student recommendations: {}", e.getMessage());
            }
        }

        // ── 12. Assemble honest status message ───────────────────────────────
        if (savedProjects.isEmpty() && !rejectedIdeas.isEmpty()) {
            boolean gateUnavailable = rejectedIdeas.stream().allMatch(r ->
                    r.getReasons().stream().anyMatch(reason -> reason != null && reason.toLowerCase().contains("unavailable")));
            response.setErrorCategory("QUALITY_REJECTED");
            response.setRetryable(true);
            if (gateUnavailable) {
                response.setMessage("Quality gate service is unavailable; generated ideas were not approved or saved.");
            } else {
                response.setMessage(String.format(
                        "Quality gate rejected %d generated idea%s (%d evaluated). Review the gate reasons below.",
                        rejectedIdeas.size(), rejectedIdeas.size() == 1 ? "" : "s", rawIdeas.size()));
            }
            response.setErrorDetail(rejectedIdeas.stream()
                    .map(r -> r.getTitle() + ": " + String.join("; ", r.getReasons()))
                    .collect(Collectors.joining(" | ")));
        } else if (savedProjects.isEmpty()) {
            response.setErrorCategory("DUPLICATE_TITLES");
            response.setRetryable(true);
            response.setMessage(String.format(
                    "Gemini returned %d idea%s, but all had duplicate titles matching existing projects. Please try generating again.",
                    rawIdeas.size(), rawIdeas.size() == 1 ? "" : "s"));
        } else if (!rejectedIdeas.isEmpty()) {
            response.setMessage(String.format(
                    "Generated %d project ideas: %d passed quality gate and saved, %d rejected by quality gate.",
                    rawIdeas.size(), savedProjects.size(), rejectedIdeas.size()));
            response.setErrorDetail(rejectedIdeas.stream()
                    .map(r -> r.getTitle() + ": " + String.join("; ", r.getReasons()))
                    .collect(Collectors.joining(" | ")));
        } else if (savedProjects.size() < clampedCount) {
            response.setMessage(String.format(
                    "Generated %d project ideas (%d new project%s saved, %d duplicate title%s skipped), scored by your academic profile.",
                    rawIdeas.size(), savedProjects.size(), savedProjects.size() == 1 ? "" : "s",
                    rawIdeas.size() - savedProjects.size(), (rawIdeas.size() - savedProjects.size()) == 1 ? "" : "s"));
        } else {
            response.setMessage(String.format(
                    "Successfully generated %d fresh industry-level project idea%s passing quality checks, scored by your academic profile.",
                    savedProjects.size(), savedProjects.size() == 1 ? "" : "s"));
        }

        return response;
    }

    /**
     * Retrieve the saved recommendation history for a student in descending chronological order.
     */
    @Transactional(readOnly = true)
    public List<RecommendationHistoryDto> getGenerationHistoryForUser(String usernameOrEmail) {
        User user = userRepository.findByEmail(usernameOrEmail)
                .or(() -> userRepository.findByUsername(usernameOrEmail))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + usernameOrEmail));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Student profile not found."));

        if (historyRepository == null) {
            return Collections.emptyList();
        }

        List<StudentRecommendationHistory> historyRecords =
                historyRepository.findByStudentProfileIdOrderByRecommendedAtDesc(profile.getId());

        List<RecommendationHistoryDto> dtos = new ArrayList<>();
        for (StudentRecommendationHistory h : historyRecords) {
            Project p = h.getProject();
            if (p != null) {
                String domainName = p.getDomain() != null ? p.getDomain().getName() : null;
                boolean isGen = (p.getIsCatalog() != null && !p.getIsCatalog());
                dtos.add(new RecommendationHistoryDto(
                        h.getId(),
                        p.getId(),
                        p.getTitle(),
                        h.getMatchScore(),
                        h.getRankOrder(),
                        h.getRecommendedAt(),
                        p.getComplexityLevel(),
                        domainName,
                        p.getProblemStatement(),
                        p.getIndustryValue(),
                        isGen
                ));
            }
        }
        return dtos;
    }

    // ─── Prompt Builder ───────────────────────────────────────────────────────

    /**
     * Constructs the Gemini prompt using all four student input groups and previously generated projects:
     * 1. Engineering branch and academic level
     * 2. Primary technology stack
     * 3. Declared skills and proficiency levels
     * 4. Actual assessment quiz results in original chronological order
     * 5. Prior project ideas to prevent duplicate titles/topics
     */
    private String buildPrompt(StudentProfile profile,
                                List<AssessmentResult> assessmentResults,
                                List<Project> priorProjects,
                                int count) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an expert academic project advisor and industry engineering architect. ");
        sb.append("Generate exactly ").append(count)
          .append(" innovative, industry-level project idea").append(count > 1 ? "s" : "");
        sb.append(" for an engineering student with the following comprehensive academic profile. ");
        sb.append("Each project must solve a real-world problem, avoid generic CRUD/tutorial applications, ");
        sb.append("and be suitable for an engineering capstone project.\n\n");

        // Input Group 1: Engineering Branch and Academic Level
        sb.append("=== INPUT GROUP 1: ENGINEERING BRANCH & ACADEMIC LEVEL ===\n");
        if (profile.getBranch() != null) {
            sb.append("Engineering Branch: ").append(profile.getBranch().getName()).append("\n");
        }
        if (profile.getAcademicLevel() != null) {
            sb.append("Academic Level: ").append(profile.getAcademicLevel()).append("\n");
        }
        if (profile.getDomain() != null) {
            sb.append("Preferred Domain: ").append(profile.getDomain().getName()).append("\n");
        }

        // Input Group 2: Technologies
        sb.append("\n=== INPUT GROUP 2: PRIMARY TECHNOLOGY / STACK ===\n");
        if (profile.getTechnology() != null) {
            sb.append("Primary Technology Stack: ").append(profile.getTechnology().getName()).append("\n");
        } else {
            sb.append("Primary Technology: General Engineering Stack\n");
        }

        // Input Group 3: Declared Skills and Proficiency Levels
        sb.append("\n=== INPUT GROUP 3: DECLARED SKILLS & PROFICIENCY ===\n");
        if (profile.getStudentSkills() != null && !profile.getStudentSkills().isEmpty()) {
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getSkill() != null) {
                    sb.append("  - ").append(ss.getSkill().getName());
                    if (ss.getProficiencyLevel() != null) {
                        sb.append(" (Level: ").append(ss.getProficiencyLevel().name()).append(")");
                    }
                    if (ss.getYearsOfExperience() != null && ss.getYearsOfExperience() > 0) {
                        sb.append(", ").append(ss.getYearsOfExperience()).append(" yr(s) experience");
                    }
                    sb.append("\n");
                }
            }
        } else {
            sb.append("  (No declared skills in profile)\n");
        }

        // Input Group 4: Actual Assessment / Quiz Results in Original Chronological Order
        sb.append("\n=== INPUT GROUP 4: ACTUAL ASSESSMENT QUIZ RESULTS ===\n");
        sb.append("(Preserved in exact chronological order — reflect these real strengths and skill gaps):\n");
        if (!assessmentResults.isEmpty()) {
            for (AssessmentResult ar : assessmentResults) {
                if (ar.getSkill() != null) {
                    sb.append("  - Skill: ").append(ar.getSkill().getName());
                    sb.append(" | Raw Score: ").append(ar.getScore());
                    sb.append(" | Percentage: ").append(String.format("%.1f", ar.getPercentage())).append("%");
                    if (ar.getLevel() != null) {
                        sb.append(" | Assessed Level: ").append(ar.getLevel().name());
                    }
                    sb.append("\n");
                }
            }
        } else {
            sb.append("  (No formal quiz assessments completed yet)\n");
        }

        if (profile.getInterests() != null && !profile.getInterests().isBlank()) {
            sb.append("\nStudent Interests: ").append(profile.getInterests()).append("\n");
        }
        if (profile.getTeamSize() != null) {
            sb.append("Team Size: ").append(profile.getTeamSize()).append(" members\n");
        }
        if (profile.getAvailableTimeWeeks() != null) {
            sb.append("Available Timeline: ").append(profile.getAvailableTimeWeeks()).append(" weeks\n");
        }

        // Prior Ideas to Avoid Duplication
        if (priorProjects != null && !priorProjects.isEmpty()) {
            sb.append("\n=== PREVIOUSLY GENERATED / EXISTING PROJECTS (DO NOT REPEAT) ===\n");
            sb.append("The student has already received the following project ideas. ");
            sb.append("You MUST propose completely distinct, non-duplicate ideas that explore new problems and technologies:\n");
            for (Project prior : priorProjects) {
                if (prior.getTitle() != null && !prior.getTitle().isBlank()) {
                    sb.append("  - ").append(prior.getTitle().trim()).append("\n");
                }
            }
            sb.append("DO NOT repeat, clone, or create minor variations of any existing project titles listed above.\n");
        }

        sb.append("\n=== INSTRUCTIONS & JSON SCHEMA ===\n");
        sb.append("Generate EXACTLY ").append(count).append(" project idea").append(count > 1 ? "s" : "");
        sb.append(". Return ONLY a valid JSON array (no markdown code blocks, no preamble, no commentary). ");
        sb.append("Each JSON object MUST include these exact keys:\n");
        sb.append("[\n");
        sb.append("  {\n");
        sb.append("    \"title\": \"<innovative, specific real-world project title>\",\n");
        sb.append("    \"problemStatement\": \"<clear measurable real-world problem and pain point>\",\n");
        sb.append("    \"proposedSolution\": \"<technical architectural solution and methodology>\",\n");
        sb.append("    \"targetBranches\": [\"").append(profile.getBranch() != null ? profile.getBranch().getName() : "Computer Science and Engineering").append("\"],\n");
        sb.append("    \"technologies\": [\"").append(profile.getTechnology() != null ? profile.getTechnology().getName() : "Python").append("\"],\n");
        sb.append("    \"requiredSkills\": [\"<skill1>\", \"<skill2>\"],\n");
        sb.append("    \"optionalSkills\": [\"<optionalSkill>\"],\n");
        sb.append("    \"requirements\": [\"<requirement 1>\", \"<requirement 2>\", \"<requirement 3>\"],\n");
        sb.append("    \"targetStakeholders\": \"<specific real-world roles/users impacted>\",\n");
        sb.append("    \"testingValidation\": \"<concrete verification and benchmarking methodology>\",\n");
        sb.append("    \"mvpScope\": \"<concrete deliverables for MVP within timeline>\",\n");
        sb.append("    \"dataToolsHardware\": \"<datasets, APIs, hardware, or tools required>\",\n");
        sb.append("    \"evaluationMetrics\": \"<quantitative KPIs e.g. latency, accuracy, throughput>\",\n");
        sb.append("    \"risks\": \"<technical bottlenecks and risk mitigation strategies>\",\n");
        sb.append("    \"personalizationRationale\": \"<why this aligns with the student's assessed strengths and addresses their skill gaps>\",\n");
        sb.append("    \"complexityLevel\": \"INTERMEDIATE\",\n");
        sb.append("    \"estimatedWeeks\": ").append(profile.getAvailableTimeWeeks() != null ? profile.getAvailableTimeWeeks() : 12).append(",\n");
        sb.append("    \"minTeamSize\": ").append(profile.getTeamSize() != null ? Math.max(1, profile.getTeamSize() - 1) : 2).append(",\n");
        sb.append("    \"maxTeamSize\": ").append(profile.getTeamSize() != null ? profile.getTeamSize() + 1 : 4).append(",\n");
        sb.append("    \"industryValue\": \"<commercial or societal impact>\",\n");
        sb.append("    \"innovationDifferentiator\": \"<what makes this novel over standard student projects>\"\n");
        sb.append("  }\n");
        sb.append("]\n\n");
        sb.append("Strict Rules:\n");
        sb.append("1. Zero generic CRUD clones (no simple bookstore, hospital record, or student portal CRUDs).\n");
        sb.append("2. In 'technologies', include the student's primary stack where appropriate.\n");
        sb.append("3. In 'requiredSkills', use standard skills from the student's branch and declared/assessed skills so they can be assessed by the scoring engine.\n");
        sb.append("4. All projects must have distinct, creative titles.\n");
        sb.append("5. Output ONLY the raw JSON array starting with '[' and ending with ']'.\n");

        return sb.toString();
    }

    // ─── Gemini HTTP Client ───────────────────────────────────────────────────

    /**
     * Calls the Gemini REST API using Java's built-in HttpClient with bounded retries for transient failures.
     * The API key is sent exclusively in the {@code x-goog-api-key} header.
     * The URL and log entries NEVER contain API credentials.
     */
    private GenerateFreshProjectsResponse failedGenerationResponse(
            GenerateFreshProjectsResponse response,
            String errorCategory,
            boolean retryable,
            String message,
            String errorDetail) {
        response.setErrorCategory(errorCategory);
        response.setRetryable(retryable);
        response.setMessage(message);
        response.setErrorDetail(sanitize(errorDetail, getResolvedApiKey()));
        response.setGeminiContributed(false);
        response.setGeneratedCount(0);
        response.setSavedCount(0);
        response.setRecommendations(Collections.emptyList());
        return response;
    }

    private String buildEndpointUrl(String modelName) {
        String base = (geminiBaseUrl != null && !geminiBaseUrl.isBlank())
                ? geminiBaseUrl.trim().replaceAll("/+$", "")
                : "https://generativelanguage.googleapis.com/v1beta";
        return String.format("%s/models/%s:generateContent", base, modelName);
    }

    private long computeRetryDelayMillis(int attempt, String retryAfterHeader) {
        long base = Math.max(0L, retryBaseDelayMs);
        if (base == 0L) {
            return 0L;
        }
        if (retryAfterHeader != null && !retryAfterHeader.isBlank()) {
            try {
                long seconds = Long.parseLong(retryAfterHeader.trim());
                if (seconds > 0) {
                    return base < 100L ? Math.min(seconds * 10L, 200L) : Math.min(seconds * 1000L, 10_000L);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        long exp = base * (1L << Math.min(attempt - 1, 5));
        long jitterBound = Math.max(1L, base / 2);
        long jitter = java.util.concurrent.ThreadLocalRandom.current().nextLong(jitterBound + 1);
        return Math.min(exp + jitter, 15_000L);
    }

    private String callGeminiWithModel(String modelName, String requestBody, String apiKey) {
        String url = buildEndpointUrl(modelName);
        int attempts = Math.max(1, maxRetryAttempts);
        int timeoutSec = Math.max(1, timeoutSeconds);
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSec))
                .build();

        Exception lastException = null;

        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .header("x-goog-api-key", apiKey)
                        .timeout(Duration.ofSeconds(timeoutSec))
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                        .build();

                HttpResponse<String> httpResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
                int statusCode = httpResponse.statusCode();
                String responseBody = httpResponse.body() != null ? httpResponse.body() : "";

                // Non-retryable client/configuration errors: fail immediately without retrying
                if (statusCode == 401 || statusCode == 403) {
                    String errorMsg = sanitize(extractErrorMessage(responseBody, "HTTP " + statusCode), apiKey);
                    log.error("Gemini authentication/permission error (HTTP {}). Model: '{}'. Safe detail: {}", statusCode, modelName, errorMsg);
                    throw new GeminiAuthException(String.format("Gemini API authentication failed (HTTP %d): %s", statusCode, errorMsg));
                }

                if (statusCode == 400 || statusCode == 404) {
                    String errorMsg = sanitize(extractErrorMessage(responseBody, "HTTP " + statusCode), apiKey);
                    log.error("Gemini invalid request/model (HTTP {}). Model: '{}'. Safe detail: {}", statusCode, modelName, errorMsg);
                    throw new GeminiBadRequestException(String.format("Gemini API returned HTTP %d: %s", statusCode, errorMsg));
                }

                // Retryable rate-limit or transient server availability errors
                if (statusCode == 429) {
                    String errorMsg = sanitize(extractErrorMessage(responseBody, "Gemini API rate limit or quota exceeded"), apiKey);
                    if (attempt < attempts) {
                        String retryAfter = httpResponse.headers().firstValue("Retry-After").orElse(null);
                        long delay = computeRetryDelayMillis(attempt, retryAfter);
                        log.warn("Gemini returned HTTP 429 on attempt {}/{} for model '{}'. Backing off {}ms...", attempt, attempts, modelName, delay);
                        if (delay > 0) Thread.sleep(delay);
                        continue;
                    }
                    log.warn("Gemini API quota exceeded (HTTP 429) after {} attempts. Model: '{}'. Safe detail: {}", attempts, modelName, errorMsg);
                    throw new GeminiQuotaException("Gemini API quota exceeded (HTTP 429): " + errorMsg);
                }

                if (statusCode == 500 || statusCode == 502 || statusCode == 503 || statusCode == 504) {
                    String errorMsg = sanitize(extractErrorMessage(responseBody, "Service unavailable"), apiKey);
                    if (attempt < attempts) {
                        String retryAfter = httpResponse.headers().firstValue("Retry-After").orElse(null);
                        long delay = computeRetryDelayMillis(attempt, retryAfter);
                        log.warn("Gemini returned transient HTTP {} on attempt {}/{} for model '{}'. Backing off {}ms...", statusCode, attempt, attempts, modelName, delay);
                        if (delay > 0) Thread.sleep(delay);
                        continue;
                    }
                    log.error("Gemini service unavailable (HTTP {}) after {} attempts. Model: '{}'. Safe detail: {}", statusCode, attempts, modelName, errorMsg);
                    throw new GeminiBusyException(String.format("Gemini API returned HTTP %d: %s", statusCode, errorMsg));
                }

                if (statusCode < 200 || statusCode >= 300) {
                    String errorMsg = sanitize(extractErrorMessage(responseBody, "HTTP " + statusCode), apiKey);
                    log.error("Gemini API call failed. Status: {}, Model: '{}', Safe detail: {}", statusCode, modelName, errorMsg);
                    throw new GeminiProviderException(String.format("Gemini API returned HTTP %d: %s", statusCode, errorMsg));
                }

                if (responseBody.isBlank()) {
                    throw new GeminiProviderException("Gemini API returned an empty response body (HTTP 200).");
                }

                return responseBody;

            } catch (GeminiQuotaException | GeminiProviderException e) {
                throw e;
            } catch (java.net.http.HttpConnectTimeoutException e) {
                lastException = e;
                if (attempt < attempts) {
                    long delay = computeRetryDelayMillis(attempt, null);
                    log.warn("Gemini connect timeout on attempt {}/{} ({}). Retrying in {}ms...", attempt, attempts, modelName, delay);
                    try { if (delay > 0) Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); throw new GeminiTimeoutException("Gemini API request was interrupted"); }
                    continue;
                }
                throw new GeminiNetworkException("Gemini API connection timed out: " + sanitize(e.getMessage(), apiKey));
            } catch (java.net.http.HttpTimeoutException e) {
                log.warn("Gemini request timed out after {}s for model '{}'", timeoutSec, modelName);
                throw new GeminiTimeoutException("Gemini API timed out after " + timeoutSec + "s");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new GeminiTimeoutException("Gemini API request was interrupted");
            } catch (Exception e) {
                lastException = e;
                if (attempt < attempts) {
                    long delay = computeRetryDelayMillis(attempt, null);
                    log.warn("Gemini request failed on attempt {}/{} ({}). Retrying in {}ms...", attempt, attempts, e.getClass().getSimpleName(), delay);
                    try { if (delay > 0) Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); throw new GeminiTimeoutException("Gemini API request was interrupted"); }
                    continue;
                }
                String safeMsg = sanitize(e.getMessage(), apiKey);
                log.error("Gemini API connection error: {}", safeMsg);
                throw new GeminiNetworkException("Gemini API connection error: " + safeMsg);
            }
        }

        throw new GeminiNetworkException("Gemini API call failed after retries: " + sanitize(lastException != null ? lastException.getMessage() : "unknown", apiKey));
    }

    String callGeminiApi(String prompt) {
        String apiKey = getResolvedApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new GeminiProviderException("Gemini API key is not configured (GEMINI_API_KEY).");
        }

        String primaryModel = getResolvedModel();
        String requestBody;
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("contents", List.of(
                    Map.of("parts", List.of(Map.of("text", prompt)))
            ));
            payload.put("generationConfig", Map.of(
                    "temperature", 0.7,
                    "maxOutputTokens", 8192,
                    "topP", 0.95
            ));
            requestBody = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new GeminiProviderException("Failed to serialize Gemini request payload: " + e.getMessage());
        }

        try {
            return callGeminiWithModel(primaryModel, requestBody, apiKey);
        } catch (GeminiBusyException primaryBusy) {
            // Optional explicit fallback model: never used unless non-blank and explicitly configured
            if (fallbackGeminiModel != null && !fallbackGeminiModel.isBlank()
                    && !fallbackGeminiModel.trim().equalsIgnoreCase(primaryModel)) {
                log.warn("Primary model '{}' unavailable; invoking explicitly configured fallback model '{}'.",
                        primaryModel, fallbackGeminiModel.trim());
                return callGeminiWithModel(fallbackGeminiModel.trim(), requestBody, apiKey);
            }
            throw primaryBusy;
        }
    }

    // ─── Response Parser and Validator ───────────────────────────────────────

    private static final Set<String> BLOCKED_FINISH_REASONS = Set.of(
            "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII"
    );

    /**
     * Parses the Gemini HTTP response body, inspecting candidates, safety blocks, and finish reasons,
     * and extracts the validated JSON array of project ideas.
     */
    private List<Map<String, Object>> parseGeminiOutput(String geminiResponseBody) {
        try {
            JsonNode root = objectMapper.readTree(geminiResponseBody);

            // 1. Check prompt feedback / safety blocks
            JsonNode promptFeedback = root.path("promptFeedback");
            if (!promptFeedback.isMissingNode() && promptFeedback.has("blockReason")) {
                String blockReason = promptFeedback.path("blockReason").asText();
                log.warn("Gemini prompt was blocked by safety filters: {}", blockReason);
                throw new GeminiBlockedException("Gemini prompt was blocked by safety filters: " + blockReason);
            }

            // 2. Extract candidates
            JsonNode candidatesNode = root.path("candidates");
            if (!candidatesNode.isArray() || candidatesNode.isEmpty()) {
                log.warn("Gemini response contains no candidates.");
                return Collections.emptyList();
            }

            JsonNode candidate = candidatesNode.get(0);
            String finishReason = candidate.path("finishReason").asText("UNKNOWN");
            if (BLOCKED_FINISH_REASONS.contains(finishReason.toUpperCase(Locale.ROOT))) {
                log.warn("Gemini candidate blocked with finishReason: {}", finishReason);
                throw new GeminiBlockedException("Gemini response blocked (finishReason: " + finishReason + ")");
            }

            // 3. Extract text from all content parts (ignoring thoughts)
            StringBuilder fullText = new StringBuilder();
            JsonNode partsNode = candidate.path("content").path("parts");
            if (partsNode.isArray()) {
                for (JsonNode part : partsNode) {
                    if (!part.path("thought").asBoolean(false) && part.has("text")) {
                        fullText.append(part.path("text").asText());
                    }
                }
            }

            if (fullText.isEmpty()) {
                log.warn("Gemini response candidate has no text part. Finish reason: {}", finishReason);
                return Collections.emptyList();
            }

            // 4. Robust JSON extraction
            String rawJson = extractJsonArray(fullText.toString());
            JsonNode arrayNode = objectMapper.readTree(rawJson);

            if (!arrayNode.isArray()) {
                log.warn("Gemini output was not a JSON array. Extracted text snippet: {}",
                        rawJson.substring(0, Math.min(200, rawJson.length())));
                return Collections.emptyList();
            }

            TypeReference<Map<String, Object>> mapType = new TypeReference<>() {};
            List<Map<String, Object>> result = new ArrayList<>();
            for (JsonNode item : arrayNode) {
                if (isValidProjectNode(item)) {
                    result.add(objectMapper.convertValue(item, mapType));
                } else {
                    log.warn("Skipping Gemini idea — missing required fields (title, problemStatement, or proposedSolution). Title: '{}'",
                            item.path("title").asText("(no title)"));
                }
            }
            return result;

        } catch (GeminiProviderException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Robustly extracts a JSON array substring from text, handling markdown fences
     * (````json ... ````) and conversational introductions/trailers.
     */
    private String extractJsonArray(String text) {
        if (text == null) return "";
        String trimmed = text.trim();

        // 1. Strip markdown fences if present
        int codeFenceStart = trimmed.indexOf("```");
        if (codeFenceStart >= 0) {
            int afterFence = trimmed.indexOf('\n', codeFenceStart);
            if (afterFence >= 0) {
                int codeFenceEnd = trimmed.lastIndexOf("```");
                if (codeFenceEnd > afterFence) {
                    trimmed = trimmed.substring(afterFence + 1, codeFenceEnd).trim();
                }
            }
        }

        // 2. Locate outermost JSON array brackets
        int firstBracket = trimmed.indexOf('[');
        int lastBracket = trimmed.lastIndexOf(']');
        if (firstBracket >= 0 && lastBracket > firstBracket) {
            return trimmed.substring(firstBracket, lastBracket + 1).trim();
        }

        return trimmed;
    }

    /**
     * Validates that the three essential fields for a {@link Project} are present and non-blank.
     */
    private boolean isValidProjectNode(JsonNode node) {
        String title = node.path("title").asText("").trim();
        String problem = node.path("problemStatement").asText("").trim();
        String solution = node.path("proposedSolution").asText("").trim();
        return !title.isEmpty() && !problem.isEmpty() && !solution.isEmpty();
    }

    // ─── Persistence ──────────────────────────────────────────────────────────

    /**
     * Maps validated Gemini ideas to {@link Project} entities, resolves and links
     * technologies and skills, and saves them within the current {@code @Transactional} boundary.
     * Duplicate titles (case-insensitive and intra-batch) are safely skipped. Catalog projects are untouched.
     */
    private List<Project> persistValidatedIdeas(
            List<Map<String, Object>> ideas,
            StudentProfile profile,
            List<GenerateFreshProjectsResponse.RejectedIdeaDto> rejectedOut) {
        List<Project> saved = new ArrayList<>();
        Set<String> seenTitlesInBatch = new HashSet<>();

        for (Map<String, Object> idea : ideas) {
            String title = getString(idea, "title");
            if (title == null || title.isBlank()) continue;
            String trimmedTitle = title.trim();
            String lowerTitle = trimmedTitle.toLowerCase();

            // Intra-batch duplicate check
            if (!seenTitlesInBatch.add(lowerTitle)) {
                log.info("Skipping intra-batch duplicate project title: '{}'", trimmedTitle);
                continue;
            }

            // Case-insensitive duplicate check before inserting
            if (projectRepository.existsByTitleIgnoreCase(trimmedTitle)) {
                log.info("Skipping duplicate project title (case-insensitive match): '{}'", trimmedTitle);
                continue;
            }

            try {
                Project project = new Project();
                project.setTitle(trimmedTitle);
                project.setIsCatalog(false);           // Generated idea, not pre-seeded catalog
                project.setStudentProfile(profile);
                project.setQualityApproved(false);
                project.setQualityScore(null);

                // Map Gemini JSON fields to Project entity fields
                project.setProblemStatement(getString(idea, "problemStatement"));
                project.setProposedSolution(getString(idea, "proposedSolution"));
                project.setDescription(buildDescription(idea));
                project.setIndustryValue(getString(idea, "industryValue"));
                project.setInnovationDifferentiator(getString(idea, "innovationDifferentiator"));
                project.setExpectedOutcomeKpis(getString(idea, "evaluationMetrics"));
                project.setTargetStakeholders(getString(idea, "targetStakeholders"));
                project.setTestingValidation(getString(idea, "testingValidation"));
                project.setDataRequirements(getString(idea, "dataToolsHardware"));
                project.setConstraintsDependencies(getString(idea, "risks"));
                List<String> ideaRequirements = getStringList(idea, "requirements");
                String mvpScope = getString(idea, "mvpScope");
                project.setFunctionalRequirements(
                        !ideaRequirements.isEmpty() ? String.join("; ", ideaRequirements) : mvpScope
                );
                project.setDeploymentAcademicDepth(getString(idea, "personalizationRationale"));

                String complexity = getString(idea, "complexityLevel");
                project.setComplexityLevel(
                        (complexity != null && !complexity.isBlank()) ? complexity.toUpperCase() : "INTERMEDIATE");
                project.setAcademicLevelSuitability("UG_AND_PG");
                project.setMinTeamSize(getInt(idea, "minTeamSize", 2));
                project.setMaxTeamSize(getInt(idea, "maxTeamSize", 4));
                project.setEstimatedWeeks(getInt(idea, "estimatedWeeks", 12));

                // Assign student's domain so both quality gate and scoring inspect real domain
                if (profile.getDomain() != null) {
                    project.setDomain(profile.getDomain());
                }

                // Resolve target branches from DB; fall back to student's branch
                List<String> branchNames = getStringList(idea, "targetBranches");
                project.setTargetBranches(resolveBranches(branchNames, profile));

                // Evaluate with existing ProjectQualityGateService BEFORE saving or showing
                if (projectQualityGateService == null) {
                    rejectedOut.add(new GenerateFreshProjectsResponse.RejectedIdeaDto(
                            trimmedTitle, 0.0, "Quality gate unavailable",
                            List.of("Quality gate service is unavailable; generated project was not saved.")));
                    log.warn("Quality gate unavailable; skipping saving generated idea '{}'", trimmedTitle);
                    continue;
                }

                ProjectQualityGateService.QualityGateResult gateResult;
                try {
                    gateResult = projectQualityGateService.evaluate(project);
                } catch (Exception gateEx) {
                    rejectedOut.add(new GenerateFreshProjectsResponse.RejectedIdeaDto(
                            trimmedTitle, 0.0, "Quality gate evaluation failed",
                            List.of("Quality gate evaluation failed or is unavailable (" + gateEx.getMessage() + "); generated project was not saved.")));
                    log.warn("Quality gate threw for '{}': {}", trimmedTitle, gateEx.getMessage());
                    continue;
                }

                if (gateResult == null) {
                    rejectedOut.add(new GenerateFreshProjectsResponse.RejectedIdeaDto(
                            trimmedTitle, 0.0, "Quality gate returned no result",
                            List.of("Quality gate returned no result; generated project was not saved.")));
                    continue;
                }

                if (!gateResult.isPassed()) {
                    List<String> reasons = (gateResult.getFlags() != null && !gateResult.getFlags().isEmpty())
                            ? gateResult.getFlags()
                            : List.of(gateResult.getEvaluationSummary() != null
                                    ? gateResult.getEvaluationSummary()
                                    : "Did not meet minimum quality threshold.");
                    rejectedOut.add(new GenerateFreshProjectsResponse.RejectedIdeaDto(
                            trimmedTitle,
                            gateResult.getQualityScore(),
                            gateResult.getEvaluationSummary(),
                            reasons));
                    log.info("Quality gate rejected generated idea '{}' (score={}): {}",
                            trimmedTitle, gateResult.getQualityScore(), reasons);
                    continue;
                }

                project.setQualityApproved(true);
                project.setQualityScore(gateResult.getQualityScore());
                project.setQualityEvaluation(gateResult.getEvaluationSummary());

                // Initial save to establish project ID
                Project initialSaved = projectRepository.save(project);

                // Resolve and link technologies
                List<String> techNames = getStringList(idea, "technologies");
                initialSaved.setProjectTechnologies(resolveTechnologies(techNames, initialSaved, profile));

                // Resolve and link required skills
                List<String> skillNames = getStringList(idea, "requiredSkills");
                initialSaved.setRequiredSkills(resolveSkills(skillNames, profile));

                Project finalSaved = projectRepository.save(initialSaved);
                persistGeneratedRequirements(finalSaved, profile, idea);
                saved.add(finalSaved);
                log.info("Saved Gemini-generated project: '{}' (id={})", finalSaved.getTitle(), finalSaved.getId());

                if (mlDatasetService != null) {
                    try {
                        mlDatasetService.recordDatasetSnapshot(
                                profile,
                                finalSaved,
                                null, // Do not assume unobserved hours; keep null until student explicitly registers
                                profile.getTeamSize(),
                                null,
                                null,
                                null,
                                "AI_GENERATION"
                        );
                    } catch (Exception mlEx) {
                        log.warn("Non-blocking ML dataset collection error for project '{}': {}", finalSaved.getTitle(), mlEx.getMessage());
                    }
                }

            } catch (org.springframework.dao.DataIntegrityViolationException dive) {
                log.warn("Skipped duplicate or conflicting project '{}' during save: {}", getString(idea, "title"), dive.getMostSpecificCause().getMessage());
            } catch (Exception e) {
                log.error("Failed to persist Gemini project '{}': {}", getString(idea, "title"), e.getMessage());
            }
        }

        return saved;
    }

    private String buildDescription(Map<String, Object> idea) {
        StringBuilder desc = new StringBuilder();
        String mvp = getString(idea, "mvpScope");
        String personalization = getString(idea, "personalizationRationale");
        if (mvp != null && !mvp.isBlank()) {
            desc.append("MVP Scope: ").append(mvp).append("\n\n");
        }
        if (personalization != null && !personalization.isBlank()) {
            desc.append("Personalization Rationale: ").append(personalization);
        }
        String result = desc.toString().trim();
        return result.isBlank() ? null : result;
    }

    private List<EngineeringBranch> resolveBranches(List<String> names, StudentProfile profile) {
        List<EngineeringBranch> result = new ArrayList<>();
        List<EngineeringBranch> allBranches = branchRepository.findAll();
        if (names != null) {
            for (String name : names) {
                if (name == null || name.isBlank()) continue;
                String trimmed = name.trim();
                allBranches.stream()
                        .filter(b -> b.getName().equalsIgnoreCase(trimmed) ||
                                     b.getName().toLowerCase().contains(trimmed.toLowerCase()))
                        .findFirst()
                        .ifPresent(result::add);
            }
        }
        if (result.isEmpty() && profile.getBranch() != null) {
            result.add(profile.getBranch());
        }
        return result;
    }

    /**
     * Resolves technology names to existing DB entities and links them to the project.
     * If no match is found, links the student's primary technology.
     */
    private List<ProjectTechnology> resolveTechnologies(List<String> names, Project project, StudentProfile profile) {
        List<ProjectTechnology> result = new ArrayList<>();
        List<Technology> allTechs = technologyRepository.findAll();
        Set<Long> addedTechIds = new HashSet<>();

        if (names != null) {
            for (String name : names) {
                if (name == null || name.isBlank()) continue;
                String trimmed = name.trim();
                Technology matched = allTechs.stream()
                        .filter(t -> t.getName().equalsIgnoreCase(trimmed))
                        .findFirst()
                        .orElse(null);
                if (matched == null) {
                    matched = allTechs.stream()
                            .filter(t -> trimmed.toLowerCase().contains(t.getName().toLowerCase()) ||
                                         t.getName().toLowerCase().contains(trimmed.toLowerCase()))
                            .findFirst()
                            .orElse(null);
                }
                if (matched != null && addedTechIds.add(matched.getId())) {
                    ProjectTechnology pt = new ProjectTechnology();
                    pt.setProject(project);
                    pt.setTechnology(matched);
                    result.add(pt);
                }
            }
        }

        // Fallback: If no technology matched, link student's primary technology
        if (result.isEmpty() && profile.getTechnology() != null && addedTechIds.add(profile.getTechnology().getId())) {
            ProjectTechnology pt = new ProjectTechnology();
            pt.setProject(project);
            pt.setTechnology(profile.getTechnology());
            result.add(pt);
        }

        return result;
    }

    private void persistGeneratedRequirements(Project project, StudentProfile profile, Map<String, Object> idea) {
        if (projectRequirementRepository == null || project == null || project.getId() == null) {
            return;
        }
        List<String> rawReqs = new ArrayList<>(getStringList(idea, "requirements"));
        if (rawReqs.isEmpty()) {
            String mvpScope = getString(idea, "mvpScope");
            if (mvpScope != null && !mvpScope.isBlank()) {
                for (String part : mvpScope.split("[;\\n.]+")) {
                    String clean = part.trim();
                    if (clean.length() >= 8) {
                        rawReqs.add(clean);
                    }
                }
            }
        }
        if (rawReqs.isEmpty()) {
            return;
        }

        int idx = 1;
        Set<String> seen = new HashSet<>();
        for (String reqText : rawReqs) {
            if (reqText == null) continue;
            String trimmed = reqText.trim();
            if (trimmed.length() < 4 || !seen.add(trimmed.toLowerCase())) continue;

            ProjectRequirement req = new ProjectRequirement();
            req.setProject(project);
            req.setStudentProfile(profile);
            req.setReqCode(String.format("REQ-GEN-%02d", idx++));
            req.setTitle(trimmed.length() > 200 ? trimmed.substring(0, 197) + "..." : trimmed);
            req.setRequirementText(trimmed);
            req.setCategory("FUNCTIONAL");
            ProjectRequirement savedReq = projectRequirementRepository.save(req);
            project.getRequirements().add(savedReq);
        }
    }

    /**
     * Resolves skill names to existing Skill entities in the database using exact,
     * alias, and boundary-safe matching (preventing short skills like 'C' or 'R' from
     * false-matching unrelated tokens like 'CSS' or 'React').
     */
    private List<Skill> resolveSkills(List<String> names, StudentProfile profile) {
        List<Skill> result = new ArrayList<>();
        List<Skill> allSkills = skillRepository.findAll();
        Set<Long> addedSkillIds = new HashSet<>();

        if (names != null) {
            for (String name : names) {
                if (name == null || name.isBlank()) continue;
                String trimmed = name.trim();
                Skill matched = matchSkillBestEffort(trimmed, allSkills);
                if (matched != null && addedSkillIds.add(matched.getId())) {
                    result.add(matched);
                }
            }
        }

        // Fallback: If no skills matched, link student's declared skills
        if (result.isEmpty() && profile.getStudentSkills() != null) {
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getSkill() != null && addedSkillIds.add(ss.getSkill().getId())) {
                    result.add(ss.getSkill());
                }
            }
        }

        return result;
    }

    private static final Map<String, String> SKILL_ALIASES = Map.ofEntries(
            Map.entry("js", "javascript"),
            Map.entry("ts", "typescript"),
            Map.entry("py", "python"),
            Map.entry("ml", "machine learning"),
            Map.entry("dl", "deep learning"),
            Map.entry("postgres", "postgresql"),
            Map.entry("reactjs", "react"),
            Map.entry("react.js", "react"),
            Map.entry("nodejs", "node.js"),
            Map.entry("springboot", "spring boot"),
            Map.entry("tailwind", "tailwind css"),
            Map.entry("cpp", "c++"),
            Map.entry("csharp", "c#")
    );

    private Skill matchSkillBestEffort(String rawName, List<Skill> allSkills) {
        String normalized = rawName.trim().toLowerCase();
        String aliased = SKILL_ALIASES.getOrDefault(normalized, normalized);

        for (Skill s : allSkills) {
            if (s.getName() == null) continue;
            String dbLower = s.getName().trim().toLowerCase();
            if (dbLower.equals(normalized) || dbLower.equals(aliased)) {
                return s;
            }
        }

        String[] tokens = normalized.split("[/,()\\s]+");
        for (String tok : tokens) {
            String tokAlias = SKILL_ALIASES.getOrDefault(tok, tok);
            for (Skill s : allSkills) {
                if (s.getName() == null) continue;
                String dbLower = s.getName().trim().toLowerCase();
                if (dbLower.equals(tok) || dbLower.equals(tokAlias)) {
                    return s;
                }
            }
        }

        for (Skill s : allSkills) {
            if (s.getName() == null) continue;
            String dbLower = s.getName().trim().toLowerCase();
            if (dbLower.length() < 3) continue;
            java.util.regex.Pattern boundary = java.util.regex.Pattern.compile(
                    "(?<![a-z0-9+#])" + java.util.regex.Pattern.quote(dbLower) + "(?![a-z0-9+#])");
            if (boundary.matcher(normalized).find()) {
                return s;
            }
        }
        return null;
    }

    // ─── Scoring Helpers ──────────────────────────────────────────────────────

    private Map<Long, AssessmentResult> buildLatestSkillAssessments(List<AssessmentResult> results) {
        Map<Long, AssessmentResult> map = new HashMap<>();
        for (AssessmentResult ar : results) {
            if (ar.getSkill() != null) {
                Long skillId = ar.getSkill().getId();
                AssessmentResult existing = map.get(skillId);
                if (existing == null || isLaterAssessment(existing, ar)) {
                    map.put(skillId, ar);
                }
            }
        }
        return map;
    }

    private boolean isLaterAssessment(AssessmentResult current, AssessmentResult candidate) {
        if (candidate == null) return false;
        if (current == null) return true;
        if (candidate.getCreatedAt() != null && current.getCreatedAt() != null) {
            int cmp = candidate.getCreatedAt().compareTo(current.getCreatedAt());
            if (cmp != 0) return cmp > 0;
        } else if (candidate.getCreatedAt() != null) {
            return true;
        } else if (current.getCreatedAt() != null) {
            return false;
        }
        Long candId = candidate.getId();
        Long currId = current.getId();
        if (candId != null && currId != null) {
            return candId > currId;
        }
        return false;
    }

    private Map<Long, StudentSkill> buildDeclaredSkillsMap(StudentProfile profile) {
        Map<Long, StudentSkill> map = new HashMap<>();
        if (profile.getStudentSkills() != null) {
            for (StudentSkill ss : profile.getStudentSkills()) {
                if (ss.getSkill() != null) {
                    map.put(ss.getSkill().getId(), ss);
                }
            }
        }
        return map;
    }

    private ProjectRecommendationResponse buildMinimalResponse(Project project) {
        ProjectRecommendationResponse r = new ProjectRecommendationResponse();
        r.setProjectId(project.getId());
        r.setTitle(project.getTitle());
        r.setMatchScore(0.0);
        r.setQualityScore(project.getQualityScore());
        r.setDescription(project.getDescription());
        r.setProblemStatement(project.getProblemStatement());
        r.setProposedSolution(project.getProposedSolution());
        r.setExpectedOutcomeKpis(project.getExpectedOutcomeKpis());
        r.setIndustryValue(project.getIndustryValue());
        r.setComplexityLevel(project.getComplexityLevel());
        r.setMinTeamSize(project.getMinTeamSize());
        r.setMaxTeamSize(project.getMaxTeamSize());
        r.setEstimatedWeeks(project.getEstimatedWeeks());
        r.setIsGeneratedIdea(true);
        r.setIsFreshAlternative(true);
        if (project.getDomain() != null) {
            r.setDomainId(project.getDomain().getId());
            r.setDomainName(project.getDomain().getName());
        }
        r.setScoreExplanation("Match score below minimum threshold (" +
                RecommendationEngineService.MIN_MATCH_THRESHOLD + "%) — project generated but below scoring threshold.");
        return r;
    }

    // ─── Utility Helpers ──────────────────────────────────────────────────────

    private List<String> getStringList(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof List<?> list) {
            return list.stream()
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    private int getInt(Map<String, Object> map, String key, int defaultValue) {
        try {
            Object val = map.get(key);
            if (val instanceof Number num) return num.intValue();
            if (val != null) return Integer.parseInt(val.toString().trim());
        } catch (Exception ignored) {
        }
        return defaultValue;
    }

    private String extractErrorMessage(String responseBody, String defaultMsg) {
        try {
            if (responseBody != null && !responseBody.isBlank()) {
                JsonNode node = objectMapper.readTree(responseBody);
                JsonNode errorNode = node.path("error");
                if (errorNode.has("message")) {
                    return errorNode.path("message").asText();
                }
            }
        } catch (Exception ignored) {
        }
        return defaultMsg;
    }

    private String sanitize(String text, String apiKey) {
        if (text == null) return "";
        String cleaned = text;
        if (apiKey != null && !apiKey.isBlank()) {
            cleaned = cleaned.replace(apiKey, "[REDACTED]");
        }
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            cleaned = cleaned.replace(geminiApiKey.trim(), "[REDACTED]");
        }
        if (fallbackProjectGuardApiKey != null && !fallbackProjectGuardApiKey.isBlank()) {
            cleaned = cleaned.replace(fallbackProjectGuardApiKey.trim(), "[REDACTED]");
        }
        cleaned = cleaned.replaceAll("AIza[0-9A-Za-z_\\-]{10,}", "[REDACTED_KEY]");
        cleaned = cleaned.replaceAll("([?&]key=)[^&\\s]+", "$1[REDACTED]");
        return cleaned;
    }

    // ─── Typed Provider Exceptions ────────────────────────────────────────────

    static class GeminiQuotaException extends RuntimeException {
        GeminiQuotaException(String msg) { super(msg); }
    }

    static class GeminiTimeoutException extends RuntimeException {
        GeminiTimeoutException(String msg) { super(msg); }
    }

    static class GeminiProviderException extends RuntimeException {
        GeminiProviderException(String msg) { super(msg); }
    }

    static class GeminiBusyException extends GeminiProviderException {
        GeminiBusyException(String msg) { super(msg); }
    }

    static class GeminiAuthException extends GeminiProviderException {
        GeminiAuthException(String msg) { super(msg); }
    }

    static class GeminiBadRequestException extends GeminiProviderException {
        GeminiBadRequestException(String msg) { super(msg); }
    }

    static class GeminiBlockedException extends GeminiProviderException {
        GeminiBlockedException(String msg) { super(msg); }
    }

    static class GeminiNetworkException extends GeminiProviderException {
        GeminiNetworkException(String msg) { super(msg); }
    }
}
