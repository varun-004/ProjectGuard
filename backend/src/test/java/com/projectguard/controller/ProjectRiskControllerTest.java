package com.projectguard.controller;

import com.projectguard.dto.risk.*;
import com.projectguard.entity.enums.RiskCategory;
import com.projectguard.entity.enums.RiskSeverity;
import com.projectguard.service.ProjectRiskAnalysisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectRiskControllerTest {

    @Mock private ProjectRiskAnalysisService riskAnalysisService;
    @Mock private Authentication authentication;

    @InjectMocks
    private ProjectRiskController controller;

    @BeforeEach
    void setUp() {
        when(authentication.getName()).thenReturn("student1@test.com");
    }

    @Test
    void testTriggerRiskAssessment_ReturnsOk() {
        RiskAssessmentResponse res = new RiskAssessmentResponse();
        res.setProjectId(100L);
        res.setOverallRiskScore(62.5);
        res.setRiskLevel(RiskSeverity.HIGH);
        res.setAssessmentType("RULE_BASED");

        when(riskAnalysisService.assessProjectRisk("student1@test.com", 100L)).thenReturn(res);

        ResponseEntity<RiskAssessmentResponse> response = controller.triggerRiskAssessment(100L, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(62.5, response.getBody().getOverallRiskScore());
        assertEquals(RiskSeverity.HIGH, response.getBody().getRiskLevel());
    }

    @Test
    void testGetProjectRisks_ReturnsOk() {
        ProjectRiskResponse risk = new ProjectRiskResponse();
        risk.setId(1L);
        risk.setTitle("Milestone Delay");
        risk.setCategory(RiskCategory.SCHEDULE);

        when(riskAnalysisService.getProjectRisks("student1@test.com", 100L, null, null)).thenReturn(List.of(risk));

        ResponseEntity<List<ProjectRiskResponse>> response = controller.getProjectRisks(100L, null, null, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("Milestone Delay", response.getBody().get(0).getTitle());
    }

    @Test
    void testAcknowledgeAndResolveEarlyWarning_ReturnsOk() {
        EarlyWarningResponse res = new EarlyWarningResponse();
        res.setId(5L);
        res.setIsAcknowledged(true);

        when(riskAnalysisService.acknowledgeEarlyWarning("student1@test.com", 5L)).thenReturn(res);

        ResponseEntity<EarlyWarningResponse> response = controller.acknowledgeEarlyWarning(5L, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().getIsAcknowledged());
    }

    @Test
    void testCreateCustomMitigationAction_ReturnsCreated() {
        MitigationActionResponse res = new MitigationActionResponse();
        res.setId(12L);
        res.setActionTitle("Seek mentor assistance");

        when(riskAnalysisService.createCustomMitigationAction(eq("student1@test.com"), eq(1L), any(MitigationActionRequest.class))).thenReturn(res);

        MitigationActionRequest req = new MitigationActionRequest();
        req.setActionTitle("Seek mentor assistance");

        ResponseEntity<MitigationActionResponse> response = controller.createCustomMitigationAction(1L, req, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(12L, response.getBody().getId());
    }
}

