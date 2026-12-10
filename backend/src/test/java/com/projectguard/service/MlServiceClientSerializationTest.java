package com.projectguard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.mldataset.MlDatasetRecordDto;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MlServiceClientSerializationTest {

    private HttpServer server;
    private ObjectMapper objectMapper;
    private MlServiceClient client;
    private AtomicReference<String> capturedPath;
    private AtomicReference<Map<String, Object>> capturedPayload;

    @BeforeEach
    void setUp() throws IOException {
        objectMapper = new ObjectMapper();
        capturedPath = new AtomicReference<>();
        capturedPayload = new AtomicReference<>();

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            String reqBody = new String(reqBytes, StandardCharsets.UTF_8);
            capturedPath.set(exchange.getRequestURI().getPath());
            if (!reqBody.isBlank()) {
                capturedPayload.set(objectMapper.readValue(reqBody, new TypeReference<>() {}));
            }
            byte[] resp = "{\"status\":\"SUCCESS\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();

        client = new MlServiceClient(objectMapper);
        client.setMlServiceUrl("http://127.0.0.1:" + server.getAddress().getPort());
        client.setTimeoutSeconds(5);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private MlDatasetRecordDto buildSampleDto() {
        MlDatasetRecordDto dto = new MlDatasetRecordDto();
        dto.setId(42L);
        dto.setStudentProfileId(101L);
        dto.setProjectId(202L);
        dto.setStudentSkillLevel(3.25);
        dto.setSkillGap(4.5);
        dto.setProjectComplexity("MEDIUM");
        dto.setTeamSize(3);
        dto.setAvailableHoursPerWeek(20.0);
        dto.setTechnologyFamiliarity(3.1);
        dto.setNumberOfRequirements(6);
        dto.setNumberOfFeatures(4);
        dto.setPreviousExperience(1.5);
        dto.setEstimatedEffort(180.0);
        dto.setActualOutcome("FEASIBLE");
        return dto;
    }

    @Test
    void triggerPipeline_serializesSnakeCaseRecordsForPython() {
        MlDatasetRecordDto dto = buildSampleDto();

        Map<String, Object> result = client.triggerPipeline(List.of(dto), 0.20, 42, true);

        assertEquals("SUCCESS", result.get("status"));
        assertEquals("/dataset/pipeline/run", capturedPath.get());

        Map<String, Object> payload = capturedPayload.get();
        assertNotNull(payload);
        assertEquals(0.20, ((Number) payload.get("test_size")).doubleValue(), 1e-6);
        assertEquals(42, ((Number) payload.get("random_state")).intValue());
        assertEquals(true, payload.get("group_by_student"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) payload.get("records");
        assertNotNull(records);
        assertEquals(1, records.size());

        Map<String, Object> rec = records.get(0);
        assertEquals(3.25, ((Number) rec.get("student_skill_level")).doubleValue(), 1e-6);
        assertEquals(4.5, ((Number) rec.get("skill_gap")).doubleValue(), 1e-6);
        assertEquals("MEDIUM", rec.get("project_complexity"));
        assertEquals(3, ((Number) rec.get("team_size")).intValue());
        assertEquals(20.0, ((Number) rec.get("available_hours_per_week")).doubleValue(), 1e-6);
        assertEquals(3.1, ((Number) rec.get("technology_familiarity")).doubleValue(), 1e-6);
        assertEquals(6, ((Number) rec.get("number_of_requirements")).intValue());
        assertEquals(4, ((Number) rec.get("number_of_features")).intValue());
        assertEquals(1.5, ((Number) rec.get("previous_experience")).doubleValue(), 1e-6);
        assertEquals(180.0, ((Number) rec.get("estimated_effort")).doubleValue(), 1e-6);
        assertEquals("FEASIBLE", rec.get("actual_outcome"));
        assertEquals(101, ((Number) rec.get("student_profile_id")).intValue());
        assertEquals(202, ((Number) rec.get("project_id")).intValue());
    }

    @Test
    void triggerModelTraining_serializesSnakeCaseRecordsForPython() {
        MlDatasetRecordDto dto = buildSampleDto();

        Map<String, Object> result = client.triggerModelTraining(List.of(dto), 0.20, null, null);

        assertEquals("SUCCESS", result.get("status"));
        assertEquals("/model/train", capturedPath.get());

        Map<String, Object> payload = capturedPayload.get();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) payload.get("records");
        assertNotNull(records);
        assertEquals(1, records.size());
        assertEquals("FEASIBLE", records.get(0).get("actual_outcome"));
        assertEquals(3.25, ((Number) records.get(0).get("student_skill_level")).doubleValue(), 1e-6);
        assertEquals(101, ((Number) records.get(0).get("student_profile_id")).intValue());
    }

    @Test
    void mlDatasetRecordDto_preservesCamelCaseForRestControllers() throws Exception {
        MlDatasetRecordDto dto = buildSampleDto();
        String json = objectMapper.writeValueAsString(dto);
        assertTrue(json.contains("\"studentSkillLevel\""));
        assertTrue(json.contains("\"availableHoursPerWeek\""));
        assertTrue(json.contains("\"actualOutcome\""));
        assertFalse(json.contains("\"student_skill_level\""));
    }
}

