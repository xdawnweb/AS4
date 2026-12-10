const test = require('node:test');
const assert = require('node:assert/strict');
const { validateBuildArtifact, validateBuildPlan } = require('../src');

test('validates independent host build metadata', () => {
  const artifact = validateBuildArtifact({
    platform: 'windows',
    architecture: 'arm64',
    format: 'swf',
    output: 'release/app.swf'
  });
  assert.equal(artifact.platform, 'windows');
  assert.ok(Object.isFrozen(artifact));
});

test('rejects unknown targets, traversing paths, and duplicate outputs', () => {
  assert.throws(() => validateBuildArtifact({
    platform: 'beos', architecture: 'x64', format: 'swf', output: 'app.swf'
  }), /Unsupported build platform/);
  assert.throws(() => validateBuildArtifact({
    platform: 'linux', architecture: 'x64', format: 'swf', output: '../app.swf'
  }), /Output path/);
  assert.throws(() => validateBuildPlan([
    { platform: 'linux', architecture: 'x64', format: 'swf', output: 'build/app.swf' },
    { platform: 'windows', architecture: 'x64', format: 'swf', output: 'BUILD/app.swf' }
  ]), /Duplicate output path/);
});
