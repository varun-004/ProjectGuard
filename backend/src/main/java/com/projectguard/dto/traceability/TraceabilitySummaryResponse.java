package com.projectguard.dto.traceability;

import com.projectguard.dto.change.ProjectRequirementDto;
import java.util.ArrayList;
import java.util.List;

public class TraceabilitySummaryResponse {
    private Long projectId;
    private String projectTitle;
    private int totalRequirementsCount;
    private int fullyTracedRequirementsCount;
    private int verifiedTracedRequirementsCount;
    private int missingDesignLinksCount;
    private int missingImplLinksCount;
    private int missingTestLinksCount;
    private int unverifiedLinksCount;
    private double overallTraceabilityCoveragePercentage;
    private double verifiedTraceabilityCoveragePercentage;
    private boolean insufficientData;
    private List<TraceabilityMatrixRowDto> matrix = new ArrayList<>();
    private List<ProjectRequirementDto> requirements = new ArrayList<>();
    private List<DesignItemDto> designItems = new ArrayList<>();
    private List<ImplItemDto> implItems = new ArrayList<>();
    private List<TestItemDto> testItems = new ArrayList<>();
    private List<TraceabilityLinkDto> links = new ArrayList<>();
    private List<String> requirementsWithoutImplementation = new ArrayList<>();
    private List<String> orphanDesignComponents = new ArrayList<>();
    private List<String> untestedImplementationComponents = new ArrayList<>();
    private List<String> unmappedTestCases = new ArrayList<>();

    public TraceabilitySummaryResponse() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public int getTotalRequirementsCount() { return totalRequirementsCount; }
    public void setTotalRequirementsCount(int totalRequirementsCount) { this.totalRequirementsCount = totalRequirementsCount; }
    public int getFullyTracedRequirementsCount() { return fullyTracedRequirementsCount; }
    public void setFullyTracedRequirementsCount(int fullyTracedRequirementsCount) { this.fullyTracedRequirementsCount = fullyTracedRequirementsCount; }
    public int getVerifiedTracedRequirementsCount() { return verifiedTracedRequirementsCount; }
    public void setVerifiedTracedRequirementsCount(int verifiedTracedRequirementsCount) { this.verifiedTracedRequirementsCount = verifiedTracedRequirementsCount; }
    public int getMissingDesignLinksCount() { return missingDesignLinksCount; }
    public void setMissingDesignLinksCount(int missingDesignLinksCount) { this.missingDesignLinksCount = missingDesignLinksCount; }
    public int getMissingImplLinksCount() { return missingImplLinksCount; }
    public void setMissingImplLinksCount(int missingImplLinksCount) { this.missingImplLinksCount = missingImplLinksCount; }
    public int getMissingTestLinksCount() { return missingTestLinksCount; }
    public void setMissingTestLinksCount(int missingTestLinksCount) { this.missingTestLinksCount = missingTestLinksCount; }
    public int getUnverifiedLinksCount() { return unverifiedLinksCount; }
    public void setUnverifiedLinksCount(int unverifiedLinksCount) { this.unverifiedLinksCount = unverifiedLinksCount; }
    public double getOverallTraceabilityCoveragePercentage() { return overallTraceabilityCoveragePercentage; }
    public void setOverallTraceabilityCoveragePercentage(double overallTraceabilityCoveragePercentage) { this.overallTraceabilityCoveragePercentage = overallTraceabilityCoveragePercentage; }
    public double getVerifiedTraceabilityCoveragePercentage() { return verifiedTraceabilityCoveragePercentage; }
    public void setVerifiedTraceabilityCoveragePercentage(double verifiedTraceabilityCoveragePercentage) { this.verifiedTraceabilityCoveragePercentage = verifiedTraceabilityCoveragePercentage; }
    public boolean isInsufficientData() { return insufficientData; }
    public void setInsufficientData(boolean insufficientData) { this.insufficientData = insufficientData; }
    public List<TraceabilityMatrixRowDto> getMatrix() { return matrix; }
    public void setMatrix(List<TraceabilityMatrixRowDto> matrix) { this.matrix = matrix; }
    public List<ProjectRequirementDto> getRequirements() { return requirements; }
    public void setRequirements(List<ProjectRequirementDto> requirements) { this.requirements = requirements; }
    public List<DesignItemDto> getDesignItems() { return designItems; }
    public void setDesignItems(List<DesignItemDto> designItems) { this.designItems = designItems; }
    public List<ImplItemDto> getImplItems() { return implItems; }
    public void setImplItems(List<ImplItemDto> implItems) { this.implItems = implItems; }
    public List<TestItemDto> getTestItems() { return testItems; }
    public void setTestItems(List<TestItemDto> testItems) { this.testItems = testItems; }
    public List<TraceabilityLinkDto> getLinks() { return links; }
    public void setLinks(List<TraceabilityLinkDto> links) { this.links = links; }
    public List<String> getRequirementsWithoutImplementation() { return requirementsWithoutImplementation; }
    public void setRequirementsWithoutImplementation(List<String> requirementsWithoutImplementation) { this.requirementsWithoutImplementation = requirementsWithoutImplementation; }
    public List<String> getOrphanDesignComponents() { return orphanDesignComponents; }
    public void setOrphanDesignComponents(List<String> orphanDesignComponents) { this.orphanDesignComponents = orphanDesignComponents; }
    public List<String> getUntestedImplementationComponents() { return untestedImplementationComponents; }
    public void setUntestedImplementationComponents(List<String> untestedImplementationComponents) { this.untestedImplementationComponents = untestedImplementationComponents; }
    public List<String> getUnmappedTestCases() { return unmappedTestCases; }
    public void setUnmappedTestCases(List<String> unmappedTestCases) { this.unmappedTestCases = unmappedTestCases; }
}
