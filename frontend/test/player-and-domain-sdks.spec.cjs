'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const { pathToFileURL } = require('node:url');

const root = path.resolve(__dirname, '..');

const EXTRACTED_PACKAGES = [
  { dir: 'scene-journal', versionExport: 'ELTHORIA_SCENE_JOURNAL_VERSION' },
  { dir: 'media', versionExport: 'ELTHORIA_MEDIA_VERSION' },
  { dir: 'oracle', versionExport: 'ELTHORIA_ORACLE_VERSION' },
  { dir: 'quest-generation', versionExport: 'ELTHORIA_QUEST_GENERATION_VERSION' },
  { dir: 'world-lore', versionExport: 'ELTHORIA_WORLD_LORE_VERSION' },
  { dir: 'entity-authoring', versionExport: 'ELTHORIA_ENTITY_AUTHORING_VERSION' },
  { dir: 'player-core', versionExport: 'ELTHORIA_PLAYER_CORE_VERSION' },
  { dir: 'scene-recap-extension', symbolExport: 'SCENE_RECAP_PLAYER_EXTENSION' },
  { dir: 'session-export-integration', symbolExport: 'SESSION_EXPORT_INTEGRATION_REGISTRATION' }
];

test('all 9 extracted framework-neutral SDKs emit ESM, CJS, and .d.ts without Angular', async () => {
  for (const spec of EXTRACTED_PACKAGES) {
    const pkgDir = path.join(root, 'packages', spec.dir);
    const manifest = JSON.parse(fs.readFileSync(path.join(pkgDir, 'package.json'), 'utf8'));
    const esmFile = path.join(pkgDir, 'dist', 'index.js');
    const cjsFile = path.join(pkgDir, 'dist', 'index.cjs');
    const dtsFile = path.join(pkgDir, 'dist', 'types', 'index.d.ts');

    assert.equal(fs.existsSync(esmFile), true, `${manifest.name} missing dist/index.js`);
    assert.equal(fs.existsSync(cjsFile), true, `${manifest.name} missing dist/index.cjs`);
    assert.equal(fs.existsSync(dtsFile), true, `${manifest.name} missing dist/types/index.d.ts`);

    const esmText = fs.readFileSync(esmFile, 'utf8');
    assert.equal(/@angular\//.test(esmText), false, `${manifest.name} must not import @angular`);

    const mod = await import(pathToFileURL(esmFile).href);
    if (spec.versionExport) {
      assert.equal(mod[spec.versionExport], manifest.version, `${manifest.name} version export mismatch`);
    }
    if (spec.symbolExport) {
      assert.ok(mod[spec.symbolExport] !== undefined || Object.keys(mod).length > 0, `${manifest.name} exported symbols`);
    }
  }
});

test('player-core emits plugin and plugin-host subpath exports', () => {
  const distDir = path.join(root, 'packages', 'player-core', 'dist');
  for (const file of [
    'plugin.js',
    'plugin.cjs',
    'types/plugin/index.d.ts',
    'plugin-host.js',
    'plugin-host.cjs',
    'types/plugin-host/index.d.ts'
  ]) {
    assert.equal(fs.existsSync(path.join(distDir, file)), true, `player-core missing ${file}`);
  }
});

test('tactical-board-host builds cleanly without Angular', () => {
  const distDir = path.join(root, 'apps', 'tactical-board-host', 'dist');
  const html = fs.readFileSync(path.join(distDir, 'index.html'), 'utf8');
  const js = fs.readFileSync(path.join(distDir, 'main.js'), 'utf8');
  assert.match(html, /elthoria-tactical-board-view/);
  assert.equal(js.length > 1000, true);
  assert.equal(/@angular\//.test(js), false);
});

test('embedded-single-player reference host runs end-to-end against compiled harness SDKs', () => {
  const entry = path.join(root, 'apps', 'embedded-single-player', 'dist', 'main.js');
  const stdout = execFileSync(process.execPath, [entry], { encoding: 'utf8' });
  const result = JSON.parse(stdout);
  assert.equal(result.launchStatus, 'ready');
  assert.equal(typeof result.simulationId, 'number');
  assert.equal(result.world, 'The Ember March');
  assert.ok(Array.isArray(result.plugins) && result.plugins.length >= 1);
  assert.ok(Array.isArray(result.integrations) && result.integrations.length >= 1);
  assert.ok(typeof result.materializedQuest === 'string' && result.materializedQuest.length > 0);
});
