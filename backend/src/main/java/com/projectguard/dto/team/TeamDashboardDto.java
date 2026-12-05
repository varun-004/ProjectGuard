package com.projectguard.dto.team;

import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.TaskResponse;
import java.util.ArrayList;
import java.util.List;

public class TeamDashboardDto {
    private TeamDto team;
    private long totalMilestones;
    private long completedMilestones;
    private long totalTasks;
    private long completedTasks;
    private long blockedTasks;
    private double totalEstimatedHours;
    private double totalLoggedHours;
    private List<MilestoneResponse> milestones = new ArrayList<>();
    private List<TaskResponse> tasks = new ArrayList<>();
    private List<TeamDiscussionDto> discussions = new ArrayList<>();
    private List<TeamActivityLogDto> activityLogs = new ArrayList<>();

    public TeamDashboardDto() {}

    public TeamDto getTeam() { return team; }
    public void setTeam(TeamDto team) { this.team = team; }
    public long getTotalMilestones() { return totalMilestones; }
    public void setTotalMilestones(long totalMilestones) { this.totalMilestones = totalMilestones; }
    public long getCompletedMilestones() { return completedMilestones; }
    public void setCompletedMilestones(long completedMilestones) { this.completedMilestones = completedMilestones; }
    public long getTotalTasks() { return totalTasks; }
    public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }
    public long getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
    public long getBlockedTasks() { return blockedTasks; }
    public void setBlockedTasks(long blockedTasks) { this.blockedTasks = blockedTasks; }
    public double getTotalEstimatedHours() { return totalEstimatedHours; }
    public void setTotalEstimatedHours(double totalEstimatedHours) { this.totalEstimatedHours = totalEstimatedHours; }
    public double getTotalLoggedHours() { return totalLoggedHours; }
    public void setTotalLoggedHours(double totalLoggedHours) { this.totalLoggedHours = totalLoggedHours; }
    public List<MilestoneResponse> getMilestones() { return milestones; }
    public void setMilestones(List<MilestoneResponse> milestones) { this.milestones = milestones; }
    public List<TaskResponse> getTasks() { return tasks; }
    public void setTasks(List<TaskResponse> tasks) { this.tasks = tasks; }
    public List<TeamDiscussionDto> getDiscussions() { return discussions; }
    public void setDiscussions(List<TeamDiscussionDto> discussions) { this.discussions = discussions; }
    public List<TeamActivityLogDto> getActivityLogs() { return activityLogs; }
    public void setActivityLogs(List<TeamActivityLogDto> activityLogs) { this.activityLogs = activityLogs; }
}

