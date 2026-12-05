package com.projectguard.controller;

import com.projectguard.dto.quality.QualityEvaluationResponseDto;
import com.projectguard.dto.quality.QualityScoringConfigDto;
import com.projectguard.service.QualityEvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Phase 22 — Project Quality Evaluation Controller.
 */
@RestController
@RequestMapping("/api")
public class QualityEvaluationController {

    private final QualityEvaluationService qualityEvaluationService;

    public QualityEvaluationController(QualityEvaluationService qualityEvaluationService) {
        this.qualityEvaluationService = qualityEvaluationService;
    }

    @PostMapping("/projects/{projectId}/quality-evaluation")
    public ResponseEntity<QualityEvaluationResponseDto> evaluateQuality(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityEvaluationService.evaluateProjectQuality(authentication.getName(), projectId));
    }

    @GetMapping("/projects/{projectId}/quality-evaluation/history")
    public ResponseEntity<List<QualityEvaluationResponseDto>> getHistory(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityEvaluationService.getEvaluationHistory(authentication.getName(), projectId));
    }

    @GetMapping("/quality-evaluation/config")
    public ResponseEntity<QualityScoringConfigDto> getConfig() {
        return ResponseEntity.ok(qualityEvaluationService.getActiveConfig());
    }

    @PutMapping("/quality-evaluation/config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<QualityScoringConfigDto> updateConfig(
            @Valid @RequestBody QualityScoringConfigDto request,
            Authentication authentication) {
        return ResponseEntity.ok(qualityEvaluationService.updateConfig(authentication.getName(), request));
    }
}

