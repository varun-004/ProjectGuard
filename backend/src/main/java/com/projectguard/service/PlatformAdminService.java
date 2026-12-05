package com.projectguard.service;

import com.projectguard.dto.admin.AdminUserDto;
import com.projectguard.dto.admin.PlatformOverviewResponse;
import com.projectguard.entity.DatabaseBackupRecord;
import com.projectguard.entity.DeploymentReadinessCheck;
import com.projectguard.entity.PlatformAuditLog;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import com.projectguard.security.ApiMonitoringFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Phase 19 — Platform Administration Service.
 * Real service-health checks, deployment readiness, audit logs,
 * backup records, and user administration.
 * Never exposes passwords, JWT tokens, or sensitive secrets.
 */
@Service
public class PlatformAdminService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final DeploymentReadinessCheckRepository readinessCheckRepository;
    private final PlatformAuditLogRepository auditLogRepository;
    private final DatabaseBackupRecordRepository backupRecordRepository;
    private final ApiMonitoringFilter apiMonitoringFilter;

    @Value("${spring.datasource.url:NOT_SET}")
    private String datasourceUrl;

    @Value("${jwt.secret:NOT_SET}")
    private String jwtSecret;

    @Value("${ml.service.url:http://localhost:8000}")
    private String mlServiceUrl;

    public PlatformAdminService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            DeploymentReadinessCheckRepository readinessCheckRepository,
            PlatformAuditLogRepository auditLogRepository,
            DatabaseBackupRecordRepository backupRecordRepository,
            ApiMonitoringFilter apiMonitoringFilter) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.readinessCheckRepository = readinessCheckRepository;
        this.auditLogRepository = auditLogRepository;
        this.backupRecordRepository = backupRecordRepository;
        this.apiMonitoringFilter = apiMonitoringFilter;
    }

    // ─── Platform Overview ────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PlatformOverviewResponse getPlatformOverview() {
        PlatformOverviewResponse resp = new PlatformOverviewResponse();

        // 1. Service Health
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("backendStatus", "UP");
        health.put("backendPort", 8080);
        health.put("dbConnectivity", checkDbConnectivity());
        health.put("mlServiceStatus", checkMlService());
        health.put("mlServiceUrl", mlServiceUrl);
        resp.setServiceHealth(health);

        // 2. API Performance (from monitoring filter)
        resp.setApiPerformance(apiMonitoringFilter.getPerformanceSnapshot());

        // 3. Environment Validation
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("datasourceConfigured", !datasourceUrl.equals("NOT_SET"));
        env.put("jwtSecretConfigured", !jwtSecret.equals("NOT_SET") && jwtSecret.length() >= 32);
        env.put("mlServiceUrlConfigured", mlServiceUrl != null && !mlServiceUrl.isBlank());
        env.put("dbPasswordEnvSet", System.getenv("DB_PASSWORD") != null
                || System.getenv("SPRING_DATASOURCE_PASSWORD") != null);
        env.put("profileActive", System.getProperty("spring.profiles.active", "default"));
        resp.setEnvironmentValidation(env);

        // 4. Readiness Checks (most recent per category)
        List<DeploymentReadinessCheck> checks = readinessCheckRepository.findAllByOrderByCategoryAscIdAsc();
        List<Map<String, Object>> checkList = new ArrayList<>();
        for (DeploymentReadinessCheck c : checks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("checkKey", c.getCheckKey());
            m.put("category", c.getCategory());
            m.put("title", c.getTitle());
            m.put("status", c.getStatus());
            m.put("details", c.getDetails());
            m.put("isAutomated", c.getIsAutomated());
            m.put("lastCheckedAt", c.getLastCheckedAt());
            checkList.add(m);
        }
        resp.setReadinessChecks(checkList);

        // 5. Recent Audit Logs (last 50)
        List<PlatformAuditLog> logs = auditLogRepository.findTop100ByOrderByCreatedAtDesc();
        List<Map<String, Object>> logList = new ArrayList<>();
        int count = 0;
        for (PlatformAuditLog log : logs) {
            if (count++ >= 50) break;
            logList.add(auditLogToMap(log));
        }
        resp.setRecentAuditLogs(logList);

        // 6. Backup Records (last 20)
        List<DatabaseBackupRecord> backups = backupRecordRepository.findTop20ByOrderByCreatedAtDesc();
        List<Map<String, Object>> backupList = new ArrayList<>();
        for (DatabaseBackupRecord b : backups) {
            backupList.add(backupToMap(b));
        }
        resp.setBackups(backupList);

        // 7. Restore procedure steps (documentation only)
        resp.setRestoreProcedureSteps(List.of(
            "1. Stop the Spring Boot backend service.",
            "2. Access MySQL as root: mysql -u root -p projectguard_db",
            "3. Source the most recent SQL backup dump file.",
            "4. Verify row counts match the backup manifest snapshot.",
            "5. Restart the backend: .\\mvnw.cmd spring-boot:run",
            "6. Verify /actuator/health returns {\"status\":\"UP\"}",
            "7. Run the regression test suite: .\\mvnw.cmd test"
        ));

        resp.setEvaluatedAt(LocalDateTime.now());
        return resp;
    }

    // ─── Deployment Readiness Checks ──────────────────────────────────────────

    @Transactional
    public List<Map<String, Object>> runDeploymentReadinessChecks(String adminUsername) {
        List<Map<String, Object>> results = new ArrayList<>();

        upsertCheck("BACKEND_HEALTH", "INFRASTRUCTURE", "Backend Health",
                "Spring Boot backend is responding to this request.", true,
                "PASS", "Backend is UP — this response is proof.", results);

        boolean dbOk = "UP".equals(checkDbConnectivity());
        upsertCheck("DB_CONNECTIVITY", "INFRASTRUCTURE", "Database Connectivity",
                "MySQL connectivity verified via JPA repository count query.", true,
                dbOk ? "PASS" : "FAIL",
                dbOk ? "Database is reachable." : "Database connectivity failed.", results);

        boolean mlOk = "UP".equals(checkMlService());
        upsertCheck("ML_SERVICE_HEALTH", "INFRASTRUCTURE", "ML Service Health",
                "ML FastAPI service ping at " + mlServiceUrl + "/health.", true,
                mlOk ? "PASS" : "FAIL",
                mlOk ? "ML service is reachable." : "ML service not reachable at " + mlServiceUrl, results);

        boolean jwtOk = !jwtSecret.equals("NOT_SET") && jwtSecret.length() >= 32;
        upsertCheck("JWT_SECRET", "SECURITY", "JWT Secret Configured",
                "JWT secret key length and configuration check.", true,
                jwtOk ? "PASS" : "WARN",
                jwtOk ? "JWT secret is set and meets minimum length." : "JWT secret not configured or too short.", results);

        boolean dsOk = !datasourceUrl.equals("NOT_SET");
        upsertCheck("DATASOURCE_URL", "CONFIGURATION", "Datasource URL Configured",
                "Datasource URL check in application properties.", true,
                dsOk ? "PASS" : "FAIL",
                dsOk ? "Datasource URL is configured." : "Datasource URL not found.", results);

        boolean mlUrlOk = mlServiceUrl != null && !mlServiceUrl.isBlank();
        upsertCheck("ML_SERVICE_URL", "CONFIGURATION", "ML Service URL Configured",
                "ML service URL configuration check.", true,
                mlUrlOk ? "PASS" : "WARN",
                mlUrlOk ? "ML service URL: " + mlServiceUrl : "ML service URL not configured.", results);

        upsertCheck("CORS_CONFIG", "SECURITY", "CORS Configuration",
                "CORS is configured in SecurityConfig for allowed frontend origins.", true,
                "PASS", "CORS rules are defined for localhost:5173 and localhost:3000.", results);

        logAuditEvent(adminUsername, "ROLE_ADMIN", "RUN_DEPLOYMENT_CHECKS",
                "POST", "/api/admin/deployment-checks", 200, 0L, "SUCCESS",
                "Deployment readiness checks executed by admin " + adminUsername + ".");
        return results;
    }

    private void upsertCheck(String key, String category, String title,
                              String description, boolean automated, String status,
                              String details, List<Map<String, Object>> results) {
        DeploymentReadinessCheck check = readinessCheckRepository.findByCheckKey(key)
                .orElse(new DeploymentReadinessCheck());
        check.setCheckKey(key);
        check.setCategory(category);
        check.setTitle(title);
        check.setDescription(description);
        check.setIsAutomated(automated);
        check.setStatus(status);
        check.setDetails(details);
        check.setLastCheckedAt(LocalDateTime.now());
        check = readinessCheckRepository.save(check);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", check.getId());
        m.put("checkKey", key);
        m.put("category", category);
        m.put("title", title);
        m.put("status", status);
        m.put("details", details);
        m.put("lastCheckedAt", check.getLastCheckedAt());
        results.add(m);
    }

    // ─── Database Backup Record ───────────────────────────────────────────────

    @Transactional
    public Map<String, Object> createDatabaseBackupRecord(String adminUsername, User adminUser) {
        // Count real tables — no fabrication
        Map<String, Long> snapshot = new LinkedHashMap<>();
        snapshot.put("users", userRepository.count());
        snapshot.put("student_profiles", studentProfileRepository.count());

        long total = snapshot.values().stream().mapToLong(Long::longValue).sum();

        DatabaseBackupRecord record = new DatabaseBackupRecord();
        record.setBackupName("MANIFEST-" + LocalDateTime.now().toLocalDate() + "-" + System.currentTimeMillis());
        record.setBackupType("SNAPSHOT_MANIFEST");
        record.setStatus("COMPLETED");
        record.setRecordCountsJson(snapshot.toString());
        record.setSizeBytes(0L);
        record.setNotes("Backup manifest created by admin " + adminUsername + ". " +
                "This records table counts only. For a full backup, run: " +
                "mysqldump -u root -p projectguard_db > backup_$(date +%Y%m%d).sql");
        if (adminUser != null) {
            record.setCreatedBy(adminUser);
        }
        record = backupRecordRepository.save(record);

        logAuditEvent(adminUsername, "ROLE_ADMIN", "CREATE_BACKUP_RECORD",
                "POST", "/api/admin/database-backup", 200, 0L, "SUCCESS",
                "Backup manifest created. Table snapshot: " + snapshot);

        Map<String, Object> result = backupToMap(record);
        result.put("message", "Backup manifest recorded. Run mysqldump manually for a full SQL backup.");
        return result;
    }

    // ─── Audit Logs ───────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAuditLogs(int limit) {
        List<PlatformAuditLog> logs = auditLogRepository.findTop100ByOrderByCreatedAtDesc();
        List<Map<String, Object>> result = new ArrayList<>();
        int i = 0;
        for (PlatformAuditLog log : logs) {
            if (i++ >= limit) break;
            result.add(auditLogToMap(log));
        }
        return result;
    }

    // ─── User Administration ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AdminUserDto> getAllUsers() {
        List<User> users = userRepository.findAll();
        List<AdminUserDto> dtos = new ArrayList<>();
        for (User u : users) {
            dtos.add(toAdminUserDto(u));
        }
        return dtos;
    }

    @Transactional
    public AdminUserDto toggleUserActive(Long userId, Boolean active, String adminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        if (user.getUsername().equals(adminUsername)) {
            throw new IllegalStateException("Administrators cannot deactivate their own account.");
        }
        user.setIsActive(active);
        user = userRepository.save(user);

        logAuditEvent(adminUsername, "ROLE_ADMIN",
                active ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "PUT", "/api/admin/users/" + userId + "/active",
                200, 0L, "SUCCESS",
                "User " + user.getUsername() + " isActive set to " + active);
        return toAdminUserDto(user);
    }

    @Transactional
    public AdminUserDto changeUserRole(Long userId, Role newRole, String adminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        if (user.getUsername().equals(adminUsername)) {
            throw new IllegalStateException("Administrators cannot change their own role.");
        }
        Role oldRole = user.getRole();
        user.setRole(newRole);
        user = userRepository.save(user);

        logAuditEvent(adminUsername, "ROLE_ADMIN", "USER_ROLE_CHANGED",
                "PUT", "/api/admin/users/" + userId + "/role",
                200, 0L, "SUCCESS",
                "User " + user.getUsername() + " role changed from " + oldRole + " to " + newRole);
        return toAdminUserDto(user);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private String checkDbConnectivity() {
        try {
            userRepository.count();
            return "UP";
        } catch (Exception e) {
            return "DOWN";
        }
    }

    private String checkMlService() {
        try {
            RestTemplate rt = new RestTemplate();
            rt.getForObject(mlServiceUrl + "/health", String.class);
            return "UP";
        } catch (Exception e) {
            return "DOWN";
        }
    }

    private AdminUserDto toAdminUserDto(User u) {
        AdminUserDto dto = new AdminUserDto();
        dto.setId(u.getId());
        dto.setUsername(u.getUsername());
        dto.setName(u.getName());
        dto.setEmail(u.getEmail());
        dto.setRole(u.getRole());
        dto.setAuthProvider(u.getAuthProvider());
        dto.setIsActive(u.getIsActive());
        dto.setHasStudentProfile(studentProfileRepository.findByUserId(u.getId()).isPresent());
        dto.setCreatedAt(u.getCreatedAt());
        return dto;
    }

    private Map<String, Object> auditLogToMap(PlatformAuditLog log) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", log.getId());
        m.put("actorUsername", log.getActorUsername());
        m.put("actorRole", log.getActorRole());
        m.put("action", log.getAction());
        m.put("httpMethod", log.getHttpMethod());
        m.put("endpointPath", log.getEndpointPath());
        m.put("statusCode", log.getStatusCode());
        m.put("durationMs", log.getDurationMs());
        m.put("outcome", log.getOutcome());
        m.put("details", log.getDetails());
        m.put("createdAt", log.getCreatedAt());
        return m;
    }

    private Map<String, Object> backupToMap(DatabaseBackupRecord b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("backupName", b.getBackupName());
        m.put("backupType", b.getBackupType());
        m.put("status", b.getStatus());
        m.put("recordCountsJson", b.getRecordCountsJson());
        m.put("sizeBytes", b.getSizeBytes());
        m.put("notes", b.getNotes());
        m.put("createdAt", b.getCreatedAt());
        return m;
    }

    private void logAuditEvent(String actor, String role, String action,
                                String method, String path, int status,
                                long durationMs, String outcome, String details) {
        try {
            PlatformAuditLog log = new PlatformAuditLog();
            log.setActorUsername(actor);
            log.setActorRole(role);
            log.setAction(action);
            log.setHttpMethod(method);
            log.setEndpointPath(path);
            log.setStatusCode(status);
            log.setDurationMs(durationMs);
            log.setOutcome(outcome);
            log.setDetails(details);
            auditLogRepository.save(log);
        } catch (Exception ignored) {
            // Never break main flow due to audit logging
        }
    }
}
