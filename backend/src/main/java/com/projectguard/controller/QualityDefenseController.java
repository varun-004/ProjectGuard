package com.projectguard.controller;

import com.projectguard.dto.quality.*;
import com.projectguard.service.QualityDefenseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Phase 18 — Project Quality & Defense Preparation Controller.
 */
@RestController
@RequestMapping("/api/projects")
public class QualityDefenseController {

    private final QualityDefenseService qualityDefenseService;

    public QualityDefenseController(QualityDefenseService qualityDefenseService) {
        this.qualityDefenseService = qualityDefenseService;
    }

    @PostMapping("/{projectId}/quality-audit")
    public ResponseEntity<QualityAuditResponse> evaluateQualityAudit(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.evaluateQualityAudit(authentication.getName(), projectId));
    }

    @GetMapping("/{projectId}/quality-audit")
    public ResponseEntity<QualityAuditResponse> getLatestQualityAudit(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.getLatestQualityAudit(authentication.getName(), projectId));
    }

    @PutMapping("/quality-checks/{itemId}")
    public ResponseEntity<QualityAuditResponse> updateQualityCheckItem(
            @PathVariable Long itemId,
            @RequestBody UpdateQualityItemRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.updateManualCheckItem(authentication.getName(), itemId, request));
    }

    @PostMapping("/{projectId}/defense-prep")
    public ResponseEntity<DefensePrepResponse> generateOrGetDefensePrep(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.generateOrGetDefensePrep(authentication.getName(), projectId));
    }

    @GetMapping("/{projectId}/defense-prep")
    public ResponseEntity<DefensePrepResponse> getDefensePrep(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.generateOrGetDefensePrep(authentication.getName(), projectId));
    }

    @PutMapping("/{projectId}/defense-prep/sections")
    public ResponseEntity<DefensePrepResponse> toggleReportSection(
            @PathVariable Long projectId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.toggleReportSection(
                authentication.getName(), projectId, payload.get("sectionKey")));
    }

    @PutMapping("/viva-questions/{questionId}")
    public ResponseEntity<DefensePrepResponse> updateVivaQuestion(
            @PathVariable Long questionId,
            @RequestBody UpdateVivaQuestionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.updateVivaQuestion(
                authentication.getName(), questionId, request));
    }

    @PostMapping("/{projectId}/defense-prep/regenerate")
    public ResponseEntity<DefensePrepResponse> regenerateDefenseQuestions(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.regenerateEnhancedDefenseQuestions(
                authentication.getName(), projectId));
    }

    @PostMapping("/viva-questions/{questionId}/practice")
    public ResponseEntity<VivaPracticeAttemptDto> submitVivaPractice(
            @PathVariable Long questionId,
            @Valid @RequestBody VivaPracticeRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(qualityDefenseService.submitVivaPractice(
                authentication.getName(), questionId, request));
    }
}

