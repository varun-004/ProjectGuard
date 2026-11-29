package com.projectguard.dto.roadmap;

import java.time.LocalDate;

public class RoadmapGenerationRequest {
    private LocalDate startDate;
    private boolean regenerateExisting = false;

    public RoadmapGenerationRequest() {}

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public boolean isRegenerateExisting() { return regenerateExisting; }
    public void setRegenerateExisting(boolean regenerateExisting) { this.regenerateExisting = regenerateExisting; }
}

