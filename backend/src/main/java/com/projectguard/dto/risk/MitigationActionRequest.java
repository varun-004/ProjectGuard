package com.projectguard.dto.risk;

import com.projectguard.entity.enums.MitigationPriority;
import com.projectguard.entity.enums.MitigationStatus;
import jakarta.validation.constraints.NotBlank;

public class MitigationActionRequest {

    private Long riskId;

    @NotBlank(message = "Action title is required")
    private String actionTitle;

    private String description;

    private String reason;

    private MitigationPriority priority = MitigationPriority.MEDIUM;

    private Double estimatedHours;

    private String expectedBenefit;

    private MitigationStatus status;

    public MitigationActionRequest() {}

    public Long getRiskId() { return riskId; }
    public void setRiskId(Long riskId) { this.riskId = riskId; }

    public String getActionTitle() { return actionTitle; }
    public void setActionTitle(String actionTitle) { this.actionTitle = actionTitle; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public MitigationPriority getPriority() { return priority; }
    public void setPriority(MitigationPriority priority) { this.priority = priority; }

    public Double getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(Double estimatedHours) { this.estimatedHours = estimatedHours; }

    public String getExpectedBenefit() { return expectedBenefit; }
    public void setExpectedBenefit(String expectedBenefit) { this.expectedBenefit = expectedBenefit; }

    public MitigationStatus getStatus() { return status; }
    public void setStatus(MitigationStatus status) { this.status = status; }
}

