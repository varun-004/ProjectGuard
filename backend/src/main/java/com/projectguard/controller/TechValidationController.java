package com.projectguard.controller;

import com.projectguard.dto.techvalidation.TechValidationRequest;
import com.projectguard.dto.techvalidation.TechValidationResponse;
import com.projectguard.service.TechStackValidationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/tech-validation")
public class TechValidationController {

    private final TechStackValidationService techStackValidationService;

    public TechValidationController(TechStackValidationService techStackValidationService) {
        this.techStackValidationService = techStackValidationService;
    }

    /**
     * POST /api/projects/{projectId}/tech-validation
     * Validates the project's selected technologies against domain, complexity,
     * cross-stack compatibility, and student skill proficiency.
     */
    @PostMapping
    public ResponseEntity<TechValidationResponse> validateTechStack(
            @PathVariable Long projectId,
            @RequestBody(required = false) TechValidationRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                techStackValidationService.validateProjectTechStack(authentication.getName(), projectId, request));
    }

    /**
     * GET /api/projects/{projectId}/tech-validation
     * Retrieves the latest technology validation report for the project.
     */
    @GetMapping
    public ResponseEntity<TechValidationResponse> getLatestTechValidation(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(
                techStackValidationService.getLatestTechValidation(authentication.getName(), projectId));
    }
}

