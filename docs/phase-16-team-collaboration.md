# Phase 16 — Team Collaboration

## 1. Overview
Phase 16 extends ProjectGuard from single-student project planning and execution to multi-member collaborative engineering teams, integrated directly with Phase 11 (`ProjectMilestone`, `ProjectTask`, `TaskEffortLog`) and Phase 15 personalized roadmaps.

## 2. Database Schema
Implemented in `backend/src/main/resources/schema-phases16-19.sql` and JPA entities:
- `project_teams`: Stores team name, description, optional linked `project_id`, unique `invite_code` (`PG-XXXXXXXX`), status, and `created_by_user_id`.
- `team_members`: Tracks membership (`user_id`, `student_profile_id`), `team_role` (`LEAD`, `DEVELOPER`, `REVIEWER`, `TESTER`), `invitation_status` (`PENDING`, `ACTIVE`, `REMOVED`), inviter, and join timestamp.
- `team_discussions`: Shared discussion feed linked to team, optional project, and optional task (`title`, `content`, `category`, `author_user_id`).
- `team_activity_logs`: Immutable team audit trail recording creations, invitations, joins, role changes, project assignments, milestone/task ownership changes, and discussions.
- Extensions to existing Phase 11 tables:
  - `project_milestones`: Added `team_id` and `assigned_to_user_id`.
  - `project_tasks`: Added `team_id` and `assigned_to_user_id`.

## 3. Backend Components
- Entities: `ProjectTeam`, `TeamMember`, `TeamDiscussion`, `TeamActivityLog`, plus team/assignee links on `ProjectMilestone` and `ProjectTask`.
- Enums: `TeamRole`, `TeamInviteStatus`.
- Repositories: `ProjectTeamRepository`, `TeamMemberRepository`, `TeamDiscussionRepository`, `TeamActivityLogRepository`.
- Service: `TeamCollaborationService`.
- Controller: `TeamController` (`/api/teams/**`).
- Phase 11 Integration: `ProjectExecutionService` authorizes active team members on shared project milestones, tasks, and effort logs.

## 4. API Endpoints (`/api/teams`)
- `POST /api/teams` — Create a new team (creator automatically becomes `LEAD` with `ACTIVE` status).
- `GET /api/teams` — List teams where the authenticated user has membership (non-removed).
- `GET /api/teams/{teamId}/dashboard` — Retrieve aggregated team stats, members, milestones, tasks, discussions, and recent activity logs.
- `POST /api/teams/{teamId}/invite` — Invite a user by username or email (`LEAD` or `ADMIN` only).
- `POST /api/teams/{teamId}/accept` — Accept a pending team invitation.
- `POST /api/teams/join` — Join a team using an invite code (`{ "inviteCode": "..." }`).
- `PUT /api/teams/{teamId}/members/{memberId}/role` — Update member role (`LEAD` or `ADMIN` only).
- `DELETE /api/teams/{teamId}/members/{memberId}` — Remove a team member (`LEAD` or `ADMIN` only).
- `PUT /api/teams/{teamId}/project` — Assign or link an authorized project to the team.
- `PUT /api/teams/{teamId}/milestones/{milestoneId}/assign` — Assign milestone ownership to an active team member.
- `PUT /api/teams/{teamId}/tasks/{taskId}/assign` — Assign task ownership to an active team member.
- `PUT /api/teams/{teamId}/tasks/{taskId}/progress` — Update task status/progress as a team member.
- `POST /api/teams/{teamId}/discussions` — Post a discussion entry (optionally tied to a task).

## 5. Frontend Integration
- Service: `frontend/src/services/teamService.js`
- Page: `frontend/src/pages/TeamCollaboration.jsx` (`/teams`)
- Navigation link added to `Navbar.jsx` (`👥 Teams`).

## 6. Security & Isolation
- All endpoints require JWT authentication (`ROLE_STUDENT` or `ROLE_ADMIN`).
- Non-members and `PENDING`/`REMOVED` users receive `AccessDeniedException` (`403`) on team dashboards, discussions, and project/task updates.
- Administrative team operations (inviting, changing roles, removing members, assigning projects/milestones/tasks) are restricted to team `LEAD` (or platform `ADMIN`).

