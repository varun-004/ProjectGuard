package com.projectguard.controller;

import com.projectguard.dto.change.*;
import com.projectguard.service.ChangeImpactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Phase 20 — Project Change & Impact Analysis Controller.
 */
@RestController
@RequestMapping("/api")
public class ChangeImpactController {

    private final ChangeImpactService changeImpactService;

    public ChangeImpactController(ChangeImpactService changeImpactService) {
        this.changeImpactService = changeImpactService;
    }

    @GetMapping("/projects/{projectId}/changes/requirements")
    public ResponseEntity<List<ProjectRequirementDto>> getEffectiveRequirements(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.getEffectiveRequirements(authentication.getName(), projectId));
    }

    @PostMapping("/changes")
    public ResponseEntity<ChangeImpactResponseDto> submitChangeRequest(
            @Valid @RequestBody SubmitChangeRequestDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(changeImpactService.submitChangeRequest(authentication.getName(), request));
    }

    @GetMapping("/projects/{projectId}/changes")
    public ResponseEntity<List<ChangeImpactResponseDto>> getProjectChanges(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.getProjectChanges(authentication.getName(), projectId));
    }

    @GetMapping("/changes/{changeId}")
    public ResponseEntity<ChangeImpactResponseDto> getChangeDetails(
            @PathVariable Long changeId,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.getChangeDetails(authentication.getName(), changeId));
    }

    @PutMapping("/changes/{changeId}/review")
    public ResponseEntity<ChangeImpactResponseDto> reviewChangeRequest(
            @PathVariable Long changeId,
            @Valid @RequestBody ReviewChangeRequestDto request,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.reviewChangeRequest(authentication.getName(), changeId, request));
    }

    @PostMapping("/changes/{changeId}/apply")
    public ResponseEntity<ChangeImpactResponseDto> applyApprovedChange(
            @PathVariable Long changeId,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.applyApprovedChangeToPlanning(authentication.getName(), changeId));
    }

    @GetMapping("/projects/{projectId}/changes/history")
    public ResponseEntity<List<RequirementVersionHistoryDto>> getProjectChangeHistory(
            @PathVariable Long projectId,
            Authentication authentication) {
        return ResponseEntity.ok(changeImpactService.getProjectChangeHistory(authentication.getName(), projectId));
    }
}

