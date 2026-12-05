import api from './api';

const platformAdminService = {
  // Platform overview (health, performance, env, checks, logs, backups)
  getPlatformOverview: () => api.get('/admin/platform'),

  // Run all deployment readiness checks
  runDeploymentChecks: () => api.post('/admin/deployment-checks'),

  // Create a database backup manifest record
  createBackupRecord: () => api.post('/admin/database-backup'),

  // Get recent audit logs
  getAuditLogs: (limit = 50) => api.get('/admin/audit-logs', { params: { limit } }),

  // User management
  getAllUsers: () => api.get('/admin/users'),
  toggleUserActive: (userId, active) =>
    api.put(`/admin/users/${userId}/active`, null, { params: { active } }),
  changeUserRole: (userId, role) =>
    api.put(`/admin/users/${userId}/role`, null, { params: { role } }),
};

export default platformAdminService;

