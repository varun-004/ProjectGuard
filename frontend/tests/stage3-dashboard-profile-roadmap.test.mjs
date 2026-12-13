import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const FRONTEND_ROOT = path.resolve(import.meta.dirname, '..');

test('Stage 3 Item 13 & 14: ProjectPlanningRoadmap removes duplicate effort/status controls, hides pipeline_view from students, and discloses no-requirements state', async () => {
    const src = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/ProjectPlanningRoadmap.jsx'), 'utf8');
    assert.ok(!src.includes('Estimate assumes'), 'Must not render silent 6-requirement fallback wording');
    assert.ok(src.includes('No requirements recorded'), 'Must display clear no-requirements state');
    assert.ok(src.includes("user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN'"), 'pipeline_view must remain admin-only');
    assert.ok(src.includes('Manage tasks and log effort'), 'Roadmap should link to single execution page for task updates');
    assert.ok(!src.includes('handleLogTaskEffort'), 'Duplicate task effort logging handler must not exist in Roadmap');
});

test('Stage 3 Item 18: Dashboard & StudentProfile avoid silent catches, cancel async effects, and remove assessment stat + suffix', async () => {
    const dashSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/Dashboard.jsx'), 'utf8');
    const profileSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/StudentProfile.jsx'), 'utf8');

    assert.ok(!dashSrc.includes("recentResults.length + '+'"), 'Must not render misleading N+ assessment count');
    assert.ok(dashSrc.includes('profileError') && dashSrc.includes('assessError'), 'Dashboard must surface visible profile and assessment errors');
    assert.ok(dashSrc.includes('let cancelled = false'), 'Dashboard async effects must clean up on unmount');
    assert.ok(!dashSrc.includes('Take a new assessment'), 'Must not render duplicate /assessments action inside Recent Assessments');

    assert.ok(profileSrc.includes('techLoadError') && profileSrc.includes('skillsLoadError'), 'StudentProfile must expose tech/skills load errors instead of swallowing catches');
    assert.ok(profileSrc.includes("mode === 'error'") && profileSrc.includes('loadError'), 'StudentProfile must render an error state with retry instead of dropping into create mode on 500');
});
