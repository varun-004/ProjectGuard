package com.projectguard.dto.mldataset;

import java.util.List;
import java.util.Map;

public class DatasetQualityGovernanceDto {

    // Snapshot counts
    private long totalRecords;
    private long pendingRecords;
    private long submittedRecords;
    private long validatedRecords;
    private long rejectedRecords;
    private long incompleteRecords;

    // Class distribution
    private long feasibleCount;
    private long notFeasibleCount;
    private long pendingOutcomeCount;

    // Real database breakdowns
    private Map<String, Long> branchDistribution;
    private Map<String, Long> domainDistribution;
    private Map<String, Long> complexityDistribution;
    private Map<String, Long> outcomeDistribution;
    private List<Map<String, Object>> growthTimeline;

    // Quality metrics
    private long duplicateCount;
    private long missingFeaturesCount;
    private long outOfRangeCount;
    private List<String> qualityIssues;

    // Training readiness gate (strict Phase 10 / Phase 12 gate: >=50 validated & both classes)
    private boolean trainingEligible;
    private int requiredValidatedCount;
    private int recordsNeededForTraining;
    private boolean bothClassesPresent;
    private double classImbalanceRatio;
    private String readinessMessage;
    private List<String> missingReadinessRequirements;

    public DatasetQualityGovernanceDto() {}

    public long getTotalRecords() { return totalRecords; }
    public void setTotalRecords(long totalRecords) { this.totalRecords = totalRecords; }

    public long getPendingRecords() { return pendingRecords; }
    public void setPendingRecords(long pendingRecords) { this.pendingRecords = pendingRecords; }

    public long getSubmittedRecords() { return submittedRecords; }
    public void setSubmittedRecords(long submittedRecords) { this.submittedRecords = submittedRecords; }

    public long getValidatedRecords() { return validatedRecords; }
    public void setValidatedRecords(long validatedRecords) { this.validatedRecords = validatedRecords; }

    public long getRejectedRecords() { return rejectedRecords; }
    public void setRejectedRecords(long rejectedRecords) { this.rejectedRecords = rejectedRecords; }

    public long getIncompleteRecords() { return incompleteRecords; }
    public void setIncompleteRecords(long incompleteRecords) { this.incompleteRecords = incompleteRecords; }

    public long getFeasibleCount() { return feasibleCount; }
    public void setFeasibleCount(long feasibleCount) { this.feasibleCount = feasibleCount; }

    public long getNotFeasibleCount() { return notFeasibleCount; }
    public void setNotFeasibleCount(long notFeasibleCount) { this.notFeasibleCount = notFeasibleCount; }

    public long getPendingOutcomeCount() { return pendingOutcomeCount; }
    public void setPendingOutcomeCount(long pendingOutcomeCount) { this.pendingOutcomeCount = pendingOutcomeCount; }

    public Map<String, Long> getBranchDistribution() { return branchDistribution; }
    public void setBranchDistribution(Map<String, Long> branchDistribution) { this.branchDistribution = branchDistribution; }

    public Map<String, Long> getDomainDistribution() { return domainDistribution; }
    public void setDomainDistribution(Map<String, Long> domainDistribution) { this.domainDistribution = domainDistribution; }

    public Map<String, Long> getComplexityDistribution() { return complexityDistribution; }
    public void setComplexityDistribution(Map<String, Long> complexityDistribution) { this.complexityDistribution = complexityDistribution; }

    public Map<String, Long> getOutcomeDistribution() { return outcomeDistribution; }
    public void setOutcomeDistribution(Map<String, Long> outcomeDistribution) { this.outcomeDistribution = outcomeDistribution; }

    public List<Map<String, Object>> getGrowthTimeline() { return growthTimeline; }
    public void setGrowthTimeline(List<Map<String, Object>> growthTimeline) { this.growthTimeline = growthTimeline; }

    public long getDuplicateCount() { return duplicateCount; }
    public void setDuplicateCount(long duplicateCount) { this.duplicateCount = duplicateCount; }

    public long getMissingFeaturesCount() { return missingFeaturesCount; }
    public void setMissingFeaturesCount(long missingFeaturesCount) { this.missingFeaturesCount = missingFeaturesCount; }

    public long getOutOfRangeCount() { return outOfRangeCount; }
    public void setOutOfRangeCount(long outOfRangeCount) { this.outOfRangeCount = outOfRangeCount; }

    public List<String> getQualityIssues() { return qualityIssues; }
    public void setQualityIssues(List<String> qualityIssues) { this.qualityIssues = qualityIssues; }

    public boolean isTrainingEligible() { return trainingEligible; }
    public void setTrainingEligible(boolean trainingEligible) { this.trainingEligible = trainingEligible; }

    public int getRequiredValidatedCount() { return requiredValidatedCount; }
    public void setRequiredValidatedCount(int requiredValidatedCount) { this.requiredValidatedCount = requiredValidatedCount; }

    public int getRecordsNeededForTraining() { return recordsNeededForTraining; }
    public void setRecordsNeededForTraining(int recordsNeededForTraining) { this.recordsNeededForTraining = recordsNeededForTraining; }

    public boolean isBothClassesPresent() { return bothClassesPresent; }
    public void setBothClassesPresent(boolean bothClassesPresent) { this.bothClassesPresent = bothClassesPresent; }

    public double getClassImbalanceRatio() { return classImbalanceRatio; }
    public void setClassImbalanceRatio(double classImbalanceRatio) { this.classImbalanceRatio = classImbalanceRatio; }

    public String getReadinessMessage() { return readinessMessage; }
    public void setReadinessMessage(String readinessMessage) { this.readinessMessage = readinessMessage; }

    public List<String> getMissingReadinessRequirements() { return missingReadinessRequirements; }
    public void setMissingReadinessRequirements(List<String> missingReadinessRequirements) { this.missingReadinessRequirements = missingReadinessRequirements; }
}

