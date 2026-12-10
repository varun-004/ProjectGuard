package com.projectguard.dto.mldataset;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dedicated payload DTO for communicating ML dataset records from Spring Boot
 * to the Python FastAPI ML Service using exact snake_case keys expected by
 * {@code ml-service/app/dataset_validator.py}.
 *
 * Keeps frontend-facing {@link MlDatasetRecordDto} camelCase JSON unchanged.
 */
public class MlPythonDatasetRecordPayload {

    @JsonProperty("student_skill_level")
    private Double studentSkillLevel;

    @JsonProperty("skill_gap")
    private Double skillGap;

    @JsonProperty("project_complexity")
    private String projectComplexity;

    @JsonProperty("team_size")
    private Integer teamSize;

    @JsonProperty("available_hours_per_week")
    private Double availableHoursPerWeek;

    @JsonProperty("technology_familiarity")
    private Double technologyFamiliarity;

    @JsonProperty("number_of_requirements")
    private Integer numberOfRequirements;

    @JsonProperty("number_of_features")
    private Integer numberOfFeatures;

    @JsonProperty("previous_experience")
    private Double previousExperience;

    @JsonProperty("estimated_effort")
    private Double estimatedEffort;

    @JsonProperty("actual_outcome")
    private String actualOutcome;

    @JsonProperty("student_profile_id")
    private Long studentProfileId;

    @JsonProperty("project_id")
    private Long projectId;

    public MlPythonDatasetRecordPayload() {}

    public static MlPythonDatasetRecordPayload fromDto(MlDatasetRecordDto dto) {
        MlPythonDatasetRecordPayload payload = new MlPythonDatasetRecordPayload();
        payload.setStudentSkillLevel(dto.getStudentSkillLevel());
        payload.setSkillGap(dto.getSkillGap());
        payload.setProjectComplexity(dto.getProjectComplexity());
        payload.setTeamSize(dto.getTeamSize());
        payload.setAvailableHoursPerWeek(dto.getAvailableHoursPerWeek());
        payload.setTechnologyFamiliarity(dto.getTechnologyFamiliarity());
        payload.setNumberOfRequirements(dto.getNumberOfRequirements());
        payload.setNumberOfFeatures(dto.getNumberOfFeatures());
        payload.setPreviousExperience(dto.getPreviousExperience());
        payload.setEstimatedEffort(dto.getEstimatedEffort());
        payload.setActualOutcome(dto.getActualOutcome());
        payload.setStudentProfileId(dto.getStudentProfileId());
        payload.setProjectId(dto.getProjectId());
        return payload;
    }

    public static List<MlPythonDatasetRecordPayload> fromDtoList(List<MlDatasetRecordDto> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        List<MlPythonDatasetRecordPayload> mapped = new ArrayList<>(records.size());
        for (MlDatasetRecordDto r : records) {
            if (r != null) {
                mapped.add(fromDto(r));
            }
        }
        return mapped;
    }

    public Double getStudentSkillLevel() { return studentSkillLevel; }
    public void setStudentSkillLevel(Double studentSkillLevel) { this.studentSkillLevel = studentSkillLevel; }

    public Double getSkillGap() { return skillGap; }
    public void setSkillGap(Double skillGap) { this.skillGap = skillGap; }

    public String getProjectComplexity() { return projectComplexity; }
    public void setProjectComplexity(String projectComplexity) { this.projectComplexity = projectComplexity; }

    public Integer getTeamSize() { return teamSize; }
    public void setTeamSize(Integer teamSize) { this.teamSize = teamSize; }

    public Double getAvailableHoursPerWeek() { return availableHoursPerWeek; }
    public void setAvailableHoursPerWeek(Double availableHoursPerWeek) { this.availableHoursPerWeek = availableHoursPerWeek; }

    public Double getTechnologyFamiliarity() { return technologyFamiliarity; }
    public void setTechnologyFamiliarity(Double technologyFamiliarity) { this.technologyFamiliarity = technologyFamiliarity; }

    public Integer getNumberOfRequirements() { return numberOfRequirements; }
    public void setNumberOfRequirements(Integer numberOfRequirements) { this.numberOfRequirements = numberOfRequirements; }

    public Integer getNumberOfFeatures() { return numberOfFeatures; }
    public void setNumberOfFeatures(Integer numberOfFeatures) { this.numberOfFeatures = numberOfFeatures; }

    public Double getPreviousExperience() { return previousExperience; }
    public void setPreviousExperience(Double previousExperience) { this.previousExperience = previousExperience; }

    public Double getEstimatedEffort() { return estimatedEffort; }
    public void setEstimatedEffort(Double estimatedEffort) { this.estimatedEffort = estimatedEffort; }

    public String getActualOutcome() { return actualOutcome; }
    public void setActualOutcome(String actualOutcome) { this.actualOutcome = actualOutcome; }

    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
}

