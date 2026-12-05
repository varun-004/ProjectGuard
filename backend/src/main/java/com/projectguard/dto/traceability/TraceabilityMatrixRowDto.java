package com.projectguard.dto.traceability;

import java.util.ArrayList;
import java.util.List;

public class TraceabilityMatrixRowDto {
    private Long requirementId;
    private String reqCode;
    private String requirementTitle;
    private String requirementText;
    private List<String> designReferences = new ArrayList<>();
    private List<String> implementationReferences = new ArrayList<>();
    private List<String> testReferences = new ArrayList<>();
    private String completionStatus;
    private String coverageStatus;
    private boolean missingDesign;
    private boolean missingImplementation;
    private boolean missingTest;
    private boolean hasUnverifiedLinks;

    public TraceabilityMatrixRowDto() {}

    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }
    public String getReqCode() { return reqCode; }
    public void setReqCode(String reqCode) { this.reqCode = reqCode; }
    public String getRequirementTitle() { return requirementTitle; }
    public void setRequirementTitle(String requirementTitle) { this.requirementTitle = requirementTitle; }
    public String getRequirementText() { return requirementText; }
    public void setRequirementText(String requirementText) { this.requirementText = requirementText; }
    public List<String> getDesignReferences() { return designReferences; }
    public void setDesignReferences(List<String> designReferences) { this.designReferences = designReferences; }
    public List<String> getImplementationReferences() { return implementationReferences; }
    public void setImplementationReferences(List<String> implementationReferences) { this.implementationReferences = implementationReferences; }
    public List<String> getTestReferences() { return testReferences; }
    public void setTestReferences(List<String> testReferences) { this.testReferences = testReferences; }
    public String getCompletionStatus() { return completionStatus; }
    public void setCompletionStatus(String completionStatus) { this.completionStatus = completionStatus; }
    public String getCoverageStatus() { return coverageStatus; }
    public void setCoverageStatus(String coverageStatus) { this.coverageStatus = coverageStatus; }
    public boolean isMissingDesign() { return missingDesign; }
    public void setMissingDesign(boolean missingDesign) { this.missingDesign = missingDesign; }
    public boolean isMissingImplementation() { return missingImplementation; }
    public void setMissingImplementation(boolean missingImplementation) { this.missingImplementation = missingImplementation; }
    public boolean isMissingTest() { return missingTest; }
    public void setMissingTest(boolean missingTest) { this.missingTest = missingTest; }
    public boolean isHasUnverifiedLinks() { return hasUnverifiedLinks; }
    public void setHasUnverifiedLinks(boolean hasUnverifiedLinks) { this.hasUnverifiedLinks = hasUnverifiedLinks; }
}

