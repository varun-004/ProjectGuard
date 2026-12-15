import React, { useState, useEffect, useCallback } from 'react';
import platformAdminService from '../services/platformAdminService';
import {
  Icon,
  Input,
  PageHeader,
  Button,
  Card,
  EmptyState,
  ErrorState,
  Select,
  Skeleton,
  Table,
  TableHead,
  TableBody,
  TableRow,
  TableHeader,
  TableCell,
  Tabs,
} from '../components/ui';

const STATUS_COLORS = {
  UP: 'text-success-fg bg-success-bg border border-success/30',
  DOWN: 'text-danger-fg bg-danger-bg border border-danger/30',
  PASS: 'text-success-fg bg-success-bg border border-success/30',
  FAIL: 'text-danger-fg bg-danger-bg border border-danger/30',
  WARN: 'text-warning-fg bg-warning-bg border border-warning/30',
  PENDING: 'text-ink-secondary bg-surface-secondary border border-border',
  true: 'text-success-fg bg-success-bg border border-success/30',
  false: 'text-danger-fg bg-danger-bg border border-danger/30',
};

const StatusBadge = ({ value }) => {
  const display = typeof value === 'boolean' ? (value ? 'YES' : 'NO') : (value ?? 'N/A');
  const cls = STATUS_COLORS[String(value)] || 'text-ink-secondary bg-surface-secondary border border-border';
  return (
    <span className={`inline-flex items-center text-xs px-2 py-0.5 rounded-full font-semibold ${cls}`}>{display}</span>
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
  const [userQuery, setUserQuery] = useState('');
  const [userRoleFilter, setUserRoleFilter] = useState('ALL');
  const [logQuery, setLogQuery] = useState('');
  const [logOutcomeFilter, setLogOutcomeFilter] = useState('ALL');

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
    <div className="space-y-6 pb-10">
      <PageHeader
        eyebrow="Admin Console"
        icon="server"
        title="Platform Administration"
        description="Monitor services, run deployment checks, manage users, and view audit logs."
      />

      {error && (
        <ErrorState
          title="Operation Error"
          message={error}
          onRetry={loadOverview}
        />
      )}
      {success && (
        <div className="p-4 bg-success-bg border border-success/30 text-success-fg rounded-card text-sm sm:text-xs font-medium flex items-center justify-between gap-3">
          <span className="inline-flex items-center gap-2">
            <Icon name="checkCircle" className="w-4 h-4 shrink-0" />
            <span>{success}</span>
          </span>
          <button
            type="button"
            onClick={() => setSuccess('')}
            aria-label="Dismiss notification"
            className="min-w-[36px] min-h-[36px] inline-flex items-center justify-center rounded-control hover:bg-surface/60 cursor-pointer"
          >
            <Icon name="x" className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Tabs */}
      <Tabs
        tabs={[
          { key: 'overview', label: 'Overview', icon: 'trendingUp' },
          { key: 'checks', label: 'Deployment Checks', icon: 'checkCircle' },
          { key: 'backups', label: 'Backups', icon: 'database' },
          { key: 'users', label: 'Users', icon: 'user', count: users.length || undefined },
          { key: 'logs', label: 'Audit Logs', icon: 'clipboardCheck', count: auditLogs.length || undefined },
        ]}
        activeKey={activeTab}
        onChange={setActiveTab}
        ariaLabel="Platform administration sections"
      />

      {loading && (
        <div className="space-y-4">
          <Skeleton className="h-32 w-full rounded-card" />
          <Skeleton className="h-48 w-full rounded-card" />
        </div>
      )}

      {/* Overview Tab */}
      {activeTab === 'overview' && overview && (
        <div className="space-y-6">
          <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div className="min-w-0 space-y-1">
                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                  <Icon name="server" className="w-3.5 h-3.5 text-accent" />
                  <span>Runtime Infrastructure</span>
                </span>
                <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark">Platform Telemetry Summary</h2>
                <p className="text-xs sm:text-sm text-ink-secondary-on-dark">
                  Live API performance, dependency health, and environment readiness verification.
                </p>
              </div>
              <div className="grid grid-cols-2 gap-3 shrink-0">
                <div className="px-4 py-2.5 rounded-card bg-sidebar-hover border border-white/10 text-center">
                  <div className="text-lg font-extrabold text-ink-on-dark tabular-nums">{overview.apiPerformance?.totalApiRequests ?? 0}</div>
                  <div className="text-[11px] text-ink-secondary-on-dark">Total Requests</div>
                </div>
                <div className="px-4 py-2.5 rounded-card bg-sidebar-hover border border-white/10 text-center">
                  <div className="text-lg font-extrabold text-ink-on-dark tabular-nums">{overview.apiPerformance?.averageLatencyMs ?? 0}ms</div>
                  <div className="text-[11px] text-ink-secondary-on-dark">Avg Latency</div>
                </div>
              </div>
            </div>
          </section>

          {/* Service Health */}
          <Card>
            <h2 className="font-bold text-ink-primary mb-4">Service Health</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-4">
              {Object.entries(overview.serviceHealth || {}).map(([k, v]) => (
                <div key={k} className="flex items-center justify-between gap-2 p-3 rounded-control bg-surface-secondary border border-border">
                  <span className="text-sm sm:text-xs font-medium text-ink-secondary">{k}</span>
                  <StatusBadge value={v} />
                </div>
              ))}
            </div>
          </Card>

          {/* API Performance */}
          <Card>
            <h2 className="font-bold text-ink-primary mb-4">API Performance</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-4 mb-4">
              {['totalApiRequests', 'totalErrorResponses', 'errorRatePercentage', 'averageLatencyMs'].map(k => (
                <div key={k} className="text-center p-3 bg-surface-secondary border border-border rounded-control">
                  <div className="text-2xl font-bold text-primary tabular-nums">{overview.apiPerformance?.[k] ?? 0}</div>
                  <div className="text-xs text-ink-secondary mt-1">{k.replace(/([A-Z])/g, ' $1').trim()}</div>
                </div>
              ))}
            </div>
            {(overview.apiPerformance?.endpointBreakdown || []).length > 0 && (
              <Table stackOnMobile ariaLabel="API endpoint breakdown">
                <TableHead>
                  <TableRow>
                    <TableHeader>Endpoint</TableHeader>
                    <TableHeader className="text-right">Requests</TableHeader>
                    <TableHeader className="text-right">Errors</TableHeader>
                    <TableHeader className="text-right">Avg Latency (ms)</TableHeader>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {(overview.apiPerformance.endpointBreakdown || []).map((ep, i) => (
                    <TableRow key={i}>
                      <TableCell label="Endpoint" className="font-mono text-ink-primary">{ep.endpoint}</TableCell>
                      <TableCell label="Requests" className="text-right tabular-nums">{ep.requests}</TableCell>
                      <TableCell label="Errors" className={`text-right font-semibold tabular-nums ${ep.errors > 0 ? 'text-danger-fg' : 'text-success-fg'}`}>{ep.errors}</TableCell>
                      <TableCell label="Avg Latency (ms)" className="text-right tabular-nums">{ep.avgLatencyMs}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </Card>

          {/* Environment Validation */}
          <Card>
            <h2 className="font-bold text-ink-primary mb-4">Environment Validation</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
              {Object.entries(overview.environmentValidation || {}).map(([k, v]) => (
                <div key={k} className="flex items-center justify-between gap-2 p-3 rounded-control bg-surface-secondary border border-border">
                  <span className="text-sm sm:text-xs font-medium text-ink-secondary">{k.replace(/([A-Z])/g, ' $1').trim()}</span>
                  <StatusBadge value={v} />
                </div>
              ))}
            </div>
          </Card>

          {/* Restore Procedure */}
          {(overview.restoreProcedureSteps || []).length > 0 && (
            <Card>
              <h2 className="font-bold text-ink-primary mb-4">Database Restore Procedure</h2>
              <ol className="space-y-2">
                {overview.restoreProcedureSteps.map((step, i) => (
                  <li key={i} className="text-sm text-ink-primary font-mono bg-surface-secondary border border-border p-3 rounded-control break-words">{step}</li>
                ))}
              </ol>
            </Card>
          )}
        </div>
      )}

      {/* Deployment Checks Tab */}
      {activeTab === 'checks' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-bold text-ink-primary">Deployment Readiness Checks</h2>
            <Button
              variant="primary"
              onClick={handleRunChecks}
              disabled={runningChecks}
              loading={runningChecks}
              icon="checkCircle"
            >
              {runningChecks ? 'Running...' : 'Run All Checks'}
            </Button>
          </div>
          {(overview?.readinessChecks || []).length === 0 ? (
            <EmptyState
              icon="checkCircle"
              title="No Checks Run Yet"
              description='Click "Run All Checks" to execute platform readiness verification.'
            />
          ) : (
            <Table stackOnMobile ariaLabel="Deployment readiness checks">
              <TableHead>
                <TableRow>
                  <TableHeader>Check</TableHeader>
                  <TableHeader>Category</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader>Details</TableHeader>
                  <TableHeader>Last Checked</TableHeader>
                </TableRow>
              </TableHead>
              <TableBody>
                {(overview.readinessChecks || []).map(c => (
                  <TableRow key={c.id}>
                    <TableCell label="Check" className="font-medium text-ink-primary">{c.title || c.checkKey}</TableCell>
                    <TableCell label="Category" className="text-ink-secondary">{c.category}</TableCell>
                    <TableCell label="Status"><StatusBadge value={c.status} /></TableCell>
                    <TableCell label="Details" className="text-ink-secondary text-sm sm:text-xs max-w-xs truncate">{c.details}</TableCell>
                    <TableCell label="Last Checked" className="text-sm sm:text-xs text-ink-muted-text">{c.lastCheckedAt ? new Date(c.lastCheckedAt).toLocaleString() : '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </div>
      )}

      {/* Backups Tab */}
      {activeTab === 'backups' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-ink-primary">Database Backup Records</h2>
              <p className="text-xs text-ink-secondary mt-1">Creates a table-count manifest. For a full backup, run mysqldump manually.</p>
            </div>
            <Button
              variant="primary"
              onClick={handleCreateBackup}
              disabled={creatingBackup}
              loading={creatingBackup}
              icon="database"
            >
              {creatingBackup ? 'Creating...' : 'Create Backup Record'}
            </Button>
          </div>
          {(overview?.backups || []).length === 0 ? (
            <EmptyState icon="database" title="No Backup Records Yet" description="Create a table-count manifest to record the current database state." />
          ) : (
            <div className="space-y-3">
              {(overview.backups || []).map(b => (
                <Card key={b.id} padding="p-4">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0">
                      <div className="font-mono text-sm font-semibold text-ink-primary break-all">{b.backupName}</div>
                      <div className="text-xs text-ink-muted-text mt-1">{b.createdAt ? new Date(b.createdAt).toLocaleString() : ''}</div>
                      <div className="text-xs text-ink-secondary mt-1 break-all">{b.recordCountsJson}</div>
                      {b.notes && <p className="text-xs text-ink-secondary mt-2 italic">{b.notes}</p>}
                    </div>
                    <span className={`text-xs px-2.5 py-0.5 rounded-full font-semibold border ${
                      b.status === 'COMPLETED'
                        ? 'bg-success-bg text-success-fg border-success/30'
                        : 'bg-surface-secondary text-ink-secondary border-border'
                    }`}>
                      {b.status}
                    </span>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Users Tab */}
      {activeTab === 'users' && (() => {
        const uq = userQuery.trim().toLowerCase();
        const filteredUsers = users.filter((u) => {
          if (userRoleFilter !== 'ALL' && u.role !== userRoleFilter) return false;
          if (uq && !(u.username || '').toLowerCase().includes(uq) && !(u.name || '').toLowerCase().includes(uq) && !(u.email || '').toLowerCase().includes(uq)) return false;
          return true;
        });
        return (
        <div className="space-y-4">
          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
            <h2 className="text-lg font-bold text-ink-primary">User Management ({filteredUsers.length})</h2>
            <div className="flex flex-col sm:flex-row gap-2 w-full lg:w-auto">
              <Input
                aria-label="Search platform users"
                type="search"
                placeholder="Search username, name, or email..."
                value={userQuery}
                onChange={(e) => setUserQuery(e.target.value)}
                containerClassName="w-full sm:w-56"
              />
              <Select
                aria-label="Filter users by role"
                value={userRoleFilter}
                onChange={(e) => setUserRoleFilter(e.target.value)}
                containerClassName="w-full sm:w-36"
              >
                <option value="ALL">All Roles</option>
                <option value="STUDENT">STUDENT</option>
                <option value="ADMIN">ADMIN</option>
              </Select>
            </div>
          </div>
          <Table stackOnMobile ariaLabel="Platform user management">
            <TableHead>
              <TableRow>
                <TableHeader>User</TableHeader>
                <TableHeader>Email</TableHeader>
                <TableHeader>Role</TableHeader>
                <TableHeader>Active</TableHeader>
                <TableHeader>Profile</TableHeader>
                <TableHeader>Provider</TableHeader>
                <TableHeader>Actions</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredUsers.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} className="p-6 text-center text-ink-muted-text">No users match current filters.</TableCell>
                </TableRow>
              ) : filteredUsers.map(u => (
                <TableRow key={u.id}>
                  <TableCell label="User">
                    <div className="font-semibold text-ink-primary break-words">{u.name || u.username}</div>
                    <div className="text-xs text-ink-muted-text break-words">@{u.username}</div>
                  </TableCell>
                  <TableCell label="Email" className="text-ink-secondary text-sm sm:text-xs break-all">{u.email}</TableCell>
                  <TableCell label="Role">
                    <select
                      aria-label={`Role for ${u.username}`}
                      defaultValue={u.role}
                      onChange={e => handleChangeRole(u.id, e.target.value)}
                      className="min-h-[44px] sm:min-h-[34px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-1 bg-surface text-ink-primary"
                    >
                      <option value="STUDENT">STUDENT</option>
                      <option value="ADMIN">ADMIN</option>
                    </select>
                  </TableCell>
                  <TableCell label="Active"><StatusBadge value={u.isActive !== false} /></TableCell>
                  <TableCell label="Profile">
                    <span className={`inline-flex text-xs px-2 py-0.5 rounded-full font-semibold border ${
                      u.hasStudentProfile
                        ? 'bg-info-bg text-info-fg border-info/30'
                        : 'bg-surface-secondary text-ink-secondary border-border'
                    }`}>
                      {u.hasStudentProfile ? 'Yes' : 'No'}
                    </span>
                  </TableCell>
                  <TableCell label="Provider" className="text-sm sm:text-xs text-ink-secondary">{u.authProvider}</TableCell>
                  <TableCell label="Actions">
                    <button
                      type="button"
                      onClick={() => handleToggleActive(u.id, u.isActive !== false)}
                      className={`min-h-[44px] sm:min-h-[34px] text-xs font-semibold px-3 py-1.5 rounded-control border cursor-pointer transition-colors ${
                        u.isActive !== false
                          ? 'bg-danger-bg text-danger-fg border-danger/30 hover:bg-danger/15'
                          : 'bg-success-bg text-success-fg border-success/30 hover:bg-success/15'
                      }`}
                    >
                      {u.isActive !== false ? 'Deactivate' : 'Activate'}
                    </button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
        );
      })()}

      {/* Audit Logs Tab */}
      {activeTab === 'logs' && (() => {
        const lq = logQuery.trim().toLowerCase();
        const filteredLogs = auditLogs.filter((log) => {
          if (logOutcomeFilter !== 'ALL' && log.outcome !== logOutcomeFilter) return false;
          if (lq && !(log.actorUsername || '').toLowerCase().includes(lq) && !(log.action || '').toLowerCase().includes(lq) && !(log.endpointPath || '').toLowerCase().includes(lq)) return false;
          return true;
        });
        return (
        <div className="space-y-4">
          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
            <h2 className="text-lg font-bold text-ink-primary">Platform Audit Logs ({filteredLogs.length})</h2>
            <div className="flex flex-wrap gap-2 items-end">
              <Input
                aria-label="Search audit logs"
                type="search"
                placeholder="Search actor, action, or path..."
                value={logQuery}
                onChange={(e) => setLogQuery(e.target.value)}
                containerClassName="w-full sm:w-52"
              />
              <Select
                aria-label="Filter logs by outcome"
                value={logOutcomeFilter}
                onChange={(e) => setLogOutcomeFilter(e.target.value)}
                containerClassName="w-full sm:w-36"
              >
                <option value="ALL">All Outcomes</option>
                <option value="SUCCESS">SUCCESS</option>
                <option value="DENIED">DENIED</option>
                <option value="FAILURE">FAILURE</option>
              </Select>
              <Button variant="secondary" size="md" className="min-h-[44px]" icon="refresh" onClick={loadAuditLogs}>
                Refresh
              </Button>
            </div>
          </div>
          <Table stackOnMobile ariaLabel="Platform audit logs">
            <TableHead>
              <TableRow>
                <TableHeader>Time</TableHeader>
                <TableHeader>Actor</TableHeader>
                <TableHeader>Action</TableHeader>
                <TableHeader>Method</TableHeader>
                <TableHeader>Path</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader>Outcome</TableHeader>
                <TableHeader>Details</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredLogs.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8} className="p-6 text-center text-ink-muted-text">No audit logs found matching filters.</TableCell>
                </TableRow>
              ) : filteredLogs.map(log => (
                <TableRow key={log.id}>
                  <TableCell label="Time" className="whitespace-nowrap text-ink-muted-text text-sm sm:text-xs">
                    {log.createdAt ? new Date(log.createdAt).toLocaleString() : ''}
                  </TableCell>
                  <TableCell label="Actor" className="font-medium text-ink-primary">{log.actorUsername}</TableCell>
                  <TableCell label="Action" className="font-mono text-sm sm:text-xs">{log.action}</TableCell>
                  <TableCell label="Method" className="text-ink-secondary">{log.httpMethod}</TableCell>
                  <TableCell label="Path" className="font-mono text-ink-secondary max-w-xs break-all">{log.endpointPath}</TableCell>
                  <TableCell label="Status">
                    <span className={`px-2 py-0.5 rounded-control text-xs font-semibold tabular-nums border ${
                      log.statusCode < 400
                        ? 'bg-success-bg text-success-fg border-success/30'
                        : log.statusCode < 500
                          ? 'bg-warning-bg text-warning-fg border-warning/30'
                          : 'bg-danger-bg text-danger-fg border-danger/30'
                    }`}>
                      {log.statusCode}
                    </span>
                  </TableCell>
                  <TableCell label="Outcome">
                    <span className={`px-2 py-0.5 rounded-control text-xs font-semibold border ${
                      log.outcome === 'SUCCESS'
                        ? 'bg-success-bg text-success-fg border-success/30'
                        : log.outcome === 'DENIED'
                          ? 'bg-danger-bg text-danger-fg border-danger/30'
                          : 'bg-surface-secondary text-ink-secondary border-border'
                    }`}>
                      {log.outcome}
                    </span>
                  </TableCell>
                  <TableCell label="Details" className="text-ink-secondary max-w-xs break-words">{log.details}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
        );
      })()}
    </div>
  );
}

