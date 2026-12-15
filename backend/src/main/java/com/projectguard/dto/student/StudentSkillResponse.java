package com.projectguard.dto.student;

public class StudentSkillResponse {

    private Long id;
    private Long skillId;
    private String skillName;
    private String proficiencyLevel;
    private Double yearsOfExperience; private boolean verifiedByAssessment; private String latestAssessedLevel; private Double latestAssessedPercentage;

    public StudentSkillResponse() {
    }

    public StudentSkillResponse(Long id, Long skillId, String skillName,
                                 String proficiencyLevel, Double yearsOfExperience) {
        this.id = id;
        this.skillId = skillId;
        this.skillName = skillName;
        this.proficiencyLevel = proficiencyLevel;
        this.yearsOfExperience = yearsOfExperience;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSkillId() {
        return skillId;
    }

    public void setSkillId(Long skillId) {
        this.skillId = skillId;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public String getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(String proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public boolean isVerifiedByAssessment() { return verifiedByAssessment; }
    public void setVerifiedByAssessment(boolean verifiedByAssessment) { this.verifiedByAssessment = verifiedByAssessment; }
    public String getLatestAssessedLevel() { return latestAssessedLevel; }
    public void setLatestAssessedLevel(String latestAssessedLevel) { this.latestAssessedLevel = latestAssessedLevel; }
    public Double getLatestAssessedPercentage() { return latestAssessedPercentage; }
    public void setLatestAssessedPercentage(Double latestAssessedPercentage) { this.latestAssessedPercentage = latestAssessedPercentage; }
}
