import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const FRONTEND_ROOT = path.resolve(import.meta.dirname, '..');

test('Public-Data Risk Model UI renders isolated non-verified benchmark with mandatory label and honest error/unavailable states', async () => {
    const predictorSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/ProjectFeasibilityPredictor.jsx'), 'utf8');
    const svcSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/services/mlModelService.js'), 'utf8');

    assert.ok(
        predictorSrc.includes('Estimated from public IT-project data. Not a ProjectGuard-verified model.'),
        'Feasibility page must show mandatory non-verified public-data disclaimer'
    );
    assert.ok(predictorSrc.includes('Public-data risk model unavailable'), 'Must render explicit unavailable state when model artifact is missing');
    assert.ok(predictorSrc.includes('Insufficient real inputs for public-data estimate'), 'Must disclose missing inputs without inventing defaults');
    assert.ok(predictorSrc.includes('Majority Baseline:'), 'Must compare held-out accuracy against majority baseline');
    assert.ok(predictorSrc.includes('Per-Class Recall:'), 'Must disclose per-class recall including high-risk limitations');
    assert.ok(svcSrc.includes('/ml-model/public-risk/status'), 'mlModelService must call isolated /ml-model/public-risk/status endpoint');
    assert.ok(svcSrc.includes('/ml-model/public-risk/project/'), 'mlModelService must call isolated /ml-model/public-risk/project/{id} endpoint');
});

