package com.projectguard.service;

import com.projectguard.dto.mldataset.MlDatasetRecordDto;
import com.projectguard.dto.mlmodel.*;
import com.projectguard.entity.Project;
import com.projectguard.entity.StudentProfile;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.ProjectComplexity;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.ProjectEffortEstimationRepository;
import com.projectguard.repository.ProjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import com.projectguard.repository.StudentProfileRepository;
import com.projectguard.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class MlModelService {

    private static final Logger log = LoggerFactory.getLogger(MlModelService.class);

    private final MlServiceClient mlServiceClient;
    private final MlDatasetService mlDatasetService;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectRepository projectRepository;

    @Autowired(required = false)
    private ProjectEffortEstimationRepository effortEstimationRepository;

    public MlModelService(MlServiceClient mlServiceClient,
                          MlDatasetService mlDatasetService,
                          UserRepository userRepository,
                          StudentProfileRepository studentProfileRepository,
                          ProjectRepository projectRepository) {
        this.mlServiceClient = mlServiceClient;
        this.mlDatasetService = mlDatasetService;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.projectRepository = projectRepository;
    }

    public MlModelStatusDto getModelStatus() {
        Map<String, Object> raw = mlServiceClient.getModelStatus();
        MlModelStatusDto dto = new MlModelStatusDto();
        dto.setModelAvailable(Boolean.TRUE.equals(raw.get("model_available")));
        dto.setActiveVersion((String) raw.get("active_version"));
        dto.setAlgorithm((String) raw.get("algorithm"));
        if (raw.get("metrics") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metrics = (Map<String, Object>) raw.get("metrics");
            dto.setMetrics(metrics);
        }
        dto.setTrainedAt((String) raw.get("trained_at"));
        dto.setDatasetFingerprint((String) raw.get("dataset_fingerprint"));
        dto.setMessage((String) raw.get("message"));
        if (raw.get("all_versions") instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> all = (List<String>) raw.get("all_versions");
            dto.setAllVersions(all);
        }
        if (mlDatasetService != null) {
            try {
                com.projectguard.dto.mldataset.MlDatasetStatisticsDto stats = mlDatasetService.getStatistics();
                if (stats != null) {
                    dto.setVerifiedRecordsCount((int) stats.getTrainingReadyRecords());
                    dto.setRequiredRecordsCount(50);
                }
            } catch (Exception e) {
                log.debug("Unable to enrich model status with dataset statistics: {}", e.getMessage());
            }
        }
        return dto;
    }

    public MlTrainingStatusDto triggerTraining() {
        // Step 1: Run preparation and fetch verified records from MySQL
        mlDatasetService.prepareAndValidateDataset();
        List<MlDatasetRecordDto> trainingRecords = mlDatasetService.getTrainingReadyRecords();

        // Step 2: Trigger training in Python service
        Map<String, Object> raw = mlServiceClient.triggerModelTraining(trainingRecords, 0.20, null, null);

        MlTrainingStatusDto dto = new MlTrainingStatusDto();
        dto.setStatus((String) raw.get("status"));
        dto.setMessage((String) raw.get("message"));
        if (raw.get("available_records") instanceof Number n) {
            dto.setAvailableRecords(n.intValue());
        } else {
            dto.setAvailableRecords(trainingRecords.size());
        }
        if (raw.get("required_records") instanceof Number n) {
            dto.setRequiredRecords(n.intValue());
        } else {
            dto.setRequiredRecords(50);
        }
        if (raw.get("records_needed") instanceof Number n) {
            dto.setRecordsNeeded(n.intValue());
        }
        if (raw.get("class_distribution") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> dist = (Map<String, Object>) raw.get("class_distribution");
            dto.setClassDistribution(dist);
        }
        dto.setActiveVersion((String) raw.get("active_version"));
        dto.setBestModel((String) raw.get("best_model"));
        if (raw.get("metrics") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metrics = (Map<String, Object>) raw.get("metrics");
            dto.setMetrics(metrics);
        }
        if (raw.get("comparison") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> comp = (Map<String, Object>) raw.get("comparison");
            dto.setComparison(comp);
        }
        if (raw.get("train_size") instanceof Number n) {
            dto.setTrainSize(n.intValue());
        }
        if (raw.get("test_size") instanceof Number n) {
            dto.setTestSize(n.intValue());
        }
        return dto;
    }

    public Map<String, Object> getModelMetrics(String version) {
        return mlServiceClient.getModelMetrics(version);
    }

    public MlPredictionResponseDto predict(MlPredictionRequestDto requestDto) {
        List<String> invalidFeatures = validatePredictionInputs(requestDto);
        if (!invalidFeatures.isEmpty()) {
            MlPredictionResponseDto invalid = new MlPredictionResponseDto();
            invalid.setStatus("INSUFFICIENT_INPUT");
            invalid.setPrediction(null);
            invalid.setProbability(null);
            invalid.setRiskFactors(invalidFeatures);
            invalid.setMessage("Cannot run ML prediction because required inputs are missing or out of range: "
                    + String.join(", ", invalidFeatures) + ".");
            return invalid;
        }

        Map<String, Object> raw = mlServiceClient.predict(requestDto);
        MlPredictionResponseDto dto = new MlPredictionResponseDto();
        dto.setStatus((String) raw.get("status"));
        dto.setPrediction((String) raw.get("prediction"));
        if (raw.get("probability") instanceof Number n) {
            dto.setProbability(n.doubleValue());
        }
        dto.setModelVersion((String) raw.get("model_version"));
        dto.setAlgorithm((String) raw.get("algorithm"));
        if (raw.get("feature_summary") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> summary = (Map<String, Object>) raw.get("feature_summary");
            dto.setFeatureSummary(summary);
        }
        if (raw.get("risk_factors") instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> risks = (List<String>) raw.get("risk_factors");
            dto.setRiskFactors(risks);
        }
        dto.setDisclaimer((String) raw.get("disclaimer"));
        dto.setMessage((String) raw.get("message"));
        return dto;
    }

    private List<String> validatePredictionInputs(MlPredictionRequestDto req) {
        List<String> issues = new ArrayList<>();
        if (req == null) {
            issues.add("request_payload");
            return issues;
        }
        if (req.getStudentSkillLevel() == null || req.getStudentSkillLevel() < 1.0 || req.getStudentSkillLevel() > 4.0) {
            issues.add("student_skill_level");
        }
        if (req.getSkillGap() == null || req.getSkillGap() < 0.0 || req.getSkillGap() > 25.0) {
            issues.add("skill_gap");
        }
        if (ProjectComplexity.fromStringOrNull(req.getProjectComplexity()) == null) {
            issues.add("project_complexity");
        }
        if (req.getTeamSize() == null || req.getTeamSize() < 1 || req.getTeamSize() > 20) {
            issues.add("team_size");
        }
        if (req.getAvailableHoursPerWeek() == null || req.getAvailableHoursPerWeek() < 1.0 || req.getAvailableHoursPerWeek() > 80.0) {
            issues.add("available_hours_per_week");
        }
        if (req.getTechnologyFamiliarity() == null || req.getTechnologyFamiliarity() < 1.0 || req.getTechnologyFamiliarity() > 4.0) {
            issues.add("technology_familiarity");
        }
        if (req.getNumberOfRequirements() == null || req.getNumberOfRequirements() < 0) {
            issues.add("number_of_requirements");
        }
        if (req.getNumberOfFeatures() == null || req.getNumberOfFeatures() < 0) {
            issues.add("number_of_features");
        }
        if (req.getPreviousExperience() == null || req.getPreviousExperience() < 0.0 || req.getPreviousExperience() > 50.0) {
            issues.add("previous_experience");
        }
        if (req.getEstimatedEffort() == null || req.getEstimatedEffort() < 1.0) {
            issues.add("estimated_effort");
        }
        return issues;
    }

    public Map<String, Object> listVersions() {
        return mlServiceClient.listModelVersions();
    }

    public Map<String, Object> activateVersion(String version) {
        return mlServiceClient.activateModelVersion(version);
    }

    // ─── Phase 12 Production Student Profile Feasibility Prediction ──────────

    @Transactional(readOnly = true)
    public ProfileFeasibilityPredictionResponseDto predictProjectFeasibilityForStudent(String username, Long projectId) {
        User user = userRepository.findByEmail(username)
                .or(() -> userRepository.findByUsername(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Student profile not found for user: " + user.getUsername()));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));

        // 1. Extract 10 genuine features from authenticated profile & project without inventing defaults
        Double skillLevel = mlDatasetService.calculateStudentSkillLevel(profile);
        if (skillLevel != null && (skillLevel < 1.0 || skillLevel > 4.0)) skillLevel = null;

        Double skillGap = mlDatasetService.calculateSkillGap(profile, project);
        if (skillGap != null && (skillGap < 0.0 || skillGap > 25.0)) skillGap = null;

        ProjectComplexity complexity = ProjectComplexity.fromStringOrNull(project.getComplexityLevel());
        String complexityStr = complexity != null ? complexity.name() : null;

        Integer teamSize = profile.getTeamSize() != null && profile.getTeamSize() >= 1 && profile.getTeamSize() <= 20
                ? profile.getTeamSize()
                : null;

        Double committedHoursPerWeek = mlDatasetService.findCommittedHoursPerWeek(profile.getId(), project.getId());
        if (committedHoursPerWeek != null && (committedHoursPerWeek < 1.0 || committedHoursPerWeek > 80.0)) {
            committedHoursPerWeek = null;
        }

        Double techFam = mlDatasetService.calculateTechnologyFamiliarity(profile, project);
        if (techFam != null && (techFam < 1.0 || techFam > 4.0)) techFam = null;

        Integer reqs = mlDatasetService.calculateNumberOfRequirements(project);
        if (reqs != null && reqs < 0) reqs = null;

        Integer feats = mlDatasetService.calculateNumberOfFeatures(project);
        if (feats != null && feats < 0) feats = null;

        Double prevExp = mlDatasetService.extractPreviousExperience(profile);
        if (prevExp != null && (prevExp < 0.0 || prevExp > 50.0)) prevExp = null;

        Double estimatedEffortHours = mlDatasetService.calculateEstimatedEffort(project, committedHoursPerWeek);
        if (estimatedEffortHours != null && estimatedEffortHours < 1.0) estimatedEffortHours = null;

        List<String> missingFeatures = new ArrayList<>();
        if (skillLevel == null) missingFeatures.add("student_skill_level");
        if (skillGap == null) missingFeatures.add("skill_gap");
        if (complexityStr == null) missingFeatures.add("project_complexity");
        if (teamSize == null) missingFeatures.add("team_size");
        if (committedHoursPerWeek == null) {
            missingFeatures.add("available_hours_per_week");
        }
        if (techFam == null) missingFeatures.add("technology_familiarity");
        if (reqs == null) missingFeatures.add("number_of_requirements");
        if (feats == null) missingFeatures.add("number_of_features");
        if (prevExp == null) missingFeatures.add("previous_experience");
        if (estimatedEffortHours == null) missingFeatures.add("estimated_effort");

        // Build honest feature snapshot map (missing values stay null)
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("student_skill_level", skillLevel);
        snapshot.put("skill_gap", skillGap);
        snapshot.put("project_complexity", complexityStr);
        snapshot.put("team_size", teamSize);
        snapshot.put("available_hours_per_week", committedHoursPerWeek);
        snapshot.put("technology_familiarity", techFam);
        snapshot.put("number_of_requirements", reqs);
        snapshot.put("number_of_features", feats);
        snapshot.put("previous_experience", prevExp);
        snapshot.put("estimated_effort", estimatedEffortHours);

        ProfileFeasibilityPredictionResponseDto dto = new ProfileFeasibilityPredictionResponseDto();
        dto.setProjectId(project.getId());
        dto.setProjectTitle(project.getTitle());
        dto.setProjectComplexity(complexityStr);
        dto.setStudentProfileId(profile.getId());
        dto.setStudentName(user.getUsername());
        if (profile.getBranch() != null) {
            dto.setBranchName(profile.getBranch().getName());
        }
        dto.setProfileBased(true);
        dto.setFeatureSnapshot(snapshot);
        dto.setMissingFeatures(missingFeatures);
        dto.setInputStatus(missingFeatures.isEmpty() ? "COMPLETE" : "INSUFFICIENT_INPUT");
        dto.setPredictedAt(LocalDateTime.now());

        // Derive explainability factors and actionable recommendations strictly from observed inputs
        List<String> positive = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        List<String> recs = new ArrayList<>();

        if (skillGap != null) {
            if (skillGap <= 5.0) {
                positive.add("Low technical skill gap (" + skillGap + " pts) — student has strong foundational coverage for this project's requirements.");
            } else if (skillGap > 12.0) {
                risks.add("High technical skill gap (" + skillGap + " pts) — substantial new technologies must be acquired.");
                recs.add("Allocate 2-3 weeks for hands-on prototyping in the project's core technologies prior to architecture finalization.");
            }
        } else {
            risks.add("Technical skill gap could not be computed (missing required skills or skill assessments).");
            recs.add("Complete your skill assessments so skill gap can be measured accurately.");
        }

        if (techFam != null) {
            if (techFam >= 3.0) {
                positive.add("High technology familiarity (" + techFam + " / 4.0) — reduced onboarding friction for project stack.");
            } else if (techFam < 2.0) {
                risks.add("Low technology familiarity (" + techFam + " / 4.0) — student has limited prior exposure to the required tech stack.");
                recs.add("Complete introductory modules or starter templates for unfamiliar libraries before beginning development.");
            }
        } else {
            risks.add("Technology familiarity is not yet measured for this project's stack.");
            recs.add("Complete technology-related skill assessments or configure project technologies.");
        }

        if (teamSize != null) {
            if (teamSize > 1) {
                positive.add("Multi-person team (" + teamSize + " members) allows task distribution across frontend, backend, and documentation.");
            } else {
                risks.add("Solo project execution — no peer review or task sharing available.");
                if ("HARD".equals(complexityStr)) {
                    recs.add("Consider collaborating with a peer or scoping requirements strictly to core essentials for a solo developer.");
                }
            }
        } else {
            risks.add("Team size is not recorded on your student profile.");
            recs.add("Specify your planned team size in Student Profile.");
        }

        if (committedHoursPerWeek != null) {
            if (committedHoursPerWeek >= 20.0) {
                positive.add("High weekly availability (" + committedHoursPerWeek + " hrs/week) provides comfortable buffer for debugging and unforeseen delays.");
            } else if (committedHoursPerWeek < 10.0) {
                risks.add("Constrained weekly availability (" + committedHoursPerWeek + " hrs/week) increases risk of deadline compression.");
                recs.add("Lock in structured weekly milestones to maintain consistent development velocity.");
            }
        } else {
            risks.add("Committed weekly hours for this project have not been recorded yet (profile duration is in weeks, not hrs/week).");
            recs.add("Select or register the project with your realistic weekly hours per week to track capacity.");
        }

        if ("HARD".equals(complexityStr)) {
            risks.add("Advanced project complexity level with multi-module integration requirements.");
        } else if ("EASY".equals(complexityStr)) {
            positive.add("Approachable project complexity well-suited for early-stage implementation.");
        } else if (complexityStr == null) {
            risks.add("Project complexity level is missing or unrecognized.");
        }

        if (skillLevel == null) {
            risks.add("Overall assessed student skill level is unavailable until skill assessments are completed.");
        }
        if (prevExp == null) {
            risks.add("Prior technical experience in profile skills is not recorded.");
            recs.add("Record years of experience for your profile skills.");
        }

        if (recs.isEmpty()) {
            recs.add("Maintain consistent milestone progress tracking using Phase 11 execution dashboard.");
        }

        dto.setPositiveFactors(positive);
        dto.setRiskFactors(risks);
        dto.setRecommendations(recs);
        dto.setDisclaimer("This feasibility prediction evaluates match between student baseline competencies and project complexity. It is an advisory assessment, not a guarantee of outcome.");

        if (!missingFeatures.isEmpty()) {
            Map<String, Object> statusMap = mlServiceClient.getModelStatus();
            boolean modelAvailable = statusMap != null && Boolean.TRUE.equals(statusMap.get("model_available"));
            if (modelAvailable) {
                dto.setStatus("INSUFFICIENT_PROFILE_DATA");
                dto.setPrediction(null);
                dto.setProbability(null);
                dto.setModelVersion((String) statusMap.get("active_version"));
                dto.setAlgorithm((String) statusMap.get("algorithm"));
                dto.setMessage("Cannot run ML prediction because required inputs are missing: "
                        + String.join(", ", missingFeatures) + ".");
            } else {
                dto.setStatus("MODEL_TRAINING_PENDING");
                dto.setPrediction(null);
                dto.setProbability(null);
                dto.setModelVersion(null);
                dto.setAlgorithm(null);
                dto.setMessage("Model training is pending authentic verified dataset collection (Minimum 50 records required). Missing inputs: "
                        + String.join(", ", missingFeatures) + ".");
            }
            return dto;
        }

        // 2. Query ML model service (only when all 10 required features are authentically populated)
        MlPredictionRequestDto reqDto = new MlPredictionRequestDto();
        reqDto.setStudentSkillLevel(skillLevel);
        reqDto.setSkillGap(skillGap);
        reqDto.setProjectComplexity(complexityStr);
        reqDto.setTeamSize(teamSize);
        reqDto.setAvailableHoursPerWeek(committedHoursPerWeek);
        reqDto.setTechnologyFamiliarity(techFam);
        reqDto.setNumberOfRequirements(reqs);
        reqDto.setNumberOfFeatures(feats);
        reqDto.setPreviousExperience(prevExp);
        reqDto.setEstimatedEffort(estimatedEffortHours);

        MlPredictionResponseDto mlRes = predict(reqDto);

        if ("SUCCESS".equalsIgnoreCase(mlRes.getStatus())) {
            dto.setStatus("SUCCESS");
            dto.setPrediction(mlRes.getPrediction());
            dto.setProbability(mlRes.getProbability());
            dto.setModelVersion(mlRes.getModelVersion());
            dto.setAlgorithm(mlRes.getAlgorithm());
            dto.setMessage("Prediction successfully computed by active " + mlRes.getAlgorithm() + " model (version " + mlRes.getModelVersion() + ").");
        } else {
            // Honest NO_MODEL / PENDING state
            dto.setStatus("MODEL_TRAINING_PENDING");
            dto.setPrediction(null);
            dto.setProbability(null);
            dto.setModelVersion(null);
            dto.setAlgorithm(null);
            dto.setMessage("Model training is pending authentic verified dataset collection (Minimum 50 records required). Initial profile features and risk factors are computed below.");
        }

        return dto;
    }

    // ─── Auxiliary Public-Data Risk Benchmark (Completely Isolated) ────────

    private static final String PUBLIC_RISK_LABEL = "Estimated from public IT-project data. Not a ProjectGuard-verified model.";

    @Transactional(readOnly = true)
    public Map<String, Object> getPublicRiskStatus() {
        Map<String, Object> raw = mlServiceClient.getPublicRiskStatus();
        Map<String, Object> out = raw != null ? new LinkedHashMap<>(raw) : new LinkedHashMap<>();
        out.putIfAbsent("label", PUBLIC_RISK_LABEL);
        out.put("production_gate_isolated", true);
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> predictPublicRiskForStudent(String username, Long projectId) {
        User user = userRepository.findByEmail(username)
                .or(() -> userRepository.findByUsername(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        StudentProfile profile = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Student profile not found for user: " + user.getUsername()));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));

        ProjectComplexity complexity = ProjectComplexity.fromStringOrNull(project.getComplexityLevel());
        String complexityStr = complexity != null ? complexity.name() : null;
        Integer teamSize = profile.getTeamSize() != null && profile.getTeamSize() >= 1 ? profile.getTeamSize() : null;
        Double expYears = mlDatasetService.extractPreviousExperience(profile);
        String projectType = project.getDomain() != null ? project.getDomain().getName() : null;

        Double plannedDurationMonths = null;
        Double plannedEffortHours = null;
        if (effortEstimationRepository != null) {
            var estOpt = effortEstimationRepository
                    .findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(project.getId(), profile.getId());
            if (estOpt.isPresent()) {
                var est = estOpt.get();
                if (est.getTotalEstimatedHours() != null && est.getTotalEstimatedHours() > 0) {
                    plannedEffortHours = Math.round(est.getTotalEstimatedHours() * 100.0) / 100.0;
                }
                if (est.getEstimatedDurationWeeks() != null && est.getEstimatedDurationWeeks() > 0) {
                    plannedDurationMonths = Math.round((est.getEstimatedDurationWeeks() / 4.33) * 100.0) / 100.0;
                }
            }
        }
        if (plannedDurationMonths == null && project.getEstimatedWeeks() != null && project.getEstimatedWeeks() > 0) {
            plannedDurationMonths = Math.round((project.getEstimatedWeeks() / 4.33) * 100.0) / 100.0;
        }
        if (plannedEffortHours == null) {
            Double committedHours = mlDatasetService.findCommittedHoursPerWeek(profile.getId(), project.getId());
            plannedEffortHours = mlDatasetService.calculateEstimatedEffort(project, committedHours);
        }

        List<String> missingFeatures = new ArrayList<>();
        if (complexityStr == null) missingFeatures.add("complexity");
        if (teamSize == null) missingFeatures.add("team_size");
        if (plannedDurationMonths == null || plannedDurationMonths <= 0) missingFeatures.add("planned_duration_months");
        if (plannedEffortHours == null || plannedEffortHours <= 0) missingFeatures.add("planned_effort_hours");

        if (!missingFeatures.isEmpty()) {
            Map<String, Object> insufficient = new LinkedHashMap<>();
            insufficient.put("status", "INSUFFICIENT_INPUT");
            insufficient.put("project_id", project.getId());
            insufficient.put("project_title", project.getTitle());
            insufficient.put("label", PUBLIC_RISK_LABEL);
            insufficient.put("missing_features", missingFeatures);
            insufficient.put("message", "Missing real inputs required for public-data risk estimation (no values invented): "
                    + String.join(", ", missingFeatures));
            insufficient.put("production_gate_isolated", true);
            return insufficient;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("complexity", complexityStr);
        payload.put("project_type", projectType);
        payload.put("team_size", teamSize);
        payload.put("team_avg_experience_years", expYears);
        payload.put("planned_duration_months", plannedDurationMonths);
        payload.put("planned_effort_hours", plannedEffortHours);

        Map<String, Object> raw = mlServiceClient.predictPublicRisk(payload);
        Map<String, Object> out = raw != null ? new LinkedHashMap<>(raw) : new LinkedHashMap<>();
        out.put("project_id", project.getId());
        out.put("project_title", project.getTitle());
        out.put("label", PUBLIC_RISK_LABEL);
        out.put("production_gate_isolated", true);
        return out;
    }
}
