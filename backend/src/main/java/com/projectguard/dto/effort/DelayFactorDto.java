package com.projectguard.dto.effort;

public class DelayFactorDto {
    private String factorTitle;
    private String severity;
    private Double impactHours;
    private String explanation;
    private String mitigationTip;

    public DelayFactorDto() {}

    public DelayFactorDto(String factorTitle, String severity, Double impactHours, String explanation, String mitigationTip) {
        this.factorTitle = factorTitle;
        this.severity = severity;
        this.impactHours = impactHours;
        this.explanation = explanation;
        this.mitigationTip = mitigationTip;
    }

    public String getFactorTitle() { return factorTitle; }
    public void setFactorTitle(String factorTitle) { this.factorTitle = factorTitle; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Double getImpactHours() { return impactHours; }
    public void setImpactHours(Double impactHours) { this.impactHours = impactHours; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getMitigationTip() { return mitigationTip; }
    public void setMitigationTip(String mitigationTip) { this.mitigationTip = mitigationTip; }
}

