'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const Module = require('node:module');
const test = require('node:test');
const { buildSync } = require('esbuild');

const { assertInputs, artifact, compiledAliases } = require('../tools/build-all.cjs');
const root = path.resolve(__dirname, '..');
const appDir = path.join(root, 'apps/elthoria-play-panels');

function loadTsModule(relativePath) {
  const source = path.join(appDir, relativePath);
  const compiled = buildSync({
    entryPoints: [source],
    bundle: true,
    write: false,
    platform: 'node',
    format: 'cjs',
    alias: compiledAliases(),
    tsconfigRaw: { compilerOptions: {} }
  });
  const loaded = new Module(source + '.cjs', module);
  loaded._compile(compiled.outputFiles[0].text, source + '.cjs');
  return loaded.exports;
}

const protocol = loadTsModule('src/protocol.ts');
const { PlayPanelsController } = loadTsModule('src/controller.ts');
const {
  PLAY_PANELS_PROTOCOL,
  readParentMessage,
  readApiBaseUrl,
  readPanelView,
  messageFromParent,
  CANDIDATE_LIMIT
} = protocol;

const origin = 'https://chat.example';
const base = '/api/agents/chat/product/elthoria/proxy';
const attach = patch => ({
  protocol: PLAY_PANELS_PROTOCOL,
  type: 'attach',
  requestId: 'req-1',
  generation: 1,
  scope: { campaignId: 7, simulationId: 9, savedGridId: 3, mapId: 11 },
  runtimeId: 'runtime:1',
  apiBaseUrl: base,
  ...patch
});

function tacticalSnapshot(revision = 'rev-2') {
  return {
    schemaVersion: 'elthoria.tactical-board.v1',
    savedGridId: 3,
    campaignId: 7,
    gridId: 'grid-3',
    revision,
    audience: 'GM',
    playerSafe: false,
    width: 2,
    height: 2,
    layout: { gridType: 'square' },
    cells: '..\n..',
    subjects: [{ kind: 'entity', id: 'hero-1', name: 'Aria', position: { x: 0, y: 0 } }]
  };
}

function hexSnapshot(revision = 'rev-1') {
  return {
    schemaVersion: 'elthoria.hex-board.v1',
    mapId: 11,
    campaignId: 7,
    title: 'Westmarch',
    revision,
    coordinateSystem: 'odd-q',
    tiles: [
      { x: 0, y: 0, coordinate: '0,0', terrain: 'plains', name: null },
      { x: 1, y: 0, coordinate: '1,0', terrain: 'forest', name: 'Elderwood' }
    ]
  };
}

test('attach is exact, bounded, copied, and supports optional mapId', () => {
  const input = attach();
  const result = readParentMessage(input, origin);
  assert.equal(result.apiBaseUrl, origin + base);
  assert.deepEqual(result.scope, input.scope);
  assert.ok(Object.isFrozen(result) && Object.isFrozen(result.scope));
  input.scope.campaignId = 8;
  assert.equal(result.scope.campaignId, 7);
  assert.equal(readApiBaseUrl(origin + base + '/', origin), origin + base);
  assert.equal(CANDIDATE_LIMIT, 12);
  assert.equal(readPanelView(''), 'full');
  assert.equal(readPanelView('#inline-board'), 'inline-board');
  assert.throws(() => readPanelView('#unknown'));
  for (const scope of [
    { campaignId: 1 },
    { campaignId: 1, simulationId: 2 },
    { campaignId: 1, savedGridId: 3 },
    { campaignId: 1, mapId: 4 },
    { campaignId: 1, savedGridId: 3, mapId: 4, simulationId: 2 }
  ]) {
    assert.deepEqual(readParentMessage(attach({ scope }), origin).scope, scope);
  }
});

test('wrong window and foreign origin are ignored before reading hostile data', () => {
  const parent = {};
  let touched = false;
  for (const event of [
    { source: {}, origin, get data() { touched = true; throw new Error('do not read'); } },
    { source: parent, origin: 'https://evil.example', get data() { touched = true; throw new Error(); } }
  ]) {
    touched = false;
    assert.equal(messageFromParent(event, parent, origin), null);
    assert.equal(touched, false);
  }
  assert.equal(messageFromParent({ source: parent, origin: 'null', data: attach() }, parent, origin), null);
  assert.equal(messageFromParent({ source: null, origin, data: attach() }, parent, origin), null);
  assert.equal(messageFromParent({ source: parent, origin, data: attach() }, parent, origin).type, 'attach');
});

test('malformed/unknown fields, accessors, and hostile proxy URLs fail closed', () => {
  const invalid = [
    null, [], 'attach', {},
    attach({ protocol: 'other' }),
    attach({ type: 'persistMove' }),
    attach({ extra: true }),
    attach({ allowGmProjection: true }),
    attach({ mode: 'controlled' }),
    attach({ requestId: '' }),
    attach({ requestId: '<script>' }),
    attach({ generation: 0 }),
    attach({ scope: { campaignId: 7, mapId: 0 } }),
    attach({ scope: { campaignId: 7, mapId: '11' } }),
    attach({ scope: { campaignId: 7, playerId: 8 } }),
    Object.assign(Object.create({ inherited: true }), attach()),
    attach({ [Symbol('unknown')]: true })
  ];
  for (const value of invalid) assert.throws(() => readParentMessage(value, origin));
  const accessor = attach();
  Object.defineProperty(accessor, 'scope', { get() { throw new Error('accessor executed'); } });
  assert.throws(() => readParentMessage(accessor, origin), /accessors/);

  const urls = [
    '', '/api/agents/chat/product/', 'https://evil.example' + base, 'http://127.0.0.1:8080',
    'https://user:pass@chat.example' + base, '//chat.example' + base, 'javascript:alert(1)',
    base + '?campaignId=8', base + '#frag', base + '/../other', base + '/%2e%2e/other',
    base + '/segment.with.dot', base + '/a'.repeat(13)
  ];
  for (const value of urls) assert.throws(() => readApiBaseUrl(value, origin), String(value));
});

test('controller loads tactical board, hex board, and inspection; requires explicit GM opt-in for edits', async () => {
  const parent = {};
  const sent = [];
  const fetches = [];
  let inspected = 0;

  const controller = new PlayPanelsController({
    view: 'full',
    origin,
    parent,
    fetch: async (url, init) => {
      fetches.push({ url, method: init.method, body: init.body ? JSON.parse(init.body) : undefined });
      if (url.endsWith('/api/tactical-boards/3?campaignId=7')) {
        return { ok: true, json: async () => tacticalSnapshot('rev-2') };
      }
      if (url.endsWith('/api/tactical-boards/3/commands')) {
        const next = tacticalSnapshot('rev-3');
        next.subjects[0].position = { x: 1, y: 0 };
        return {
          ok: true,
          json: async () => ({
            schemaVersion: 'elthoria.tactical-board-result.v1',
            commandId: 'cmd-t1',
            snapshot: next
          })
        };
      }
      if (url.endsWith('/api/hex-boards/11?campaignId=7')) {
        return { ok: true, json: async () => hexSnapshot('rev-1') };
      }
      if (url.endsWith('/api/hex-boards/11/commands')) {
        const next = hexSnapshot('rev-2');
        next.tiles[0].terrain = 'mountain';
        return {
          ok: true,
          json: async () => ({
            schemaVersion: 'elthoria.hex-board-result.v1',
            commandId: 'cmd-h1',
            snapshot: next
          })
        };
      }
      return { ok: false, status: 404, json: async () => ({}) };
    },
    send: msg => sent.push(msg),
    changed: () => {},
    createInspectors: () => ({
      async inspect() { inspected++; },
      destroy() {}
    })
  });

  await controller.receive({ source: parent, origin, data: attach() });
  assert.equal(controller.state.snapshot.revision, 'rev-2');
  assert.equal(controller.state.hexSnapshot.revision, 'rev-1');
  assert.equal(controller.state.mode, 'read-only');
  assert.equal(controller.state.hexEditEnabled, false);
  assert.equal(inspected, 1);
  assert.equal(sent.at(-1).status, 'ready');

  // Tactical move requires opt-in, proposal, and explicit GM approval
  controller.setProposalsEnabled(true);
  assert.equal(controller.state.mode, 'controlled');
  controller.propose({
    schemaVersion: 'elthoria.tactical-intent.v1',
    type: 'move',
    gridId: 'grid-3',
    revision: 'rev-2',
    subject: { kind: 'entity', id: 'hero-1' },
    from: { x: 0, y: 0 },
    to: { x: 1, y: 0 }
  });
  assert.ok(controller.state.proposal);
  await controller.persistMove(controller.state.proposal, 'cmd-t1', false);
  assert.equal(controller.state.snapshot.revision, 'rev-2');
  await controller.persistMove(controller.state.proposal, 'cmd-t1', true);
  assert.equal(controller.state.snapshot.revision, 'rev-3');
  assert.equal(controller.state.mode, 'read-only');

  // Hex terrain edit requires opt-in and explicit GM approval
  await controller.persistHexTerrain('0,0', 'mountain', 'cmd-h1', true);
  assert.equal(controller.state.hexSnapshot.revision, 'rev-1');
  controller.setHexEditsEnabled(true);
  await controller.persistHexTerrain('0,0', 'mountain', 'cmd-h1', true);
  assert.equal(controller.state.hexSnapshot.revision, 'rev-2');
  assert.equal(controller.state.hexSnapshot.tiles[0].terrain, 'mountain');
  assert.equal(controller.state.hexEditEnabled, false);

  // Stale generation is rejected
  await controller.receive({ source: parent, origin, data: attach({ generation: 1 }) });
  assert.equal(sent.at(-1).code, 'stale-generation');

  // Disconnect clears owned state
  const disconnectMsg = { ...attach({ type: 'disconnect', generation: 2 }) };
  delete disconnectMsg.apiBaseUrl;
  await controller.receive({ source: parent, origin, data: disconnectMsg });
  assert.equal(controller.state.snapshot, null);
  assert.equal(controller.state.hexSnapshot, null);
  assert.equal(sent.at(-1).status, 'disconnected');
  controller.destroy();
});

test('inline-board view enforces strictly read-only tactical-board-only mode', async () => {
  const parent = {};
  const urls = [];
  let inspectCalled = false;
  const controller = new PlayPanelsController({
    view: 'inline-board',
    origin,
    parent,
    fetch: async url => {
      urls.push(url);
      return { ok: true, json: async () => tacticalSnapshot('rev-2') };
    },
    send: () => {},
    changed: () => {},
    createInspectors: () => ({
      async inspect() { inspectCalled = true; },
      destroy() {}
    })
  });
  await controller.receive({ source: parent, origin, data: attach() });
  assert.equal(urls.length, 1);
  assert.match(urls[0], /\/api\/tactical-boards\/3\?campaignId=7$/);
  assert.equal(inspectCalled, false);
  assert.equal(controller.state.hexSnapshot, null);
  controller.setProposalsEnabled(true);
  controller.setHexEditsEnabled(true);
  assert.equal(controller.state.mode, 'read-only');
  assert.equal(controller.state.hexEditEnabled, false);
  controller.destroy();
});

test('build guards and standalone HTML/JS satisfy strict CSP, zero Angular, and no unsafe DOM APIs', () => {
  for (const file of [
    'src/app/features/board.ts',
    'packages/tactical-grid/src/index.ts',
    'node_modules/@angular/compiler/fesm2022/compiler.mjs',
    'node_modules/@angular/core/fesm2022/core.mjs'
  ]) {
    assert.throws(() => assertInputs({ inputs: { [file]: {} } }));
  }
  assert.doesNotThrow(() =>
    assertInputs({
      inputs: {
        'packages/tactical-grid/dist/index.js': {},
        'packages/hex-board/dist/index.js': {},
        'apps/elthoria-play-panels/src/main.ts': {}
      }
    })
  );
  assert.match(artifact('tactical-grid'), /[\\/]dist[\\/]/);
  assert.match(artifact('hex-board'), /[\\/]dist[\\/]/);
  assert.throws(() => artifact('tactical-grid', './not-an-export'));

  const distDir = path.join(appDir, 'dist');
  for (const asset of ['index.html', 'main.js', 'styles.css']) {
    assert.equal(fs.existsSync(path.join(distDir, asset)), true, 'Missing built asset: ' + asset);
  }

  const shell = fs.readFileSync(path.join(distDir, 'index.html'), 'utf8');
  const main = fs.readFileSync(path.join(appDir, 'src/main.ts'), 'utf8');
  const builtJs = fs.readFileSync(path.join(distDir, 'main.js'), 'utf8');

  assert.match(shell, /connect-src 'self'/);
  assert.match(shell, /script-src 'self'/);
  assert.match(shell, /src="main\.js"/);
  assert.doesNotMatch(shell, /<script(?![^>]*\bsrc=)[^>]*>/);
  assert.doesNotMatch(main, /innerHTML|outerHTML|insertAdjacentHTML|fixture-grid|preview-only|src\/app|@angular/);
  assert.doesNotMatch(main, /postMessage\([^;]*['"]\*['"]/);
  assert.match(main, /event\.isTrusted/);
  assert.doesNotMatch(builtJs, /ɵɵdefineComponent|@angular\/core|@angular\/compiler/);
});

test('installed product-chat-policy.json wires elthoria.play-panels.v1, mapId scopeField, and hex-board proxy routes', () => {
  const policyPath = path.resolve(root, '../elthoria-mcp-server/src/main/harness/product-chat-policy.json');
  const policy = JSON.parse(fs.readFileSync(policyPath, 'utf8'));
  assert.equal(policy.schemaVersion, 'kompile.product-chat-policy.v1');
  assert.equal(policy.id, 'elthoria-play');
  assert.equal(policy.role, 'elthoria-gm');
  assert.equal(policy.ui.panelProtocol, PLAY_PANELS_PROTOCOL);
  assert.deepEqual(
    policy.ui.scopeFields.map(field => field.key),
    ['campaignId', 'simulationId', 'savedGridId', 'mapId']
  );
  assert.equal(policy.domainProxy.runtimeHeader, 'X-Elthoria-Runtime-Id');
  assert.equal(policy.domainProxy.connectionSchema, 'elthoria.play-connection.v1');
  const routeMap = new Map(policy.domainProxy.routes.map(route => [route.path, route]));
  assert.deepEqual(routeMap.get('/api/hex-boards/{mapId}'), {
    path: '/api/hex-boards/{mapId}',
    methods: ['GET'],
    queryParams: ['campaignId']
  });
  assert.deepEqual(routeMap.get('/api/hex-boards/{mapId}/commands'), {
    path: '/api/hex-boards/{mapId}/commands',
    methods: ['POST']
  });
});
