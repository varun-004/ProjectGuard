package com.projectguard.controller;

import com.projectguard.dto.learning.*;
import com.projectguard.service.LearningAssistantService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Phase 17 — Intelligent Learning Assistant Controller.
 */
@RestController
@RequestMapping("/api/learning-assistant")
public class LearningAssistantController {

    private final LearningAssistantService learningService;

    public LearningAssistantController(LearningAssistantService learningService) {
        this.learningService = learningService;
    }

    @PostMapping("/paths")
    public ResponseEntity<LearningPathResponse> generateLearningPath(
            @RequestBody(required = false) GenerateLearningPathRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(learningService.generateLearningPath(authentication.getName(), request));
    }

    @GetMapping("/paths")
    public ResponseEntity<List<LearningPathResponse>> getMyLearningPaths(Authentication authentication) {
        return ResponseEntity.ok(learningService.getMyLearningPaths(authentication.getName()));
    }

    @GetMapping("/paths/{pathId}")
    public ResponseEntity<LearningPathResponse> getLearningPath(
            @PathVariable Long pathId,
            Authentication authentication) {
        return ResponseEntity.ok(learningService.getLearningPath(authentication.getName(), pathId));
    }

    @PostMapping("/paths/{pathId}/adapt")
    public ResponseEntity<LearningPathResponse> adaptLearningPath(
            @PathVariable Long pathId,
            Authentication authentication) {
        return ResponseEntity.ok(learningService.adaptLearningPath(authentication.getName(), pathId));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<LearningPathResponse> updateItemProgress(
            @PathVariable Long itemId,
            @RequestBody UpdateLearningItemRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(learningService.updateLearningItemProgress(
                authentication.getName(), itemId, request));
    }
}

