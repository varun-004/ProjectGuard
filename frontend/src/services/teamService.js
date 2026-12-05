import api from './api';

const teamService = {
  getMyTeams: () => api.get('/teams'),

  createTeam: (data) => api.post('/teams', data),

  getTeamDashboard: (teamId) => api.get(`/teams/${teamId}/dashboard`),

  inviteMember: (teamId, data) => api.post(`/teams/${teamId}/invite`, data),

  acceptInvite: (teamId) => api.post(`/teams/${teamId}/accept`),

  joinByCode: (inviteCode) => api.post('/teams/join', { inviteCode }),

  updateMemberRole: (teamId, memberId, role) =>
    api.put(`/teams/${teamId}/members/${memberId}/role`, { role }),

  removeMember: (teamId, memberId) =>
    api.delete(`/teams/${teamId}/members/${memberId}`),

  assignProject: (teamId, projectId) =>
    api.put(`/teams/${teamId}/project`, { projectId: Number(projectId) }),

  assignMilestone: (teamId, milestoneId, assigneeUserId) =>
    api.put(`/teams/${teamId}/milestones/${milestoneId}/assign`, { assigneeUserId }),

  assignTask: (teamId, taskId, assigneeUserId) =>
    api.put(`/teams/${teamId}/tasks/${taskId}/assign`, { assigneeUserId }),

  updateTaskProgress: (teamId, taskId, taskRequest) =>
    api.put(`/teams/${teamId}/tasks/${taskId}/progress`, taskRequest),

  postDiscussion: (teamId, data) => api.post(`/teams/${teamId}/discussions`, data),
};

export default teamService;
