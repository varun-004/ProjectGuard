package com.projectguard.controller;

import com.projectguard.dto.admin.AdminUserDto;
import com.projectguard.dto.admin.PlatformOverviewResponse;
import com.projectguard.entity.User;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.UserRepository;
import com.projectguard.service.PlatformAdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Phase 19 — Platform Administration Controller.
 * All endpoints require ADMIN role. Never exposes passwords or JWT tokens.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class PlatformAdminController {

    private final PlatformAdminService platformAdminService;
    private final UserRepository userRepository;

    public PlatformAdminController(PlatformAdminService platformAdminService,
                                   UserRepository userRepository) {
        this.platformAdminService = platformAdminService;
        this.userRepository = userRepository;
    }

    /** GET /api/admin/platform — Full platform overview */
    @GetMapping("/platform")
    public ResponseEntity<PlatformOverviewResponse> getPlatformOverview() {
        return ResponseEntity.ok(platformAdminService.getPlatformOverview());
    }

    /** POST /api/admin/deployment-checks — Run all deployment readiness checks */
    @PostMapping("/deployment-checks")
    public ResponseEntity<List<Map<String, Object>>> runDeploymentReadinessChecks(
            Authentication auth) {
        List<Map<String, Object>> results = platformAdminService
                .runDeploymentReadinessChecks(auth.getName());
        return ResponseEntity.ok(results);
    }

    /** POST /api/admin/database-backup — Create a backup manifest record */
    @PostMapping("/database-backup")
    public ResponseEntity<Map<String, Object>> createDatabaseBackup(Authentication auth) {
        User adminUser = userRepository.findByUsername(auth.getName()).orElse(null);
        Map<String, Object> result = platformAdminService
                .createDatabaseBackupRecord(auth.getName(), adminUser);
        return ResponseEntity.ok(result);
    }

    /** GET /api/admin/audit-logs — Retrieve recent platform audit logs */
    @GetMapping("/audit-logs")
    public ResponseEntity<List<Map<String, Object>>> getAuditLogs(
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(platformAdminService.getAuditLogs(Math.min(limit, 100)));
    }

    /** GET /api/admin/users — List all users (sanitized — no passwords) */
    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDto>> getAllUsers() {
        return ResponseEntity.ok(platformAdminService.getAllUsers());
    }

    /** PUT /api/admin/users/{id}/active — Activate or deactivate a user */
    @PutMapping("/users/{id}/active")
    public ResponseEntity<AdminUserDto> toggleUserActive(
            @PathVariable Long id,
            @RequestParam Boolean active,
            Authentication auth) {
        AdminUserDto dto = platformAdminService.toggleUserActive(id, active, auth.getName());
        return ResponseEntity.ok(dto);
    }

    /** PUT /api/admin/users/{id}/role — Change a user's role */
    @PutMapping("/users/{id}/role")
    public ResponseEntity<AdminUserDto> changeUserRole(
            @PathVariable Long id,
            @RequestParam Role role,
            Authentication auth) {
        AdminUserDto dto = platformAdminService.changeUserRole(id, role, auth.getName());
        return ResponseEntity.ok(dto);
    }
}

