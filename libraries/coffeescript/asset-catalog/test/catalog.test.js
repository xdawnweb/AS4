const test = require('node:test');
const assert = require('node:assert/strict');
const { createCatalog, normalizeAssetPath } = require('../src');

test('creates an immutable normalized asset catalog', () => {
  const catalog = createCatalog([
    { id: 'hero-image', path: 'images/hero.png', mimeType: 'image/png' },
    { id: 'level-one', path: 'levels/one.json', sha256: 'A'.repeat(64) }
  ]);
  assert.equal(catalog[0].path, 'images/hero.png');
  assert.equal(catalog[1].sha256, 'a'.repeat(64));
  assert.ok(Object.isFrozen(catalog));
  assert.ok(Object.isFrozen(catalog[0]));
});

test('rejects unsafe and duplicate paths and identifiers', () => {
  for (const path of ['/absolute/file', 'images/../secret', 'images//hero', 'images\\hero']) {
    assert.throws(() => normalizeAssetPath(path), TypeError);
  }
  assert.throws(() => createCatalog([
    { id: 'same', path: 'images/a.png' },
    { id: 'same', path: 'images/b.png' }
  ]), /Duplicate asset id/);
  assert.throws(() => createCatalog([
    { id: 'first', path: 'images/a.png' },
    { id: 'second', path: 'images/a.png' }
  ]), /Duplicate asset path/);
});
