'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');

const packageRoot = path.resolve(__dirname, '..');
const manifest = JSON.parse(
  fs.readFileSync(path.join(packageRoot, 'package.json'), 'utf8')
);

test('publishes a closed framework-neutral runtime surface', () => {
  assert.equal(manifest.name, '@elthoria/integration-runtime');
  assert.match(manifest.version, /^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$/);
  assert.deepEqual(manifest.peerDependencies || {}, {});
  assert.deepEqual(Object.keys(manifest.exports), ['.', './package.json']);
  assert.deepEqual(manifest.files, ['dist', 'README.md']);

  const distFiles = fs.readdirSync(path.join(packageRoot, 'dist')).sort();
  assert.deepEqual(distFiles, [
    'index.cjs',
    'index.cjs.map',
    'index.d.ts',
    'index.d.ts.map',
    'index.js',
    'integration-action-catalog.d.ts',
    'integration-action-catalog.d.ts.map',
    'integration-action-catalog.js',
    'integration-catalog.d.ts',
    'integration-catalog.d.ts.map',
    'integration-catalog.js',
    'integration-runtime-version.d.ts',
    'integration-runtime-version.d.ts.map',
    'integration-runtime-version.js',
    'integration-runtime.d.ts',
    'integration-runtime.d.ts.map',
    'integration-runtime.js'
  ]);
});

test('catalogs and dispatches actions without a framework host', async () => {
  const sourcePath = path.join(
    packageRoot,
    'dist',
    'index.js'
  );
  const runtime = await import(pathToFileUrl(sourcePath));
  const commonJsRuntime = require(path.join(packageRoot, 'dist', 'index.cjs'));
  assert.equal(typeof commonJsRuntime.IntegrationRuntime, 'function');
  const calls = [];
  const errors = [];
  const actions = new runtime.IntegrationActionCatalog({
    entityLabel: 'Player command',
    onError: (error, id) => errors.push([String(error.message), id])
  });

  actions.register({
    id: 'example.copy',
    description: 'Copy a payload',
    execute: value => {
      if (value === undefined) {
        throw new Error('cannot read payload');
      }
      calls.push(value);
      return 'copied';
    }
  });
  assert.deepEqual(actions.list(), [
    { id: 'example.copy', description: 'Copy a payload' }
  ]);
  assert.equal(await actions.execute('example.copy', 'scene'), 'copied');
  assert.deepEqual(calls, ['scene']);
  await assert.rejects(
    actions.execute('missing', undefined),
    /Player command "missing" is not registered/
  );
  await assert.rejects(
    actions.execute('example.copy', undefined),
    /cannot read/
  );
  assert.equal(errors.length, 1);
});

test('composes an integration catalog and publishes lifecycle snapshots', async () => {
  const module = await import(
    pathToFileUrl(path.join(packageRoot, 'dist', 'index.js'))
  );
  const runtime = new module.IntegrationRuntime();
  const adapter = { connect() {} };
  const snapshots = [];
  const unregister = runtime.subscribe(snapshot => snapshots.push(snapshot));
  const remove = runtime.registerIntegration({
    id: 'example.vtt',
    label: 'Example VTT',
    capabilities: ['scene-export'],
    actions: [{ id: 'example.copy', description: 'Copy scene' }],
    adapter
  });
  assert.deepEqual(runtime.snapshot(), {
    integrations: [{
      id: 'example.vtt',
      label: 'Example VTT',
      capabilities: ['scene-export'],
      actions: [{ id: 'example.copy', description: 'Copy scene' }]
    }],
    actions: []
  });
  assert.equal(snapshots.length, 2);
  remove();
  unregister();
});

function pathToFileUrl(filePath) {
  return require('node:url').pathToFileURL(filePath).href;
}
