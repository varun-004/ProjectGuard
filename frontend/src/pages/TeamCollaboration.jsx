import React, { useState, useEffect, useCallback } from 'react';
import teamService from '../services/teamService';
import recommendationService from '../services/recommendationService';

const ROLE_OPTIONS = ['LEAD', 'DEVELOPER', 'REVIEWER', 'TESTER'];
const DISCUSSION_CATEGORIES = ['GENERAL', 'TECHNICAL', 'BLOCKER', 'DECISION', 'REVIEW'];

export default function TeamCollaboration() {
  const [teams, setTeams] = useState([]);
  const [selectedTeam, setSelectedTeam] = useState(null);
  const [dashboard, setDashboard] = useState(null);
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Forms
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [createForm, setCreateForm] = useState({ name: '', description: '', projectId: '' });
  const [inviteForm, setInviteForm] = useState({ identifier: '', role: 'DEVELOPER' });
  const [joinCode, setJoinCode] = useState('');
  const [discussionForm, setDiscussionForm] = useState({ title: '', content: '', category: 'GENERAL' });
  const [assignProjectId, setAssignProjectId] = useState('');

  const loadTeams = useCallback(async () => {
    setLoading(true);
    try {
      const res = await teamService.getMyTeams();
      setTeams(res.data || []);
    } catch (e) {
      setError('Failed to load teams: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, []);

  const loadProjects = useCallback(async () => {
    try {
      const res = await recommendationService.getRecommendations();
      const list = res.data?.recommendations || (Array.isArray(res.data) ? res.data : []);
      setProjects(list.filter(r => r.projectId || r.id));
    } catch (_) {}
  }, []);

  useEffect(() => {
    loadTeams();
    loadProjects();
  }, [loadTeams, loadProjects]);

  const loadDashboard = async (teamId) => {
    setError('');
    try {
      const res = await teamService.getTeamDashboard(teamId);
      setDashboard(res.data);
      if (res.data?.team) {
        setSelectedTeam(res.data.team);
      }
    } catch (e) {
      setError('Failed to load team dashboard: ' + (e.response?.data?.message || e.message));
    }
  };

  const selectTeam = async (team) => {
    setSelectedTeam(team);
    if (team.currentUserInviteStatus === 'ACTIVE') {
      await loadDashboard(team.id);
    } else {
      setDashboard(null);
    }
  };

  const handleCreateTeam = async (e) => {
    e.preventDefault();
    setError(''); setSuccess('');
    try {
      const payload = {
        name: createForm.name.trim(),
        description: createForm.description.trim() || null,
        projectId: createForm.projectId ? Number(createForm.projectId) : null,
      };
      const res = await teamService.createTeam(payload);
      setSuccess('Team created successfully.');
      setShowCreateForm(false);
      setCreateForm({ name: '', description: '', projectId: '' });
      await loadTeams();
      if (res.data?.id) await loadDashboard(res.data.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleAcceptInvite = async (teamId) => {
    setError(''); setSuccess('');
    try {
      await teamService.acceptInvite(teamId);
      setSuccess('Invitation accepted! Welcome to the team.');
      await loadTeams();
      await loadDashboard(teamId);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleInvite = async (e) => {
    e.preventDefault();
    if (!selectedTeam || !inviteForm.identifier.trim()) return;
    setError(''); setSuccess('');
    try {
      await teamService.inviteMember(selectedTeam.id, {
        identifier: inviteForm.identifier.trim(),
        role: inviteForm.role,
      });
      setSuccess(`Invited ${inviteForm.identifier}`);
      setInviteForm({ identifier: '', role: 'DEVELOPER' });
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleJoinByCode = async () => {
    if (!joinCode.trim()) return;
    setError(''); setSuccess('');
    try {
      const res = await teamService.joinByCode(joinCode.trim());
      setSuccess(`Joined team "${res.data?.name || ''}"!`);
      setJoinCode('');
      await loadTeams();
      if (res.data?.id) await loadDashboard(res.data.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleUpdateRole = async (memberId, role) => {
    setError(''); setSuccess('');
    try {
      await teamService.updateMemberRole(selectedTeam.id, memberId, role);
      setSuccess('Member role updated.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleRemoveMember = async (memberId) => {
    setError(''); setSuccess('');
    try {
      await teamService.removeMember(selectedTeam.id, memberId);
      setSuccess('Member removed.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleAssignProject = async () => {
    if (!selectedTeam || !assignProjectId) return;
    setError(''); setSuccess('');
    try {
      await teamService.assignProject(selectedTeam.id, assignProjectId);
      setSuccess('Project assigned to team!');
      setAssignProjectId('');
      await loadTeams();
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleAssignMilestone = async (milestoneId, assigneeUserId) => {
    if (!assigneeUserId) return;
    setError(''); setSuccess('');
    try {
      await teamService.assignMilestone(selectedTeam.id, milestoneId, Number(assigneeUserId));
      setSuccess('Milestone assigned.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleAssignTask = async (taskId, assigneeUserId) => {
    if (!assigneeUserId) return;
    setError(''); setSuccess('');
    try {
      await teamService.assignTask(selectedTeam.id, taskId, Number(assigneeUserId));
      setSuccess('Task assigned.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleTaskStatusChange = async (task, newStatus) => {
    setError(''); setSuccess('');
    try {
      await teamService.updateTaskProgress(selectedTeam.id, task.id, {
        title: task.title,
        status: newStatus,
      });
      setSuccess('Task progress updated.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handlePostDiscussion = async (e) => {
    e.preventDefault();
    if (!selectedTeam || !discussionForm.title.trim() || !discussionForm.content.trim()) return;
    setError(''); setSuccess('');
    try {
      await teamService.postDiscussion(selectedTeam.id, discussionForm);
      setDiscussionForm({ title: '', content: '', category: 'GENERAL' });
      setSuccess('Discussion posted.');
      await loadDashboard(selectedTeam.id);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const activeTeam = dashboard?.team || selectedTeam;
  const members = activeTeam?.members || [];
  const acceptedMembers = members.filter(m => m.invitationStatus === 'ACTIVE');
  const isLead = activeTeam?.currentUserRole === 'LEAD';

  return (
    <div className="max-w-7xl mx-auto p-4">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">👥 Team Collaboration</h1>
        <p className="text-gray-500 text-sm mt-1">
          Create teams, invite members, assign projects, milestones & tasks, and track team progress.
        </p>
      </div>

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Teams List */}
        <div className="lg:col-span-1">
          <div className="bg-white rounded-xl shadow-sm border p-4">
            <div className="flex items-center justify-between mb-3">
              <h2 className="font-semibold text-gray-800">My Teams</h2>
              <button onClick={() => setShowCreateForm(!showCreateForm)}
                className="text-xs bg-blue-600 text-white px-3 py-1 rounded-lg hover:bg-blue-700">
                + New Team
              </button>
            </div>

            {showCreateForm && (
              <form onSubmit={handleCreateTeam} className="mb-4 p-3 bg-blue-50 rounded-lg space-y-2">
                <input value={createForm.name} onChange={e => setCreateForm(f => ({ ...f, name: e.target.value }))}
                  placeholder="Team name *" required
                  className="w-full px-3 py-2 border rounded-lg text-sm focus:ring-2 focus:ring-blue-400" />
                <textarea value={createForm.description} onChange={e => setCreateForm(f => ({ ...f, description: e.target.value }))}
                  placeholder="Description (optional)" rows={2}
                  className="w-full px-3 py-2 border rounded-lg text-sm focus:ring-2 focus:ring-blue-400" />
                <select value={createForm.projectId} onChange={e => setCreateForm(f => ({ ...f, projectId: e.target.value }))}
                  className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
                  <option value="">Link project later (optional)</option>
                  {projects.map(p => {
                    const pid = p.projectId || p.id;
                    return <option key={pid} value={pid}>{p.projectTitle || p.title || p.projectName}</option>;
                  })}
                </select>
                <div className="flex gap-2">
                  <button type="submit" className="flex-1 bg-blue-600 text-white py-1.5 rounded-lg text-sm hover:bg-blue-700">Create</button>
                  <button type="button" onClick={() => setShowCreateForm(false)} className="flex-1 bg-gray-200 py-1.5 rounded-lg text-sm hover:bg-gray-300">Cancel</button>
                </div>
              </form>
            )}

            {/* Join by code */}
            <div className="mb-4 flex gap-2">
              <input value={joinCode} onChange={e => setJoinCode(e.target.value)}
                placeholder="Invite code..." className="flex-1 px-3 py-1.5 border rounded-lg text-sm" />
              <button onClick={handleJoinByCode} className="bg-green-600 text-white px-3 py-1.5 rounded-lg text-sm hover:bg-green-700">Join</button>
            </div>

            {loading ? (
              <p className="text-gray-400 text-sm">Loading...</p>
            ) : teams.length === 0 ? (
              <p className="text-gray-400 text-sm text-center py-6">No teams yet. Create one or join by code.</p>
            ) : (
              <ul className="space-y-2">
                {teams.map(t => (
                  <li key={t.id}>
                    <div className={`p-3 rounded-lg border transition-all cursor-pointer ${selectedTeam?.id === t.id
                      ? 'border-blue-500 bg-blue-50' : 'border-gray-100 hover:border-blue-200 hover:bg-blue-50/40'}`}
                      onClick={() => selectTeam(t)}>
                      <div className="flex items-center justify-between">
                        <span className="font-medium text-sm text-gray-800">{t.name}</span>
                        <span className="text-xs px-2 py-0.5 rounded-full bg-gray-100 text-gray-600">
                          {t.currentUserRole}
                        </span>
                      </div>
                      <div className="text-xs text-gray-400 mt-1">
                        {t.activeMemberCount ?? 0} active members · {t.completedTasks ?? 0}/{t.totalTasks ?? 0} tasks
                      </div>
                      {t.projectTitle && (
                        <div className="text-xs text-indigo-600 mt-1 truncate">📌 {t.projectTitle}</div>
                      )}
                      {t.currentUserInviteStatus === 'PENDING' && (
                        <button onClick={(e) => { e.stopPropagation(); handleAcceptInvite(t.id); }}
                          className="mt-2 w-full bg-emerald-600 text-white text-xs py-1 rounded hover:bg-emerald-700">
                          Accept Invitation
                        </button>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        {/* Team Details */}
        <div className="lg:col-span-2 space-y-4">
          {!activeTeam ? (
            <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
              Select a team to view dashboard, members, tasks, and discussions
            </div>
          ) : activeTeam.currentUserInviteStatus === 'PENDING' ? (
            <div className="bg-white rounded-xl shadow-sm border p-8 text-center space-y-3">
              <h2 className="text-lg font-bold text-gray-800">Pending Invitation to "{activeTeam.name}"</h2>
              <p className="text-sm text-gray-500">Accept your invitation to view team tasks and discussions.</p>
              <button onClick={() => handleAcceptInvite(activeTeam.id)}
                className="bg-emerald-600 text-white px-5 py-2 rounded-lg text-sm hover:bg-emerald-700">
                Accept Invitation
              </button>
            </div>
          ) : (
            <>
              {/* Team Header */}
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <div className="flex items-start justify-between">
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">{activeTeam.name}</h2>
                    {activeTeam.description && <p className="text-sm text-gray-500 mt-1">{activeTeam.description}</p>}
                    {activeTeam.projectTitle && (
                      <div className="text-xs text-indigo-700 font-medium mt-1">Linked Project: {activeTeam.projectTitle}</div>
                    )}
                    {activeTeam.inviteCode && (
                      <div className="mt-2 inline-flex items-center gap-2 bg-gray-100 px-3 py-1 rounded-lg text-xs text-gray-600">
                        🔑 Invite code: <span className="font-mono font-bold">{activeTeam.inviteCode}</span>
                      </div>
                    )}
                  </div>
                  <span className="text-xs px-2 py-1 rounded-full bg-green-100 text-green-700">
                    {activeTeam.status || 'ACTIVE'}
                  </span>
                </div>
              </div>

              {/* Dashboard Stats */}
              {dashboard && (
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  {[
                    { label: 'Active Members', value: activeTeam.activeMemberCount ?? 0 },
                    { label: 'Milestones', value: `${dashboard.completedMilestones ?? 0}/${dashboard.totalMilestones ?? 0}` },
                    { label: 'Tasks Done', value: `${dashboard.completedTasks ?? 0}/${dashboard.totalTasks ?? 0}` },
                    { label: 'Logged / Est Hrs', value: `${dashboard.totalLoggedHours ?? 0}/${dashboard.totalEstimatedHours ?? 0}` },
                  ].map(s => (
                    <div key={s.label} className="bg-white rounded-xl shadow-sm border p-4 text-center">
                      <div className="text-xl font-bold text-blue-600">{s.value}</div>
                      <div className="text-xs text-gray-500 mt-1">{s.label}</div>
                    </div>
                  ))}
                </div>
              )}

              {/* Members */}
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-gray-800 mb-3">Team Members</h3>
                <ul className="space-y-2">
                  {members.map(m => (
                    <li key={m.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-lg bg-gray-50">
                      <div>
                        <span className="text-sm font-medium text-gray-800">{m.name || m.username}</span>
                        <span className="ml-2 text-xs text-gray-400">@{m.username}</span>
                        <span className="ml-2 text-xs text-gray-500">
                          · {m.completedTasksCount}/{m.assignedTasksCount} tasks · {m.loggedHours}h
                        </span>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className={`text-xs px-2 py-0.5 rounded-full ${m.invitationStatus === 'ACTIVE' ? 'bg-green-100 text-green-700' : 'bg-yellow-100 text-yellow-700'}`}>
                          {m.invitationStatus}
                        </span>
                        {isLead ? (
                          <>
                            <select value={m.role} onChange={e => handleUpdateRole(m.id, e.target.value)}
                              className="text-xs border rounded px-2 py-1 bg-white">
                              {ROLE_OPTIONS.map(r => <option key={r} value={r}>{r}</option>)}
                            </select>
                            <button onClick={() => handleRemoveMember(m.id)}
                              className="text-xs text-red-600 hover:underline px-1">Remove</button>
                          </>
                        ) : (
                          <span className="text-xs px-2 py-0.5 rounded-full bg-blue-100 text-blue-700">{m.role}</span>
                        )}
                      </div>
                    </li>
                  ))}
                </ul>

                {isLead && (
                  <form onSubmit={handleInvite} className="mt-4 pt-3 border-t flex flex-wrap gap-2">
                    <input value={inviteForm.identifier} onChange={e => setInviteForm(f => ({ ...f, identifier: e.target.value }))}
                      placeholder="Username or email to invite..." className="flex-1 px-3 py-2 border rounded-lg text-sm" />
                    <select value={inviteForm.role} onChange={e => setInviteForm(f => ({ ...f, role: e.target.value }))}
                      className="px-3 py-2 border rounded-lg text-sm bg-white">
                      {ROLE_OPTIONS.map(r => <option key={r} value={r}>{r}</option>)}
                    </select>
                    <button type="submit" className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700">Invite</button>
                  </form>
                )}
              </div>

              {/* Assign Project */}
              {isLead && projects.length > 0 && (
                <div className="bg-white rounded-xl shadow-sm border p-4">
                  <h3 className="font-semibold text-gray-800 mb-3">Assign / Switch Team Project</h3>
                  <div className="flex gap-2">
                    <select value={assignProjectId} onChange={e => setAssignProjectId(e.target.value)}
                      className="flex-1 px-3 py-2 border rounded-lg text-sm bg-white">
                      <option value="">Select a project...</option>
                      {projects.map(p => {
                        const pid = p.projectId || p.id;
                        return <option key={pid} value={pid}>{p.projectTitle || p.title || p.projectName}</option>;
                      })}
                    </select>
                    <button onClick={handleAssignProject} className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-indigo-700">Assign</button>
                  </div>
                </div>
              )}

              {/* Milestones & Tasks Ownership */}
              {dashboard && (dashboard.milestones?.length > 0 || dashboard.tasks?.length > 0) && (
                <div className="bg-white rounded-xl shadow-sm border p-4 space-y-4">
                  <h3 className="font-semibold text-gray-800">Milestones & Task Ownership</h3>
                  {dashboard.milestones?.length > 0 && (
                    <div>
                      <div className="text-xs font-semibold text-gray-500 uppercase mb-2">Milestones</div>
                      <ul className="space-y-2">
                        {dashboard.milestones.map(ms => (
                          <li key={ms.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 bg-gray-50 rounded-lg text-sm">
                            <div>
                              <span className="font-medium text-gray-800">{ms.title}</span>
                              <span className="ml-2 text-xs text-gray-500">({ms.status})</span>
                              {ms.assignedToUsername && <span className="ml-2 text-xs text-indigo-600">→ @{ms.assignedToUsername}</span>}
                            </div>
                            {isLead && (
                              <select defaultValue={ms.assignedToUserId || ''}
                                onChange={e => handleAssignMilestone(ms.id, e.target.value)}
                                className="text-xs border rounded px-2 py-1 bg-white">
                                <option value="">Assign owner...</option>
                                {acceptedMembers.map(m => <option key={m.userId} value={m.userId}>{m.username}</option>)}
                              </select>
                            )}
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {dashboard.tasks?.length > 0 && (
                    <div>
                      <div className="text-xs font-semibold text-gray-500 uppercase mb-2">Tasks</div>
                      <ul className="space-y-2">
                        {dashboard.tasks.map(task => (
                          <li key={task.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 bg-gray-50 rounded-lg text-sm">
                            <div>
                              <span className="font-medium text-gray-800">{task.title}</span>
                              {task.assignedToUsername && <span className="ml-2 text-xs text-indigo-600">→ @{task.assignedToUsername}</span>}
                            </div>
                            <div className="flex items-center gap-2">
                              <select value={task.status} onChange={e => handleTaskStatusChange(task, e.target.value)}
                                className="text-xs border rounded px-2 py-1 bg-white">
                                <option value="NOT_STARTED">NOT_STARTED</option>
                                <option value="IN_PROGRESS">IN_PROGRESS</option>
                                <option value="COMPLETED">COMPLETED</option>
                                <option value="BLOCKED">BLOCKED</option>
                              </select>
                              {isLead && (
                                <select defaultValue={task.assignedToUserId || ''}
                                  onChange={e => handleAssignTask(task.id, e.target.value)}
                                  className="text-xs border rounded px-2 py-1 bg-white">
                                  <option value="">Assign to...</option>
                                  {acceptedMembers.map(m => <option key={m.userId} value={m.userId}>{m.username}</option>)}
                                </select>
                              )}
                            </div>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                </div>
              )}

              {/* Discussions */}
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-gray-800 mb-3">💬 Team Discussions</h3>
                <div className="space-y-3 max-h-60 overflow-y-auto mb-4">
                  {(!dashboard?.discussions || dashboard.discussions.length === 0) ? (
                    <p className="text-gray-400 text-sm text-center py-4">No discussion messages yet.</p>
                  ) : dashboard.discussions.map(d => (
                    <div key={d.id} className="flex gap-3">
                      <div className="w-8 h-8 rounded-full bg-blue-100 flex items-center justify-center text-blue-700 text-xs font-bold flex-shrink-0">
                        {(d.authorUsername || 'U')[0].toUpperCase()}
                      </div>
                      <div className="flex-1 bg-gray-50 rounded-lg p-3">
                        <div className="flex items-center justify-between text-xs text-gray-500 mb-1">
                          <span>
                            <span className="font-medium text-gray-800">{d.authorUsername}</span>
                            {' · '}{d.createdAt ? new Date(d.createdAt).toLocaleString() : ''}
                          </span>
                          <span className="px-2 py-0.5 bg-indigo-50 text-indigo-700 rounded">{d.category}</span>
                        </div>
                        <div className="text-sm font-semibold text-gray-900">{d.title}</div>
                        <p className="text-sm text-gray-700 mt-0.5">{d.content}</p>
                      </div>
                    </div>
                  ))}
                </div>
                <form onSubmit={handlePostDiscussion} className="space-y-2 border-t pt-3">
                  <div className="flex gap-2">
                    <input value={discussionForm.title} onChange={e => setDiscussionForm(f => ({ ...f, title: e.target.value }))}
                      placeholder="Topic / Title *" required className="flex-1 px-3 py-1.5 border rounded-lg text-sm" />
                    <select value={discussionForm.category} onChange={e => setDiscussionForm(f => ({ ...f, category: e.target.value }))}
                      className="px-3 py-1.5 border rounded-lg text-sm bg-white">
                      {DISCUSSION_CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
                    </select>
                  </div>
                  <div className="flex gap-2">
                    <input value={discussionForm.content} onChange={e => setDiscussionForm(f => ({ ...f, content: e.target.value }))}
                      placeholder="Write your message *" required className="flex-1 px-3 py-2 border rounded-lg text-sm" />
                    <button type="submit" className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700">Post</button>
                  </div>
                </form>
              </div>

              {/* Activity Log */}
              {dashboard?.activityLogs?.length > 0 && (
                <div className="bg-white rounded-xl shadow-sm border p-4">
                  <h3 className="font-semibold text-gray-800 mb-3">📋 Activity History</h3>
                  <ul className="space-y-2 max-h-48 overflow-y-auto">
                    {dashboard.activityLogs.map(a => (
                      <li key={a.id} className="flex gap-3 text-sm">
                        <span className="text-gray-400 text-xs whitespace-nowrap">
                          {a.createdAt ? new Date(a.createdAt).toLocaleString() : ''}
                        </span>
                        <span className="text-gray-700">
                          <span className="font-medium">@{a.actorUsername}</span>: {a.summary}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}
