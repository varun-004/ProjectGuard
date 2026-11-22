package com.projectguard.controller;

import com.projectguard.dto.risk.AdminRiskOverviewResponse;
import com.projectguard.dto.risk.EarlyWarningResponse;
import com.projectguard.service.ProjectRiskAnalysisService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/risks")
public class AdminRiskController {

    private final ProjectRiskAnalysisService riskAnalysisService;

    public AdminRiskController(ProjectRiskAnalysisService riskAnalysisService) {
        this.riskAnalysisService = riskAnalysisService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminRiskOverviewResponse> getAdminRiskOverview(Authentication authentication) {
        return ResponseEntity.ok(riskAnalysisService.getAdminRiskOverview(authentication.getName()));
    }
}

