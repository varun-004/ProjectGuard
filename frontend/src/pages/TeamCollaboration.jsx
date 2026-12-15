import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import teamService from '../services/teamService';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker from '../components/ProjectPicker';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ChartWrapper,
    ConfirmDialog,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    KpiCard,
    PageHeader,
    Select,
    SkeletonCard,
    Textarea,
} from '../components/ui';

const ROLE_OPTIONS = ['LEAD', 'DEVELOPER', 'REVIEWER', 'TESTER'];
const DISCUSSION_CATEGORIES = ['GENERAL', 'TECHNICAL', 'BLOCKER', 'DECISION', 'REVIEW'];

export default function TeamCollaboration() {
    const { projects, activeProjectId } = useActiveProject();
    const [teams, setTeams] = useState([]);
    const [selectedTeam, setSelectedTeam] = useState(null);
    const [dashboard, setDashboard] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    // Forms & modals
    const [showCreateForm, setShowCreateForm] = useState(false);
    const [createForm, setCreateForm] = useState({
        name: '',
        description: '',
        projectId: activeProjectId ? String(activeProjectId) : '',
    });
    const [inviteForm, setInviteForm] = useState({ identifier: '', role: 'DEVELOPER' });
    const [joinCode, setJoinCode] = useState('');
    const [discussionForm, setDiscussionForm] = useState({ title: '', content: '', category: 'GENERAL' });
    const [assignProjectId, setAssignProjectId] = useState(activeProjectId ? String(activeProjectId) : '');
    const [memberToRemove, setMemberToRemove] = useState(null);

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

    useEffect(() => {
        loadTeams();
    }, [loadTeams]);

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
        setError('');
        setSuccess('');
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
        setError('');
        setSuccess('');
        try {
            await teamService.acceptInvite(teamId);
            setSuccess('Invitation accepted. Welcome to the team.');
            await loadTeams();
            await loadDashboard(teamId);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const handleInvite = async (e) => {
        e.preventDefault();
        if (!selectedTeam || !inviteForm.identifier.trim()) return;
        setError('');
        setSuccess('');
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
        setError('');
        setSuccess('');
        try {
            const res = await teamService.joinByCode(joinCode.trim());
            setSuccess(`Joined team "${res.data?.name || ''}".`);
            setJoinCode('');
            await loadTeams();
            if (res.data?.id) await loadDashboard(res.data.id);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const handleUpdateRole = async (memberId, role) => {
        setError('');
        setSuccess('');
        try {
            await teamService.updateMemberRole(selectedTeam.id, memberId, role);
            setSuccess('Member role updated.');
            await loadDashboard(selectedTeam.id);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const confirmRemoveMember = async () => {
        if (!memberToRemove) return;
        setError('');
        setSuccess('');
        try {
            await teamService.removeMember(selectedTeam.id, memberToRemove.id);
            setSuccess('Member removed.');
            setMemberToRemove(null);
            await loadDashboard(selectedTeam.id);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const handleAssignProject = async () => {
        if (!selectedTeam || !assignProjectId) return;
        setError('');
        setSuccess('');
        try {
            await teamService.assignProject(selectedTeam.id, assignProjectId);
            setSuccess('Project assigned to team.');
            setAssignProjectId('');
            await loadTeams();
            await loadDashboard(selectedTeam.id);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const handleAssignMilestone = async (milestoneId, assigneeUserId) => {
        if (!assigneeUserId) return;
        setError('');
        setSuccess('');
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
        setError('');
        setSuccess('');
        try {
            await teamService.assignTask(selectedTeam.id, taskId, Number(assigneeUserId));
            setSuccess('Task assigned.');
            await loadDashboard(selectedTeam.id);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const handlePostDiscussion = async (e) => {
        e.preventDefault();
        if (!selectedTeam || !discussionForm.title.trim() || !discussionForm.content.trim()) return;
        setError('');
        setSuccess('');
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
        <div className="max-w-7xl mx-auto space-y-6 pb-12">
            <ConfirmDialog
                open={Boolean(memberToRemove)}
                onClose={() => setMemberToRemove(null)}
                onConfirm={confirmRemoveMember}
                title="Remove team member"
                description={
                    memberToRemove
                        ? `Remove @${memberToRemove.username || memberToRemove.name} from "${activeTeam?.name}"? They will lose access to shared team tasks and discussions.`
                        : ''
                }
                confirmLabel="Remove Member"
            />

            <PageHeader
                eyebrow="Build Stage"
                icon="users"
                title="Team Collaboration"
                description="Create teams, invite members, assign projects, milestones and tasks, and coordinate team progress."
            />

            {error && <ErrorState message={error} onRetry={loadTeams} />}
            {success && (
                <div role="status" className="p-3.5 bg-success-bg border border-success/30 text-success-fg rounded-card text-sm font-medium">
                    {success}
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-1 space-y-4">
                    <Card>
                        <CardHeader
                            actions={
                                <Button size="md" className="min-h-[44px]" onClick={() => setShowCreateForm(!showCreateForm)}>
                                    <Icon name={showCreateForm ? 'x' : 'plus'} className="w-3.5 h-3.5" />
                                    <span>{showCreateForm ? 'Close' : 'New Team'}</span>
                                </Button>
                            }
                        >
                            <CardTitle>My Teams</CardTitle>
                        </CardHeader>

                        <CardBody className="space-y-4">
                            {showCreateForm && (
                                <form onSubmit={handleCreateTeam} className="p-3.5 bg-accent-soft/60 border border-primary/20 rounded-card space-y-3">
                                    <Input
                                        label="Team Name"
                                        required
                                        value={createForm.name}
                                        onChange={e => setCreateForm(f => ({ ...f, name: e.target.value }))}
                                        placeholder="Enter team name..."
                                    />
                                    <Textarea
                                        label="Description (optional)"
                                        rows={2}
                                        value={createForm.description}
                                        onChange={e => setCreateForm(f => ({ ...f, description: e.target.value }))}
                                        placeholder="Short team summary..."
                                    />
                                    <ProjectPicker
                                        label="Link Project (optional)"
                                        allowEmpty
                                        emptyLabel="Link project later (optional)"
                                        updateContext={false}
                                        value={createForm.projectId}
                                        onChange={(pid) => setCreateForm(f => ({ ...f, projectId: pid ? String(pid) : '' }))}
                                    />
                                    <div className="flex gap-2">
                                        <Button type="submit" size="sm" className="flex-1">Create</Button>
                                        <Button variant="outline" size="sm" onClick={() => setShowCreateForm(false)} className="flex-1">Cancel</Button>
                                    </div>
                                </form>
                            )}

                            <div className="flex gap-2 items-end">
                                <Input
                                    label="Join with invite code"
                                    value={joinCode}
                                    onChange={e => setJoinCode(e.target.value)}
                                    placeholder="Invite code..."
                                    containerClassName="flex-1"
                                />
                                <Button variant="secondary" className="min-h-[44px]" onClick={handleJoinByCode}>Join</Button>
                            </div>

                            {loading ? (
                                <SkeletonCard lines={3} />
                            ) : teams.length === 0 ? (
                                <EmptyState
                                    icon="users"
                                    title="No teams yet"
                                    description="Create a team above or join an existing one using an invite code."
                                />
                            ) : (
                                <ul className="space-y-2">
                                    {teams.map(t => (
                                        <li key={t.id}>
                                            <div
                                                role="button"
                                                tabIndex={0}
                                                onClick={() => selectTeam(t)}
                                                onKeyDown={(e) => {
                                                    if (e.key === 'Enter' || e.key === ' ') {
                                                        e.preventDefault();
                                                        selectTeam(t);
                                                    }
                                                }}
                                                className={`p-3.5 rounded-card border transition-colors cursor-pointer ${
                                                    selectedTeam?.id === t.id
                                                        ? 'border-primary bg-accent-soft/75'
                                                        : 'border-border hover:border-primary/40 hover:bg-surface-secondary'
                                                }`}
                                            >
                                                <div className="flex items-center justify-between gap-2">
                                                    <span className="font-semibold text-sm text-ink-primary">{t.name}</span>
                                                    <Badge size="sm" variant="neutral">{t.currentUserRole}</Badge>
                                                </div>
                                                <div className="text-xs text-ink-secondary mt-1">
                                                    {t.activeMemberCount ?? 0} active members · {t.completedTasks ?? 0}/{t.totalTasks ?? 0} tasks
                                                </div>
                                                {t.projectTitle && (
                                                    <div className="text-xs text-primary mt-1 truncate inline-flex items-center gap-1 max-w-full">
                                                        <Icon name="folderKanban" className="w-3.5 h-3.5 shrink-0" />
                                                        <span className="truncate">{t.projectTitle}</span>
                                                    </div>
                                                )}
                                                {t.currentUserInviteStatus === 'PENDING' && (
                                                    <Button
                                                        size="sm"
                                                        className="mt-2 w-full"
                                                        onClick={(e) => {
                                                            e.stopPropagation();
                                                            handleAcceptInvite(t.id);
                                                        }}
                                                    >
                                                        Accept Invitation
                                                    </Button>
                                                )}
                                            </div>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </CardBody>
                    </Card>
                </div>

                <div className="lg:col-span-2 space-y-4">
                    {!activeTeam ? (
                        <EmptyState
                            icon="users"
                            title="Select a team"
                            description="Choose a team on the left to view its dashboard, members, shared milestones, tasks, and discussions."
                        />
                    ) : activeTeam.currentUserInviteStatus === 'PENDING' ? (
                        <Card padding="lg" className="text-center space-y-3">
                            <h2 className="text-lg font-bold text-ink-primary">Pending Invitation to &ldquo;{activeTeam.name}&rdquo;</h2>
                            <p className="text-sm text-ink-secondary">Accept your invitation to view shared team tasks and discussions.</p>
                            <Button onClick={() => handleAcceptInvite(activeTeam.id)}>Accept Invitation</Button>
                        </Card>
                    ) : (
                        <>
                            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                                <div className="flex flex-wrap items-start justify-between gap-3">
                                    <div className="space-y-2 min-w-0 flex-1">
                                        <div className="flex flex-wrap items-center gap-2">
                                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                                <Icon name="users" className="w-3.5 h-3.5 text-accent" />
                                                <span>Team Command</span>
                                            </span>
                                            <Badge size="sm" variant="success">{activeTeam.status || 'ACTIVE'}</Badge>
                                        </div>
                                        <h2 className="text-xl font-bold text-ink-on-dark break-words">{activeTeam.name}</h2>
                                        {activeTeam.description && <p className="text-sm text-ink-secondary-on-dark break-words">{activeTeam.description}</p>}
                                        {activeTeam.projectTitle && (
                                            <div className="text-xs text-ink-secondary-on-dark font-medium flex flex-wrap items-center gap-3 pt-1">
                                                <span className="break-words">Linked Project: <strong className="text-ink-on-dark">{activeTeam.projectTitle}</strong></span>
                                                {activeTeam.projectId && (
                                                    <>
                                                        <Link to={`/risks/${activeTeam.projectId}`} className="inline-flex items-center min-h-[44px] sm:min-h-0 text-ink-on-dark underline hover:text-accent">
                                                            Execution &amp; Risks
                                                        </Link>
                                                        <Link to={`/roadmap/${activeTeam.projectId}`} className="inline-flex items-center min-h-[44px] sm:min-h-0 text-ink-on-dark underline hover:text-accent">
                                                            Roadmap
                                                        </Link>
                                                    </>
                                                )}
                                            </div>
                                        )}
                                        {activeTeam.inviteCode && (
                                            <div className="mt-1 inline-flex items-center gap-1.5 bg-sidebar-hover border border-white/15 px-3 py-1.5 rounded-control text-xs text-ink-secondary-on-dark">
                                                <Icon name="lock" className="w-3.5 h-3.5 text-accent" />
                                                <span>Invite code:</span>
                                                <span className="font-mono font-bold text-ink-on-dark">{activeTeam.inviteCode}</span>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            </section>

                            {dashboard && (
                                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                                    <KpiCard icon="users" label="Active Members" value={activeTeam.activeMemberCount ?? 0} sub="Accepted collaborators" tone="primary" />
                                    <KpiCard icon="flag" label="Milestones" value={`${dashboard.completedMilestones ?? 0}/${dashboard.totalMilestones ?? 0}`} sub="Completed vs total" tone="info" />
                                    <KpiCard icon="clipboardCheck" label="Tasks Done" value={`${dashboard.completedTasks ?? 0}/${dashboard.totalTasks ?? 0}`} sub="Shared deliverables" tone="success" />
                                    <KpiCard icon="clock" label="Logged / Est" value={`${dashboard.totalLoggedHours ?? 0}h`} sub={`of ${dashboard.totalEstimatedHours ?? 0}h estimated`} tone="warning" />
                                </div>
                            )}

                            {dashboard && acceptedMembers.length > 0 && (
                                <ChartWrapper
                                    title="Member Task Completion Telemetry"
                                    subtitle="Recorded completed tasks vs assigned workload per active member"
                                    items={acceptedMembers.map((m) => {
                                        const total = m.assignedTasksCount || 0;
                                        const done = m.completedTasksCount || 0;
                                        const pct = total > 0 ? Math.round((done / total) * 100) : 0;
                                        return {
                                            label: `@${m.username}`,
                                            value: pct,
                                            text: `${done}/${total} tasks · ${m.loggedHours ?? 0}h`,
                                            tone: pct === 100 && total > 0 ? 'success' : 'primary',
                                        };
                                    })}
                                    valueSuffix="%"
                                    ariaLabel="Member task completion breakdown"
                                />
                            )}

                            <Card>
                                <CardHeader>
                                    <CardTitle>Team Members</CardTitle>
                                </CardHeader>
                                <CardBody className="space-y-4">
                                    <ul className="space-y-2">
                                        {members.map(m => (
                                            <li key={m.id} className="flex flex-wrap items-center justify-between gap-2 p-3 rounded-card bg-surface-secondary border border-border">
                                                <div className="text-sm">
                                                    <span className="font-semibold text-ink-primary">{m.name || m.username}</span>
                                                    <span className="ml-2 text-xs text-ink-muted-text">@{m.username}</span>
                                                    <span className="ml-2 text-xs text-ink-secondary">
                                                        · {m.completedTasksCount}/{m.assignedTasksCount} tasks · {m.loggedHours}h
                                                    </span>
                                                </div>
                                                <div className="flex items-center gap-2">
                                                    <Badge size="sm" variant={m.invitationStatus === 'ACTIVE' ? 'success' : 'warning'}>
                                                        {m.invitationStatus}
                                                    </Badge>
                                                    {isLead ? (
                                                        <>
                                                            <select
                                                                aria-label={`Role for ${m.username}`}
                                                                value={m.role}
                                                                onChange={e => handleUpdateRole(m.id, e.target.value)}
                                                                className="min-h-[44px] sm:min-h-[34px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-1.5 bg-surface text-ink-primary"
                                                            >
                                                                {ROLE_OPTIONS.map(r => <option key={r} value={r}>{r}</option>)}
                                                            </select>
                                                            <Button
                                                                variant="danger-outline"
                                                                size="md"
                                                                className="min-h-[44px] sm:min-h-[34px]"
                                                                onClick={() => setMemberToRemove(m)}
                                                            >
                                                                Remove
                                                            </Button>
                                                        </>
                                                    ) : (
                                                        <Badge size="sm" variant="primary">{m.role}</Badge>
                                                    )}
                                                </div>
                                            </li>
                                        ))}
                                    </ul>

                                    {isLead && (
                                        <form onSubmit={handleInvite} className="pt-3 border-t border-divider flex flex-wrap gap-2 items-end">
                                            <Input
                                                label="Invite member"
                                                value={inviteForm.identifier}
                                                onChange={e => setInviteForm(f => ({ ...f, identifier: e.target.value }))}
                                                placeholder="Username or email to invite..."
                                                containerClassName="flex-1 min-w-[200px]"
                                            />
                                            <Select
                                                label="Role"
                                                value={inviteForm.role}
                                                onChange={e => setInviteForm(f => ({ ...f, role: e.target.value }))}
                                            >
                                                {ROLE_OPTIONS.map(r => <option key={r} value={r}>{r}</option>)}
                                            </Select>
                                            <Button type="submit" className="min-h-[44px]">Invite</Button>
                                        </form>
                                    )}
                                </CardBody>
                            </Card>

                            {isLead && projects.length > 0 && (
                                <Card>
                                    <CardHeader>
                                        <CardTitle>Assign / Switch Team Project</CardTitle>
                                    </CardHeader>
                                    <CardBody>
                                        <div className="flex flex-wrap gap-2 items-end">
                                            <ProjectPicker
                                                label={null}
                                                allowEmpty
                                                emptyLabel="Select a project..."
                                                updateContext={false}
                                                value={assignProjectId}
                                                onChange={(pid) => setAssignProjectId(pid ? String(pid) : '')}
                                                className="flex-1 min-w-[220px]"
                                            />
                                            <Button onClick={handleAssignProject} className="min-h-[44px]">Assign</Button>
                                        </div>
                                    </CardBody>
                                </Card>
                            )}

                            {dashboard && (dashboard.milestones?.length > 0 || dashboard.tasks?.length > 0) && (
                                <Card>
                                    <CardHeader>
                                        <CardTitle>Milestones &amp; Task Ownership</CardTitle>
                                    </CardHeader>
                                    <CardBody className="space-y-4">
                                        {dashboard.milestones?.length > 0 && (
                                            <div>
                                                <div className="text-xs font-semibold text-ink-muted-text uppercase mb-2">Milestones</div>
                                                <ul className="space-y-2">
                                                    {dashboard.milestones.map(ms => (
                                                        <li key={ms.id} className="flex flex-wrap items-center justify-between gap-2 p-3 bg-surface-secondary border border-border rounded-card text-sm">
                                                            <div>
                                                                <span className="font-medium text-ink-primary">{ms.title}</span>
                                                                <span className="ml-2 text-xs text-ink-secondary">({ms.status})</span>
                                                                {ms.assignedToUsername && (
                                                                    <span className="ml-2 text-xs font-medium text-primary">→ @{ms.assignedToUsername}</span>
                                                                )}
                                                            </div>
                                                            {isLead && (
                                                                <select
                                                                    aria-label={`Assign owner for ${ms.title}`}
                                                                    defaultValue={ms.assignedToUserId || ''}
                                                                    onChange={e => handleAssignMilestone(ms.id, e.target.value)}
                                                                    className="min-h-[44px] sm:min-h-[34px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-1.5 bg-surface text-ink-primary"
                                                                >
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
                                                <div className="text-xs font-semibold text-ink-muted-text uppercase mb-2">Tasks</div>
                                                <ul className="space-y-2">
                                                    {dashboard.tasks.map(task => (
                                                        <li key={task.id} className="flex flex-wrap items-center justify-between gap-2 p-3 bg-surface-secondary border border-border rounded-card text-sm">
                                                            <div>
                                                                <span className="font-medium text-ink-primary">{task.title}</span>
                                                                {task.assignedToUsername && (
                                                                    <span className="ml-2 text-xs font-medium text-primary">→ @{task.assignedToUsername}</span>
                                                                )}
                                                            </div>
                                                            <div className="flex flex-wrap items-center gap-2">
                                                                <Badge size="sm" variant="neutral">{task.status}</Badge>
                                                                <Link
                                                                    to={activeTeam?.projectId ? `/risks/${activeTeam.projectId}` : '/risks'}
                                                                    className="inline-flex items-center min-h-[44px] sm:min-h-0 px-2 text-sm sm:text-xs text-primary hover:underline font-medium whitespace-nowrap"
                                                                >
                                                                    Update status / log effort →
                                                                </Link>
                                                                {isLead && (
                                                                    <select
                                                                        aria-label={`Assign ${task.title} to member`}
                                                                        defaultValue={task.assignedToUserId || ''}
                                                                        onChange={e => handleAssignTask(task.id, e.target.value)}
                                                                        className="min-h-[44px] sm:min-h-[34px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-1.5 bg-surface text-ink-primary"
                                                                    >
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
                                    </CardBody>
                                </Card>
                            )}

                            <Card>
                                <CardHeader>
                                    <CardTitle className="flex items-center gap-2">
                                        <Icon name="users" className="w-4 h-4 text-primary" />
                                        <span>Team Discussions</span>
                                    </CardTitle>
                                </CardHeader>
                                <CardBody className="space-y-4">
                                    <div className="space-y-3 max-h-60 overflow-y-auto">
                                        {(!dashboard?.discussions || dashboard.discussions.length === 0) ? (
                                            <p className="text-ink-muted-text text-sm text-center py-4">No discussion messages yet.</p>
                                        ) : dashboard.discussions.map(d => (
                                            <div key={d.id} className="flex gap-3">
                                                <div className="w-8 h-8 rounded-full bg-accent-soft border border-primary/20 flex items-center justify-center text-primary text-xs font-bold shrink-0">
                                                    {(d.authorUsername || 'U')[0].toUpperCase()}
                                                </div>
                                                <div className="flex-1 bg-surface-secondary border border-border rounded-card p-3">
                                                    <div className="flex items-center justify-between text-xs text-ink-secondary mb-1">
                                                        <span>
                                                            <span className="font-semibold text-ink-primary">{d.authorUsername}</span>
                                                            {' · '}{d.createdAt ? new Date(d.createdAt).toLocaleString() : ''}
                                                        </span>
                                                        <Badge size="sm" variant="primary">{d.category}</Badge>
                                                    </div>
                                                    <div className="text-sm font-semibold text-ink-primary">{d.title}</div>
                                                    <p className="text-sm text-ink-secondary mt-0.5">{d.content}</p>
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                    <form onSubmit={handlePostDiscussion} className="space-y-2.5 border-t border-divider pt-3">
                                        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                                            <Input
                                                label="Topic / Title"
                                                required
                                                value={discussionForm.title}
                                                onChange={e => setDiscussionForm(f => ({ ...f, title: e.target.value }))}
                                                placeholder="Topic or decision summary..."
                                                containerClassName="sm:col-span-2"
                                            />
                                            <Select
                                                label="Category"
                                                value={discussionForm.category}
                                                onChange={e => setDiscussionForm(f => ({ ...f, category: e.target.value }))}
                                            >
                                                {DISCUSSION_CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
                                            </Select>
                                        </div>
                                        <div className="flex gap-2 items-end">
                                            <Input
                                                label="Message"
                                                required
                                                value={discussionForm.content}
                                                onChange={e => setDiscussionForm(f => ({ ...f, content: e.target.value }))}
                                                placeholder="Write your message..."
                                                containerClassName="flex-1"
                                            />
                                            <Button type="submit" className="min-h-[44px]">Post</Button>
                                        </div>
                                    </form>
                                </CardBody>
                            </Card>

                            {dashboard?.activityLogs?.length > 0 && (
                                <Card>
                                    <CardHeader>
                                        <CardTitle className="flex items-center gap-2">
                                            <Icon name="clock" className="w-4 h-4 text-primary" />
                                            <span>Activity History</span>
                                        </CardTitle>
                                    </CardHeader>
                                    <CardBody>
                                        <ul className="space-y-2 max-h-48 overflow-y-auto">
                                            {dashboard.activityLogs.map(a => (
                                                <li key={a.id} className="flex flex-wrap gap-2 text-sm">
                                                    <span className="text-ink-muted-text text-xs whitespace-nowrap">
                                                        {a.createdAt ? new Date(a.createdAt).toLocaleString() : ''}
                                                    </span>
                                                    <span className="text-ink-primary">
                                                        <span className="font-semibold">@{a.actorUsername}</span>: {a.summary}
                                                    </span>
                                                </li>
                                            ))}
                                        </ul>
                                    </CardBody>
                                </Card>
                            )}
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}
