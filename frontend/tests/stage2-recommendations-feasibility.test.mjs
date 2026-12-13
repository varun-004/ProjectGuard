import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const FRONTEND_ROOT = path.resolve(import.meta.dirname, '..');

test('Stage 2 Item 7: ProjectRecommendations removes hardcoded 85 scores, 100% Passed, and keeps hooks before modal null return', async () => {
    const src = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/ProjectRecommendations.jsx'), 'utf8');
    assert.ok(!src.includes('|| 85'), 'Must not fall back to fabricated 85 scores');
    assert.ok(!src.includes('? 85 :'), 'Must not fall back to fabricated 85 scores');
    assert.ok(!src.includes('Quality Gate: 100% Passed'), 'Must not display hardcoded Quality Gate: 100% Passed');
    assert.ok(!src.includes('Gemini 3.5 Flash'), 'Must not display hardcoded Gemini 3.5 Flash badge');
    assert.ok(src.includes("'Not available'"), 'Missing scores should show Not available');
    assert.ok(src.includes('data?.aiConfigurationStatus'), 'Should display real AI configuration status from API');

    const hookIdx = src.indexOf('setRegMessage(\'\');');
    const nullReturnIdx = src.indexOf('if (!project) return null;');
    assert.ok(hookIdx > 0 && nullReturnIdx > hookIdx, 'ProjectDetailModal hooks must execute before early null return');
});

test('Stage 2 Item 8: ProjectFeasibilityPredictor shows real verified outcome count/status, never literal 0/50', async () => {
    const src = await fs.readFile(path.join(FRONTEND_ROOT, 'src/pages/ProjectFeasibilityPredictor.jsx'), 'utf8');
    assert.ok(!src.includes('(0/50 Verified)'), 'Must not contain hardcoded 0/50 string');
    assert.ok(src.includes('modelStatus?.verifiedRecordsCount'), 'Should display real verifiedRecordsCount from API');
});
