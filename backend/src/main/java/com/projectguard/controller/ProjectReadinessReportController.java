package com.projectguard.controller;

import com.projectguard.dto.readiness.ProjectReadinessReportDto;
import com.projectguard.dto.readiness.ReadinessComparisonDto;
import com.projectguard.dto.readiness.ReadinessReportConfigDto;
import com.projectguard.service.ProjectReadinessReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Phase 24 — Unified Project Readiness Report Controller.
 */
@RestController
@RequestMapping("/api")
public class ProjectReadinessReportController {

    private final ProjectReadinessReportService readinessService;

    public ProjectReadinessReportController(ProjectReadinessReportService readinessService) {
        this.readinessService = readinessService;
    }

    @PostMapping("/projects/{projectId}/readiness-reports")
    public ResponseEntity<ProjectReadinessReportDto> generateReport(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(readinessService.generateReport(authentication.getName(), projectId));
    }

    @GetMapping("/projects/{projectId}/readiness-reports/history")
    public ResponseEntity<List<ProjectReadinessReportDto>> getHistory(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(readinessService.getReportHistory(authentication.getName(), projectId));
    }

    @GetMapping("/projects/{projectId}/readiness-reports/compare")
    public ResponseEntity<ReadinessComparisonDto> compareReports(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(readinessService.compareReports(authentication.getName(), projectId));
    }

    @GetMapping("/readiness-reports/{reportId}")
    public ResponseEntity<ProjectReadinessReportDto> getReportById(
            @PathVariable Long reportId,
            Authentication authentication) {
        return ResponseEntity.ok(readinessService.getReportById(authentication.getName(), reportId));
    }

    @GetMapping("/readiness-reports/{reportId}/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable Long reportId,
            Authentication authentication) {
        byte[] pdf = readinessService.exportReportPdf(authentication.getName(), reportId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"projectguard-readiness-" + reportId + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/readiness-reports/config")
    public ResponseEntity<ReadinessReportConfigDto> getConfig() {
        return ResponseEntity.ok(readinessService.getActiveConfig());
    }

    @PutMapping("/readiness-reports/config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReadinessReportConfigDto> updateConfig(
            @RequestBody ReadinessReportConfigDto request,
            Authentication authentication) {
        return ResponseEntity.ok(readinessService.updateConfig(authentication.getName(), request));
    }
}

