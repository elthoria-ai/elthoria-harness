'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const Module = require('node:module');
const test = require('node:test');
const { buildSync } = require('esbuild');

const { compiledAliases } = require('../tools/build-all.cjs');
const root = path.resolve(__dirname, '..');
const appDir = path.join(root, 'apps/hex-board-host');

const source = path.join(appDir, 'src/host.ts');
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
const { HexBoardHost } = loaded.exports;

function snapshot(revision, terrain = 'plains') {
  return {
    schemaVersion: 'elthoria.hex-board.v1',
    mapId: 9,
    campaignId: 3,
    title: 'Silverwood',
    revision,
    coordinateSystem: 'odd-q',
    tiles: [
      { x: 0, y: 0, coordinate: '0,0', terrain, name: null },
      { x: 1, y: 0, coordinate: '1,0', terrain: 'forest', name: null }
    ]
  };
}

test('HexBoardHost opens, refreshes, submits terrain edit, and disposes cleanly', async () => {
  const view = { snapshot: null };
  let revNum = 1;
  let terrain = 'plains';
  const calls = [];
  const host = new HexBoardHost(
    'http://127.0.0.1:8083',
    {
      async request(method, url, body) {
        calls.push({ method, url, body });
        if (method === 'GET') return snapshot('rev-' + revNum, terrain);
        revNum += 1;
        terrain = body.terrain;
        return {
          schemaVersion: 'elthoria.hex-board-result.v1',
          commandId: body.commandId,
          snapshot: snapshot('rev-' + revNum, terrain)
        };
      }
    },
    view
  );

  await host.open(9, 3);
  assert.equal(view.snapshot.revision, 'rev-1');
  assert.equal(calls[0].url, 'http://127.0.0.1:8083/api/hex-boards/9?campaignId=3');

  await host.setTerrain('0,0', 'swamp', 'cmd-1');
  assert.equal(view.snapshot.revision, 'rev-2');
  assert.equal(view.snapshot.tiles[0].terrain, 'swamp');

  await host.refresh();
  assert.equal(view.snapshot.revision, 'rev-2');

  host.dispose();
  assert.equal(view.snapshot, null);
});

test('hex-board-host dist bundle exists and contains zero Angular symbols', () => {
  const distDir = path.join(appDir, 'dist');
  assert.equal(fs.existsSync(path.join(distDir, 'index.html')), true);
  assert.equal(fs.existsSync(path.join(distDir, 'main.js')), true);
  const builtJs = fs.readFileSync(path.join(distDir, 'main.js'), 'utf8');
  assert.doesNotMatch(builtJs, /ɵɵdefineComponent|@angular\/core|@angular\/compiler/);
});
