package com.projectguard.controller;

import com.projectguard.dto.risk.*;
import com.projectguard.service.ProjectRiskAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProjectRiskController {

    private final ProjectRiskAnalysisService riskAnalysisService;

    public ProjectRiskController(ProjectRiskAnalysisService riskAnalysisService) {
        this.riskAnalysisService = riskAnalysisService;
    }

    // ─── Risk Assessment ───────────────────────────────────────────────────────

    @PostMapping("/projects/{projectId}/risk-assessment")
    public ResponseEntity<RiskAssessmentResponse> triggerRiskAssessment(
            @PathVariable Long projectId,
            Authentication authentication) {
        RiskAssessmentResponse response = riskAnalysisService.assessProjectRisk(authentication.getName(), projectId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/projects/{projectId}/risk-score")
    public ResponseEntity<RiskAssessmentResponse> getLatestRiskScore(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.getLatestRiskAssessment(authentication.getName(), projectId));
    }

    @GetMapping("/projects/{projectId}/risks")
    public ResponseEntity<List<ProjectRiskResponse>> getProjectRisks(
            @PathVariable Long projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.getProjectRisks(authentication.getName(), projectId, status, category));
    }

    // ─── Early Warnings ────────────────────────────────────────────────────────

    @GetMapping("/projects/{projectId}/early-warnings")
    public ResponseEntity<List<EarlyWarningResponse>> getEarlyWarnings(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.getProjectEarlyWarnings(authentication.getName(), projectId));
    }

    @PutMapping("/early-warnings/{warningId}/acknowledge")
    public ResponseEntity<EarlyWarningResponse> acknowledgeEarlyWarning(
            @PathVariable Long warningId,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.acknowledgeEarlyWarning(authentication.getName(), warningId));
    }

    @PutMapping("/early-warnings/{warningId}/resolve")
    public ResponseEntity<EarlyWarningResponse> resolveEarlyWarning(
            @PathVariable Long warningId,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.resolveEarlyWarning(authentication.getName(), warningId));
    }

    // ─── Mitigation Actions ────────────────────────────────────────────────────

    @GetMapping("/projects/{projectId}/mitigation-actions")
    public ResponseEntity<List<MitigationActionResponse>> getMitigationActions(
            @PathVariable Long projectId,
            @RequestParam(required = false) String status,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.getMitigationActions(authentication.getName(), projectId, status));
    }

    @PostMapping("/risks/{riskId}/mitigation-actions")
    public ResponseEntity<MitigationActionResponse> createCustomMitigationAction(
            @PathVariable Long riskId,
            @Valid @RequestBody MitigationActionRequest request,
            Authentication authentication) {
        MitigationActionResponse response = riskAnalysisService.createCustomMitigationAction(authentication.getName(), riskId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/mitigation-actions/{actionId}")
    public ResponseEntity<MitigationActionResponse> updateMitigationAction(
            @PathVariable Long actionId,
            @Valid @RequestBody MitigationActionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.updateMitigationAction(authentication.getName(), actionId, request));
    }
}

