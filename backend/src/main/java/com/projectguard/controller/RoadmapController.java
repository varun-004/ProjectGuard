package com.projectguard.controller;

import com.projectguard.dto.roadmap.RoadmapGenerationRequest;
import com.projectguard.dto.roadmap.RoadmapRecalculationResponse;
import com.projectguard.dto.roadmap.RoadmapResponse;
import com.projectguard.service.PersonalizedRoadmapService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/roadmap")
public class RoadmapController {

    private final PersonalizedRoadmapService roadmapService;

    public RoadmapController(PersonalizedRoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    /**
     * POST /api/projects/{projectId}/roadmap
     * Generates or retrieves the personalized engineering roadmap,
     * integrating Phase 13 validation and Phase 14 effort into Phase 11 milestones.
     */
    @PostMapping
    public ResponseEntity<RoadmapResponse> generateOrGetRoadmap(
            @PathVariable Long projectId,
            @RequestBody(required = false) RoadmapGenerationRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                roadmapService.generateOrGetRoadmap(authentication.getName(), projectId, request));
    }

    /**
     * GET /api/projects/{projectId}/roadmap
     * Retrieves the active engineering roadmap for the project.
     */
    @GetMapping
    public ResponseEntity<RoadmapResponse> getActiveRoadmap(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(
                roadmapService.generateOrGetRoadmap(authentication.getName(), projectId, null));
    }

    /**
     * POST /api/projects/{projectId}/roadmap/recalculate
     * Recalculates milestone deadlines dynamically based on overdue or blocked tasks.
     */
    @PostMapping("/recalculate")
    public ResponseEntity<RoadmapRecalculationResponse> recalculateSchedule(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(
                roadmapService.recalculateRoadmapSchedule(authentication.getName(), projectId));
    }
}

