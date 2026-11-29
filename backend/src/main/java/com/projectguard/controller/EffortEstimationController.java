package com.projectguard.controller;

import com.projectguard.dto.effort.EffortEstimationRequest;
import com.projectguard.dto.effort.EffortEstimationResponse;
import com.projectguard.service.EffortEstimationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/effort-estimation")
public class EffortEstimationController {

    private final EffortEstimationService effortEstimationService;

    public EffortEstimationController(EffortEstimationService effortEstimationService) {
        this.effortEstimationService = effortEstimationService;
    }

    /**
     * POST /api/projects/{projectId}/effort-estimation
     * Calculates transparent effort, duration, phase breakdown, and delay factors.
     */
    @PostMapping
    public ResponseEntity<EffortEstimationResponse> calculateEffortEstimation(
            @PathVariable Long projectId,
            @RequestBody(required = false) EffortEstimationRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                effortEstimationService.calculateEffortEstimation(authentication.getName(), projectId, request));
    }

    /**
     * GET /api/projects/{projectId}/effort-estimation
     * Retrieves the latest effort estimation report for the project.
     */
    @GetMapping
    public ResponseEntity<EffortEstimationResponse> getLatestEffortEstimation(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(
                effortEstimationService.getLatestEffortEstimation(authentication.getName(), projectId));
    }
}

