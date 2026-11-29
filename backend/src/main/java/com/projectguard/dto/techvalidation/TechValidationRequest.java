package com.projectguard.dto.techvalidation;

import java.util.List;

public class TechValidationRequest {
    private List<Long> customTechnologyIds;
    private List<String> technologies;

    public TechValidationRequest() {}

    public List<Long> getCustomTechnologyIds() { return customTechnologyIds; }
    public void setCustomTechnologyIds(List<Long> customTechnologyIds) { this.customTechnologyIds = customTechnologyIds; }

    public List<String> getTechnologies() { return technologies; }
    public void setTechnologies(List<String> technologies) { this.technologies = technologies; }
}

