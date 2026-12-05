package com.projectguard.dto.admin;

import com.projectguard.entity.enums.AuthProvider;
import com.projectguard.entity.enums.Role;
import java.time.LocalDateTime;

/**
 * Sanitized user DTO for Phase 19 Admin User Management.
 * Never exposes password hashes, JWT tokens, or OAuth provider IDs.
 */
public class AdminUserDto {
    private Long id;
    private String username;
    private String name;
    private String email;
    private Role role;
    private AuthProvider authProvider;
    private Boolean isActive;
    private boolean hasStudentProfile;
    private LocalDateTime createdAt;

    public AdminUserDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public AuthProvider getAuthProvider() { return authProvider; }
    public void setAuthProvider(AuthProvider authProvider) { this.authProvider = authProvider; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public boolean isHasStudentProfile() { return hasStudentProfile; }
    public void setHasStudentProfile(boolean hasStudentProfile) { this.hasStudentProfile = hasStudentProfile; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

