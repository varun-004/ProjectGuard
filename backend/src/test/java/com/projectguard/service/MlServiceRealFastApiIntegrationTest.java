package com.projectguard.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectguard.dto.mldataset.MlDatasetRecordDto;
import com.projectguard.dto.mldataset.MlPythonDatasetRecordPayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Field;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Item 5.1 Integration Test:
 * 1. Verifies an explicit @JsonProperty-annotated Python payload DTO maps MlDatasetRecordDto
 *    into exact snake_case keys expected by ml-service/app/dataset_validator.py while keeping
 *    frontend REST DTO fields camelCase.
 * 2. Starts a real FastAPI uvicorn process on an ephemeral port using isolated @TempDir storage,
 *    serializes real Java payloads with Spring Boot's ObjectMapper, and tests /dataset/validate,
 *    /dataset/pipeline/run, and /model/train end-to-end with clearly marked TEST records.
 */
@SpringBootTest
class MlServiceRealFastApiIntegrationTest {

    private static final List<String> REQUIRED_PYTHON_VALIDATOR_KEYS = List.of(
            "student_skill_level",
            "skill_gap",
            "project_complexity",
            "team_size",
            "available_hours_per_week",
            "technology_familiarity",
            "number_of_requirements",
            "number_of_features",
            "previous_experience",
            "estimated_effort",
            "actual_outcome"
    );

    @Autowired
    private ObjectMapper objectMapper;

    private List<MlDatasetRecordDto> buildSyntheticTestRecords() {
        List<MlDatasetRecordDto> list = new ArrayList<>();
        String[] complexities = {"EASY", "MEDIUM", "HARD"};
        for (int i = 0; i < 12; i++) {
            MlDatasetRecordDto dto = new MlDatasetRecordDto();
            dto.setId(9000L + i);
            dto.setStudentProfileId(9100L + (i / 2)); // 6 distinct synthetic student groups
            dto.setProjectId(9200L + i);
            dto.setStudentName("test_student_" + (i / 2));
            dto.setProjectTitle("TEST Synthetic Project #" + i);

            boolean feasible = (i % 2 == 0);
            dto.setStudentSkillLevel(feasible ? 3.25 : 1.50);
            dto.setSkillGap(feasible ? 3.5 : 16.0);
            dto.setProjectComplexity(complexities[i % complexities.length]);
            dto.setTeamSize(feasible ? 3 : 1);
            dto.setAvailableHoursPerWeek(feasible ? 18.0 : 6.0);
            dto.setTechnologyFamiliarity(feasible ? 3.10 : 1.40);
            dto.setNumberOfRequirements(5 + (i % 4));
            dto.setNumberOfFeatures(4 + (i % 3));
            dto.setPreviousExperience(feasible ? 1.5 : 0.0);
            dto.setEstimatedEffort(feasible ? 140.0 : 260.0);
            dto.setActualOutcome(feasible ? "FEASIBLE" : "NOT_FEASIBLE");
            dto.setOutcomeStatus(dto.getActualOutcome());
            dto.setValidationStatus("VALIDATED");
            dto.setLabelEvidence("TEST ONLY — synthetic 5.1 integration test record #" + i);
            list.add(dto);
        }
        return list;
    }

    private int findFreePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private Path resolveMlServiceDir() {
        Path direct = Path.of("..", "ml-service").toAbsolutePath().normalize();
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path sameLevel = Path.of("ml-service").toAbsolutePath().normalize();
        if (Files.isDirectory(sameLevel)) {
            return sameLevel;
        }
        throw new IllegalStateException("Could not locate ml-service directory from " + Path.of("").toAbsolutePath());
    }

    private Process startRealFastApi(Path mlServiceDir, int port, Path dataDir, Path modelsDir) throws Exception {
        Path pythonExe = mlServiceDir.resolve(".venv312").resolve("Scripts").resolve("python.exe");
        if (!Files.exists(pythonExe)) {
            pythonExe = Path.of("python");
        }
        ProcessBuilder pb = new ProcessBuilder(
                pythonExe.toString(),
                "-m", "uvicorn",
                "app.main:app",
                "--host", "127.0.0.1",
                "--port", String.valueOf(port)
        );
        pb.directory(mlServiceDir.toFile());
        pb.redirectErrorStream(true);
        Map<String, String> env = pb.environment();
        env.put("PROJECTGUARD_ML_DATA_DIR", dataDir.toAbsolutePath().toString());
        env.put("PROJECTGUARD_ML_MODELS_DIR", modelsDir.toAbsolutePath().toString());
        Process proc = pb.start();

        HttpClient http = HttpClient.newHttpClient();
        String healthUrl = "http://127.0.0.1:" + port + "/health";
        long deadline = System.currentTimeMillis() + 25_000L;
        Exception lastErr = null;
        while (System.currentTimeMillis() < deadline) {
            if (!proc.isAlive()) {
                String out = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("FastAPI uvicorn exited early with code " + proc.exitValue() + ": " + out);
            }
            try {
                HttpResponse<String> res = http.send(
                        HttpRequest.newBuilder().uri(URI.create(healthUrl)).timeout(Duration.ofSeconds(2)).GET().build(),
                        HttpResponse.BodyHandlers.ofString()
                );
                if (res.statusCode() == 200) {
                    return proc;
                }
            } catch (Exception e) {
                lastErr = e;
            }
            Thread.sleep(250);
        }
        proc.destroyForcibly();
        throw new IllegalStateException("FastAPI uvicorn failed to become healthy on port " + port, lastErr);
    }

    @Test
    void explicitJsonPropertyMappingDto_serializesAllValidatorFieldsAndPreservesRestCamelCase() throws Exception {
        Class<MlPythonDatasetRecordPayload> payloadClass = MlPythonDatasetRecordPayload.class;

        Set<String> declaredJsonKeys = new HashSet<>();
        for (Field f : payloadClass.getDeclaredFields()) {
            JsonProperty jp = f.getAnnotation(JsonProperty.class);
            if (jp != null) {
                declaredJsonKeys.add(jp.value());
            }
        }
        for (String requiredKey : REQUIRED_PYTHON_VALIDATOR_KEYS) {
            assertTrue(declaredJsonKeys.contains(requiredKey),
                    "Dedicated Python payload DTO must declare @JsonProperty(\"" + requiredKey + "\")");
        }
        assertTrue(declaredJsonKeys.contains("student_profile_id"));
        assertTrue(declaredJsonKeys.contains("project_id"));

        MlDatasetRecordDto source = buildSyntheticTestRecords().get(0);
        MlPythonDatasetRecordPayload mapped = MlPythonDatasetRecordPayload.fromDto(source);

        String pythonJson = objectMapper.writeValueAsString(mapped);
        Map<String, Object> parsedPython = objectMapper.readValue(pythonJson, new TypeReference<>() {});
        for (String requiredKey : REQUIRED_PYTHON_VALIDATOR_KEYS) {
            assertNotNull(parsedPython.get(requiredKey), "Serialized Python payload missing or null for " + requiredKey);
        }
        assertEquals(3.25, ((Number) parsedPython.get("student_skill_level")).doubleValue(), 1e-6);
        assertEquals(3.5, ((Number) parsedPython.get("skill_gap")).doubleValue(), 1e-6);
        assertEquals("EASY", parsedPython.get("project_complexity"));
        assertEquals(3, ((Number) parsedPython.get("team_size")).intValue());
        assertEquals(18.0, ((Number) parsedPython.get("available_hours_per_week")).doubleValue(), 1e-6);
        assertEquals(3.10, ((Number) parsedPython.get("technology_familiarity")).doubleValue(), 1e-6);
        assertEquals(5, ((Number) parsedPython.get("number_of_requirements")).intValue());
        assertEquals(4, ((Number) parsedPython.get("number_of_features")).intValue());
        assertEquals(1.5, ((Number) parsedPython.get("previous_experience")).doubleValue(), 1e-6);
        assertEquals(140.0, ((Number) parsedPython.get("estimated_effort")).doubleValue(), 1e-6);
        assertEquals("FEASIBLE", parsedPython.get("actual_outcome"));
        assertEquals(9100L, ((Number) parsedPython.get("student_profile_id")).longValue());
        assertEquals(9200L, ((Number) parsedPython.get("project_id")).longValue());

        // Frontend-facing REST DTO must keep camelCase
        String restJson = objectMapper.writeValueAsString(source);
        Map<String, Object> parsedRest = objectMapper.readValue(restJson, new TypeReference<>() {});
        assertTrue(parsedRest.containsKey("studentSkillLevel"));
        assertFalse(parsedRest.containsKey("student_skill_level"));
    }

    @Test
    void mlServiceClient_sendsJavaSerializedTestRecordsToRealFastApiPipelineEndToEnd(@TempDir Path tempDir) throws Exception {
        Path mlServiceDir = resolveMlServiceDir();
        Path dataDir = Files.createDirectories(tempDir.resolve("data"));
        Path modelsDir = Files.createDirectories(tempDir.resolve("models"));
        int port = findFreePort();

        Process proc = startRealFastApi(mlServiceDir, port, dataDir, modelsDir);
        try {
            String baseUrl = "http://127.0.0.1:" + port;
            MlServiceClient client = new MlServiceClient(objectMapper);
            client.setMlServiceUrl(baseUrl);
            client.setTimeoutSeconds(20);

            List<MlDatasetRecordDto> testRecords = buildSyntheticTestRecords();

            // 1. Direct ObjectMapper payload validation against real FastAPI /dataset/validate
            List<MlPythonDatasetRecordPayload> mappedList = MlPythonDatasetRecordPayload.fromDtoList(testRecords);
            Map<String, Object> validateBody = Map.of(
                    "records", mappedList,
                    "test_size", 0.20,
                    "random_state", 42,
                    "group_by_student", true
            );
            String validateJson = objectMapper.writeValueAsString(validateBody);
            HttpResponse<String> validateResp = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .build()
                    .send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + "/dataset/validate"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(validateJson))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, validateResp.statusCode(), "FastAPI /dataset/validate returned " + validateResp.body());
            Map<String, Object> valSummary = objectMapper.readValue(validateResp.body(), new TypeReference<>() {});
            assertEquals(12, ((Number) valSummary.get("total_records")).intValue());
            assertEquals(12, ((Number) valSummary.get("valid_records")).intValue());
            assertEquals(0, ((Number) valSummary.get("invalid_records")).intValue());
            assertEquals(6, ((Number) valSummary.get("feasible_count")).intValue());
            assertEquals(6, ((Number) valSummary.get("not_feasible_count")).intValue());

            // 2. End-to-end MlServiceClient.triggerPipeline against real FastAPI /dataset/pipeline/run
            Map<String, Object> pipelineResponse = client.triggerPipeline(testRecords, 0.20, 42, true);
            assertEquals("SUCCESS", pipelineResponse.get("status"));

            @SuppressWarnings("unchecked")
            Map<String, Object> pipelineResult = (Map<String, Object>) pipelineResponse.get("pipelineResult");
            assertNotNull(pipelineResult);
            assertEquals("SUCCESS", pipelineResult.get("status"));
            assertEquals(true, pipelineResult.get("training_ready"));
            assertEquals(12, ((Number) pipelineResult.get("total_records")).intValue());

            @SuppressWarnings("unchecked")
            Map<String, Object> files = (Map<String, Object>) pipelineResult.get("files");
            assertNotNull(files);
            Path exportedDataset = Path.of(String.valueOf(files.get("dataset_csv"))).toAbsolutePath().normalize();
            Path exportedTrain = Path.of(String.valueOf(files.get("train_csv"))).toAbsolutePath().normalize();
            Path exportedTest = Path.of(String.valueOf(files.get("test_csv"))).toAbsolutePath().normalize();

            assertTrue(exportedDataset.startsWith(dataDir.toAbsolutePath().normalize()),
                    "Pipeline must export strictly into isolated test data directory, got: " + exportedDataset);
            assertTrue(Files.exists(exportedDataset));
            assertTrue(Files.exists(exportedTrain));
            assertTrue(Files.exists(exportedTest));

            List<String> csvLines = Files.readAllLines(exportedDataset, StandardCharsets.UTF_8);
            assertEquals(13, csvLines.size(), "Expected header + 12 valid TEST records in exported CSV");
            assertEquals(
                    "student_skill_level,skill_gap,project_complexity,team_size,available_hours_per_week,technology_familiarity,number_of_requirements,number_of_features,previous_experience,estimated_effort,actual_outcome",
                    csvLines.get(0)
            );
            assertTrue(csvLines.get(1).startsWith("3.25,3.5,EASY,3,18.0,3.1,5,4,1.5,140.0,FEASIBLE"),
                    "Unexpected serialized row 1 in exported CSV: " + csvLines.get(1));

            // 3. Also verify triggerModelTraining receives all 12 records non-null (still respects 50-record gate -> TRAINING_BLOCKED)
            Map<String, Object> trainResp = client.triggerModelTraining(testRecords, 0.20, null, null);
            assertEquals("TRAINING_BLOCKED", trainResp.get("status"));
            assertEquals(12, ((Number) trainResp.get("available_records")).intValue());
            assertEquals(50, ((Number) trainResp.get("required_records")).intValue());
        } finally {
            proc.destroy();
            if (proc.isAlive()) {
                proc.destroyForcibly();
            }
        }
    }
}

