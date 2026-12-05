import React, { useState, useEffect, useCallback } from 'react';
import platformAdminService from '../services/platformAdminService';

const STATUS_COLORS = {
  UP: 'text-green-600 bg-green-50',
  DOWN: 'text-red-600 bg-red-50',
  PASS: 'text-green-600 bg-green-50',
  FAIL: 'text-red-600 bg-red-50',
  WARN: 'text-yellow-600 bg-yellow-50',
  PENDING: 'text-gray-500 bg-gray-50',
  true: 'text-green-600 bg-green-50',
  false: 'text-red-600 bg-red-50',
};

const StatusBadge = ({ value }) => {
  const display = typeof value === 'boolean' ? (value ? 'YES' : 'NO') : (value ?? 'N/A');
  const cls = STATUS_COLORS[String(value)] || 'text-gray-600 bg-gray-50';
  return (
    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${cls}`}>{display}</span>
  );
};

export default function PlatformAdmin() {
  const [overview, setOverview] = useState(null);
  const [users, setUsers] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [activeTab, setActiveTab] = useState('overview');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [runningChecks, setRunningChecks] = useState(false);
  const [creatingBackup, setCreatingBackup] = useState(false);

  const loadOverview = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await platformAdminService.getPlatformOverview();
      setOverview(res.data);
    } catch (e) {
      setError('Failed to load platform overview: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, []);

  const loadUsers = useCallback(async () => {
    try {
      const res = await platformAdminService.getAllUsers();
      setUsers(res.data || []);
    } catch (e) {
      setError('Failed to load users: ' + (e.response?.data?.message || e.message));
    }
  }, []);

  const loadAuditLogs = useCallback(async () => {
    try {
      const res = await platformAdminService.getAuditLogs(50);
      setAuditLogs(res.data || []);
    } catch (e) {
      setError('Failed to load audit logs: ' + (e.response?.data?.message || e.message));
    }
  }, []);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  useEffect(() => {
    if (activeTab === 'users') loadUsers();
    else if (activeTab === 'logs') loadAuditLogs();
  }, [activeTab, loadUsers, loadAuditLogs]);

  const handleRunChecks = async () => {
    setError(''); setSuccess(''); setRunningChecks(true);
    try {
      await platformAdminService.runDeploymentChecks();
      setSuccess('Deployment checks completed!');
      await loadOverview();
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setRunningChecks(false);
    }
  };

  const handleCreateBackup = async () => {
    setError(''); setSuccess(''); setCreatingBackup(true);
    try {
      const res = await platformAdminService.createBackupRecord();
      setSuccess(res.data?.message || 'Backup manifest created!');
      await loadOverview();
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setCreatingBackup(false);
    }
  };

  const handleToggleActive = async (userId, currentActive) => {
    setError(''); setSuccess('');
    try {
      await platformAdminService.toggleUserActive(userId, !currentActive);
      setSuccess(`User ${!currentActive ? 'activated' : 'deactivated'}.`);
      await loadUsers();
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleChangeRole = async (userId, newRole) => {
    if (!newRole) return;
    setError(''); setSuccess('');
    try {
      await platformAdminService.changeUserRole(userId, newRole);
      setSuccess('User role updated.');
      await loadUsers();
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  return (
    <div className="max-w-7xl mx-auto p-4">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">🖥️ Platform Administration</h1>
        <p className="text-gray-500 text-sm mt-1">Monitor services, run deployment checks, manage users, and view audit logs.</p>
      </div>

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      {/* Tabs */}
      <div className="flex border-b mb-6 overflow-x-auto">
        {[
          { key: 'overview', label: '📊 Overview' },
          { key: 'checks', label: '✅ Deployment Checks' },
          { key: 'backups', label: '💾 Backups' },
          { key: 'users', label: '👤 Users' },
          { key: 'logs', label: '📋 Audit Logs' },
        ].map(tab => (
          <button key={tab.key} onClick={() => setActiveTab(tab.key)}
            className={`px-4 py-3 text-sm font-medium border-b-2 whitespace-nowrap transition-colors ${activeTab === tab.key
              ? 'border-blue-600 text-blue-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
            {tab.label}
          </button>
        ))}
      </div>

      {loading && <p className="text-gray-400 text-sm">Loading...</p>}

      {/* Overview Tab */}
      {activeTab === 'overview' && overview && (
        <div className="space-y-6">
          {/* Service Health */}
          <div className="bg-white rounded-xl shadow-sm border p-5">
            <h2 className="font-semibold text-gray-800 mb-4">🟢 Service Health</h2>
            <div className="grid grid-cols-2 md:grid-cols-3 gap-4">
              {Object.entries(overview.serviceHealth || {}).map(([k, v]) => (
                <div key={k} className="flex items-center justify-between p-3 rounded-lg bg-gray-50">
                  <span className="text-xs text-gray-600">{k}</span>
                  <StatusBadge value={v} />
                </div>
              ))}
            </div>
          </div>

          {/* API Performance */}
          <div className="bg-white rounded-xl shadow-sm border p-5">
            <h2 className="font-semibold text-gray-800 mb-4">⚡ API Performance</h2>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-4">
              {['totalApiRequests', 'totalErrorResponses', 'errorRatePercentage', 'averageLatencyMs'].map(k => (
                <div key={k} className="text-center p-3 bg-gray-50 rounded-lg">
                  <div className="text-2xl font-bold text-blue-600">{overview.apiPerformance?.[k] ?? 0}</div>
                  <div className="text-xs text-gray-500 mt-1">{k.replace(/([A-Z])/g, ' $1').trim()}</div>
                </div>
              ))}
            </div>
            {(overview.apiPerformance?.endpointBreakdown || []).length > 0 && (
              <div className="overflow-x-auto">
                <table className="w-full text-xs">
                  <thead>
                    <tr className="text-gray-500 border-b">
                      <th className="text-left pb-2">Endpoint</th>
                      <th className="text-right pb-2">Requests</th>
                      <th className="text-right pb-2">Errors</th>
                      <th className="text-right pb-2">Avg Latency (ms)</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(overview.apiPerformance.endpointBreakdown || []).map((ep, i) => (
                      <tr key={i} className="border-b last:border-0">
                        <td className="py-1.5 font-mono text-gray-700">{ep.endpoint}</td>
                        <td className="py-1.5 text-right">{ep.requests}</td>
                        <td className={`py-1.5 text-right ${ep.errors > 0 ? 'text-red-500' : 'text-green-500'}`}>{ep.errors}</td>
                        <td className="py-1.5 text-right">{ep.avgLatencyMs}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Environment Validation */}
          <div className="bg-white rounded-xl shadow-sm border p-5">
            <h2 className="font-semibold text-gray-800 mb-4">🔧 Environment Validation</h2>
            <div className="grid grid-cols-2 md:grid-cols-3 gap-3">
              {Object.entries(overview.environmentValidation || {}).map(([k, v]) => (
                <div key={k} className="flex items-center justify-between p-3 rounded-lg bg-gray-50">
                  <span className="text-xs text-gray-600">{k.replace(/([A-Z])/g, ' $1').trim()}</span>
                  <StatusBadge value={v} />
                </div>
              ))}
            </div>
          </div>

          {/* Restore Procedure */}
          {(overview.restoreProcedureSteps || []).length > 0 && (
            <div className="bg-white rounded-xl shadow-sm border p-5">
              <h2 className="font-semibold text-gray-800 mb-4">♻️ Database Restore Procedure</h2>
              <ol className="space-y-2">
                {overview.restoreProcedureSteps.map((step, i) => (
                  <li key={i} className="text-sm text-gray-700 font-mono bg-gray-50 p-2 rounded">{step}</li>
                ))}
              </ol>
            </div>
          )}
        </div>
      )}

      {/* Deployment Checks Tab */}
      {activeTab === 'checks' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-gray-800">Deployment Readiness Checks</h2>
            <button onClick={handleRunChecks} disabled={runningChecks}
              className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700 disabled:opacity-60">
              {runningChecks ? '⏳ Running...' : '▶ Run All Checks'}
            </button>
          </div>
          {(overview?.readinessChecks || []).length === 0 ? (
            <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
              No checks run yet. Click "Run All Checks".
            </div>
          ) : (
            <div className="bg-white rounded-xl shadow-sm border">
              <table className="w-full text-sm">
                <thead>
                  <tr className="text-gray-500 border-b bg-gray-50 text-xs">
                    <th className="text-left p-3">Check</th>
                    <th className="text-left p-3">Category</th>
                    <th className="text-left p-3">Status</th>
                    <th className="text-left p-3">Details</th>
                    <th className="text-left p-3">Last Checked</th>
                  </tr>
                </thead>
                <tbody>
                  {(overview.readinessChecks || []).map(c => (
                    <tr key={c.id} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="p-3 font-medium">{c.title || c.checkKey}</td>
                      <td className="p-3 text-gray-500">{c.category}</td>
                      <td className="p-3"><StatusBadge value={c.status} /></td>
                      <td className="p-3 text-gray-600 text-xs max-w-xs truncate">{c.details}</td>
                      <td className="p-3 text-xs text-gray-400">{c.lastCheckedAt ? new Date(c.lastCheckedAt).toLocaleString() : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Backups Tab */}
      {activeTab === 'backups' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-semibold text-gray-800">Database Backup Records</h2>
              <p className="text-xs text-gray-400 mt-1">Creates a table-count manifest. For a full backup, run mysqldump manually.</p>
            </div>
            <button onClick={handleCreateBackup} disabled={creatingBackup}
              className="bg-green-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-green-700 disabled:opacity-60">
              {creatingBackup ? '⏳ Creating...' : '💾 Create Backup Record'}
            </button>
          </div>
          {(overview?.backups || []).length === 0 ? (
            <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
              No backup records yet.
            </div>
          ) : (
            <div className="space-y-3">
              {(overview.backups || []).map(b => (
                <div key={b.id} className="bg-white rounded-xl shadow-sm border p-4">
                  <div className="flex items-start justify-between">
                    <div>
                      <div className="font-mono text-sm font-medium text-gray-800">{b.backupName}</div>
                      <div className="text-xs text-gray-400 mt-1">{b.createdAt ? new Date(b.createdAt).toLocaleString() : ''}</div>
                      <div className="text-xs text-gray-500 mt-1">{b.recordCountsJson}</div>
                      {b.notes && <p className="text-xs text-gray-500 mt-2 italic">{b.notes}</p>}
                    </div>
                    <span className={`text-xs px-2 py-0.5 rounded-full ${b.status === 'COMPLETED' ? 'bg-green-100 text-green-700' : 'bg-gray-100 text-gray-600'}`}>
                      {b.status}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Users Tab */}
      {activeTab === 'users' && (
        <div className="space-y-4">
          <h2 className="text-lg font-semibold text-gray-800">User Management</h2>
          <div className="bg-white rounded-xl shadow-sm border overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-gray-500 border-b bg-gray-50 text-xs">
                  <th className="text-left p-3">User</th>
                  <th className="text-left p-3">Email</th>
                  <th className="text-left p-3">Role</th>
                  <th className="text-left p-3">Active</th>
                  <th className="text-left p-3">Profile</th>
                  <th className="text-left p-3">Provider</th>
                  <th className="text-left p-3">Actions</th>
                </tr>
              </thead>
              <tbody>
                {users.map(u => (
                  <tr key={u.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="p-3">
                      <div className="font-medium text-gray-900">{u.name || u.username}</div>
                      <div className="text-xs text-gray-400">@{u.username}</div>
                    </td>
                    <td className="p-3 text-gray-600 text-xs">{u.email}</td>
                    <td className="p-3">
                      <select defaultValue={u.role}
                        onChange={e => handleChangeRole(u.id, e.target.value)}
                        className="text-xs border rounded-lg px-2 py-1 bg-white">
                        <option value="STUDENT">STUDENT</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                    </td>
                    <td className="p-3"><StatusBadge value={u.isActive !== false} /></td>
                    <td className="p-3">
                      <span className={`text-xs px-2 py-0.5 rounded-full ${u.hasStudentProfile ? 'bg-blue-100 text-blue-700' : 'bg-gray-100 text-gray-500'}`}>
                        {u.hasStudentProfile ? 'Yes' : 'No'}
                      </span>
                    </td>
                    <td className="p-3 text-xs text-gray-500">{u.authProvider}</td>
                    <td className="p-3">
                      <button onClick={() => handleToggleActive(u.id, u.isActive !== false)}
                        className={`text-xs px-3 py-1 rounded-lg ${u.isActive !== false
                          ? 'bg-red-100 text-red-700 hover:bg-red-200'
                          : 'bg-green-100 text-green-700 hover:bg-green-200'}`}>
                        {u.isActive !== false ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Audit Logs Tab */}
      {activeTab === 'logs' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-gray-800">Platform Audit Logs</h2>
            <button onClick={loadAuditLogs} className="text-sm text-blue-600 hover:underline">↻ Refresh</button>
          </div>
          <div className="bg-white rounded-xl shadow-sm border overflow-x-auto">
            <table className="w-full text-xs">
              <thead>
                <tr className="text-gray-500 border-b bg-gray-50">
                  <th className="text-left p-3">Time</th>
                  <th className="text-left p-3">Actor</th>
                  <th className="text-left p-3">Action</th>
                  <th className="text-left p-3">Method</th>
                  <th className="text-left p-3">Path</th>
                  <th className="text-left p-3">Status</th>
                  <th className="text-left p-3">Outcome</th>
                  <th className="text-left p-3">Details</th>
                </tr>
              </thead>
              <tbody>
                {auditLogs.length === 0 ? (
                  <tr><td colSpan={8} className="p-6 text-center text-gray-400">No audit logs found.</td></tr>
                ) : auditLogs.map(log => (
                  <tr key={log.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="p-3 whitespace-nowrap text-gray-400">{log.createdAt ? new Date(log.createdAt).toLocaleString() : ''}</td>
                    <td className="p-3 font-medium text-gray-700">{log.actorUsername}</td>
                    <td className="p-3 font-mono">{log.action}</td>
                    <td className="p-3 text-gray-500">{log.httpMethod}</td>
                    <td className="p-3 font-mono text-gray-600 max-w-xs truncate">{log.endpointPath}</td>
                    <td className="p-3">
                      <span className={`px-1.5 py-0.5 rounded ${log.statusCode < 400 ? 'bg-green-100 text-green-700' : log.statusCode < 500 ? 'bg-yellow-100 text-yellow-700' : 'bg-red-100 text-red-700'}`}>
                        {log.statusCode}
                      </span>
                    </td>
                    <td className="p-3">
                      <span className={`px-1.5 py-0.5 rounded ${log.outcome === 'SUCCESS' ? 'bg-green-100 text-green-700' : log.outcome === 'DENIED' ? 'bg-red-100 text-red-700' : 'bg-gray-100 text-gray-600'}`}>
                        {log.outcome}
                      </span>
                    </td>
                    <td className="p-3 text-gray-500 max-w-xs truncate">{log.details}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}

