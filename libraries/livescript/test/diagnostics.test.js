const test = require('node:test');
const assert = require('node:assert/strict');
const { createDiagnostic, formatDiagnostic, formatDiagnostics } = require('../dist/index.js');

test('formats stable source diagnostics', () => {
  const diagnostic = createDiagnostic({
    severity: 'warning',
    message: 'unused value',
    file: 'src/Main.as4',
    line: 4,
    column: 7
  });
  assert.equal(
    formatDiagnostic(diagnostic),
    'src/Main.as4:4:7: warning: unused value'
  );
  assert.equal(formatDiagnostics([diagnostic]), formatDiagnostic(diagnostic));
  assert.ok(Object.isFrozen(diagnostic));
});

test('rejects invalid diagnostic records', () => {
  assert.throws(() => createDiagnostic({
    severity: 'fatal', message: 'bad', file: 'Main.as4', line: 0, column: 1
  }), /Unsupported diagnostic severity/);
  assert.throws(() => formatDiagnostics({}), /must be an array/);
});
