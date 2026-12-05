package com.projectguard.dto.team;

import com.projectguard.entity.enums.TeamRole;
import jakarta.validation.constraints.NotBlank;

public class InviteMemberRequest {
    @NotBlank(message = "Username or email is required")
    private String identifier;
    private TeamRole role = TeamRole.DEVELOPER;

    public InviteMemberRequest() {}

    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }
    public TeamRole getRole() { return role; }
    public void setRole(TeamRole role) { this.role = role; }
}

