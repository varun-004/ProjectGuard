package com.projectguard.controller;

import com.projectguard.dto.change.ProjectRequirementDto;
import com.projectguard.dto.traceability.*;
import com.projectguard.service.TraceabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Phase 21 — Requirement-Design-Implementation-Test Traceability Controller.
 */
@RestController
@RequestMapping("/api")
public class TraceabilityController {

    private final TraceabilityService traceabilityService;

    public TraceabilityController(TraceabilityService traceabilityService) {
        this.traceabilityService = traceabilityService;
    }

    @GetMapping("/projects/{projectId}/traceability")
    public ResponseEntity<TraceabilitySummaryResponse> getTraceabilitySummary(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(traceabilityService.getTraceabilitySummary(authentication.getName(), projectId));
    }

    @PostMapping("/projects/{projectId}/traceability/requirements")
    public ResponseEntity<ProjectRequirementDto> createRequirement(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateRequirementRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(traceabilityService.createRequirement(authentication.getName(), projectId, request));
    }

    @PostMapping("/projects/{projectId}/traceability/designs")
    public ResponseEntity<DesignItemDto> createDesignItem(
            @PathVariable Long projectId,
            @Valid @RequestBody DesignItemDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(traceabilityService.createDesignItem(authentication.getName(), projectId, request));
    }

    @PostMapping("/projects/{projectId}/traceability/implementations")
    public ResponseEntity<ImplItemDto> createImplItem(
            @PathVariable Long projectId,
            @Valid @RequestBody ImplItemDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(traceabilityService.createImplItem(authentication.getName(), projectId, request));
    }

    @PostMapping("/projects/{projectId}/traceability/tests")
    public ResponseEntity<TestItemDto> createTestItem(
            @PathVariable Long projectId,
            @Valid @RequestBody TestItemDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(traceabilityService.createTestItem(authentication.getName(), projectId, request));
    }

    @PutMapping("/traceability/tests/{testItemId}/status")
    public ResponseEntity<TestItemDto> updateTestStatus(
            @PathVariable Long testItemId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        return ResponseEntity.ok(traceabilityService.updateTestExecutionStatus(
                authentication.getName(), testItemId, payload.get("executionStatus")));
    }

    @PostMapping("/projects/{projectId}/traceability/links")
    public ResponseEntity<TraceabilityLinkDto> createLink(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateTraceabilityLinkRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(traceabilityService.createLink(authentication.getName(), projectId, request));
    }

    @PutMapping("/traceability/links/{linkId}/verify")
    public ResponseEntity<TraceabilityLinkDto> verifyLink(
            @PathVariable Long linkId,
            @RequestParam(defaultValue = "true") boolean verified,
            Authentication authentication) {
        return ResponseEntity.ok(traceabilityService.verifyLink(authentication.getName(), linkId, verified));
    }

    @DeleteMapping("/traceability/links/{linkId}")
    public ResponseEntity<Void> deleteLink(
            @PathVariable Long linkId,
            Authentication authentication) {
        traceabilityService.deleteLink(authentication.getName(), linkId);
        return ResponseEntity.noContent().build();
    }
}

