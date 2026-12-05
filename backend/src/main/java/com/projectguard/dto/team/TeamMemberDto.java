package com.projectguard.dto.team;

import com.projectguard.entity.enums.TeamInviteStatus;
import com.projectguard.entity.enums.TeamRole;
import java.time.LocalDateTime;

public class TeamMemberDto {
    private Long id;
    private Long userId;
    private String username;
    private String name;
    private TeamRole role;
    private TeamInviteStatus invitationStatus;
    private LocalDateTime joinedAt;
    private long assignedTasksCount;
    private long completedTasksCount;
    private double loggedHours;

    public TeamMemberDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public TeamRole getRole() { return role; }
    public void setRole(TeamRole role) { this.role = role; }
    public TeamInviteStatus getInvitationStatus() { return invitationStatus; }
    public void setInvitationStatus(TeamInviteStatus invitationStatus) { this.invitationStatus = invitationStatus; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
    public long getAssignedTasksCount() { return assignedTasksCount; }
    public void setAssignedTasksCount(long assignedTasksCount) { this.assignedTasksCount = assignedTasksCount; }
    public long getCompletedTasksCount() { return completedTasksCount; }
    public void setCompletedTasksCount(long completedTasksCount) { this.completedTasksCount = completedTasksCount; }
    public double getLoggedHours() { return loggedHours; }
    public void setLoggedHours(double loggedHours) { this.loggedHours = loggedHours; }
}

