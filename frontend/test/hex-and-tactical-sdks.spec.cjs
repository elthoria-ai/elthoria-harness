'use strict';

const assert = require('node:assert/strict');
const test = require('node:test');

const hexBoard = require('../packages/hex-board/dist/index.cjs');
const hexBoardView = require('../packages/hex-board-view/dist/index.cjs');
const tacticalGrid = require('../packages/tactical-grid/dist/index.cjs');
const tacticalGridView = require('../packages/tactical-grid-view/dist/index.cjs');

function sampleHexSnapshot(revision = 'rev-1') {
  return {
    schemaVersion: hexBoard.HEX_BOARD_SCHEMA,
    mapId: 11,
    campaignId: 7,
    title: 'Borderlands',
    revision,
    coordinateSystem: 'odd-q',
    tiles: [
      { x: 0, y: 0, coordinate: '0,0', terrain: 'plains', name: 'Crossroads' },
      { x: 1, y: 0, coordinate: '1,0', terrain: 'forest', name: null },
      { x: 0, y: 1, coordinate: '0,1', terrain: 'hills', name: null },
      { x: 1, y: 1, coordinate: '1,1', terrain: 'water', name: null }
    ]
  };
}

function sampleTacticalSnapshot(revision = 'rev-2') {
  return {
    schemaVersion: tacticalGrid.TACTICAL_BOARD_SCHEMA,
    savedGridId: 42,
    campaignId: 7,
    gridId: 'grid-42',
    revision,
    audience: 'GM',
    playerSafe: false,
    width: 3,
    height: 3,
    layout: { gridType: 'square' },
    cells: '..#\n...\n...',
    subjects: [
      { kind: 'entity', id: 'hero-1', name: 'Aria', position: { x: 0, y: 0 } },
      { kind: 'entity', id: 'goblin-1', name: 'Goblin', position: { x: 2, y: 1 } }
    ]
  };
}

test('@elthoria/hex-board validates snapshots, serializes commands, and updates session state', async () => {
  const calls = [];
  const client = new hexBoard.HexBoardHttpClient('https://gm.local', {
    async request(method, url, body) {
      calls.push({ method, url, body });
      if (method === 'GET') return sampleHexSnapshot('rev-1');
      const next = sampleHexSnapshot('rev-2');
      next.tiles[0].terrain = body.terrain;
      return {
        schemaVersion: hexBoard.HEX_BOARD_RESULT_SCHEMA,
        commandId: body.commandId,
        snapshot: next
      };
    }
  });
  const seen = [];
  const session = new hexBoard.HexBoardSession(client, snapshot => seen.push(snapshot));
  await session.open(11, 7);
  assert.equal(calls[0].url, 'https://gm.local/api/hex-boards/11?campaignId=7');
  assert.equal(seen.at(-1).revision, 'rev-1');

  await session.setTerrain('0,0', 'mountain', 'cmd-1');
  assert.equal(calls[1].method, 'POST');
  assert.equal(calls[1].url, 'https://gm.local/api/hex-boards/11/commands');
  assert.equal(calls[1].body.expectedRevision, 'rev-1');
  assert.equal(seen.at(-1).revision, 'rev-2');
  assert.equal(seen.at(-1).tiles[0].terrain, 'mountain');

  assert.throws(() => hexBoard.readHexBoardSnapshot({ schemaVersion: 'wrong' }, 11, 7));
  session.dispose();
  assert.equal(seen.at(-1), null);
});

test('@elthoria/hex-board-view computes hex geometry and neighbors for odd-q and odd-r', () => {
  const oddQ = hexBoardView.hexDimensions(40, 'odd-q');
  const oddR = hexBoardView.hexDimensions(40, 'odd-r');
  assert.ok(oddQ.width > oddQ.height);
  assert.ok(oddR.height > oddR.width);
  const pos = hexBoardView.tilePosition({ x: 1, y: 0 }, { minX: 0, minY: 0 }, 40, 'odd-q');
  assert.ok(pos.left > 0 && pos.top > 0);
  const east = hexBoardView.neighborCoordinate({ x: 1, y: 1 }, 'EAST', 'odd-r');
  assert.deepEqual(east, { x: 2, y: 1 });
  const bounds = hexBoardView.getTileBounds(sampleHexSnapshot('rev-3').tiles);
  assert.deepEqual(bounds, { minX: 0, maxX: 1, minY: 0, maxY: 1 });
});

test('@elthoria/tactical-grid computes geometry, validates snapshots, and builds revision-bound intents', async () => {
  const layout = tacticalGrid.normalizeLayout({ gridType: 'square' });
  assert.equal(layout.gridType, 'square');
  assert.equal(tacticalGrid.getDistance({ x: 0, y: 0 }, { x: 2, y: 3 }, 'square'), 5);
  assert.equal(tacticalGrid.areAdjacent({ x: 1, y: 1 }, { x: 2, y: 1 }, 'square'), true);

  const snapshot = tacticalGrid.readTacticalBoardSnapshot(sampleTacticalSnapshot('rev-4'), 42, 7);
  assert.equal(snapshot.savedGridId, 42);
  assert.equal(snapshot.revision, 'rev-4');

  const intent = tacticalGrid.createTacticalIntent(snapshot, {
    type: 'move',
    subject: { kind: 'entity', id: 'hero-1' },
    from: { x: 0, y: 0 },
    to: { x: 1, y: 0 }
  });
  assert.equal(intent.schemaVersion, 'elthoria.tactical-intent.v1');
  assert.equal(intent.revision, 'rev-4');
  assert.deepEqual(intent.to, { x: 1, y: 0 });

  const rendererGrid = tacticalGrid.toTacticalRendererGrid(snapshot);
  assert.equal(rendererGrid.id, 'grid-42');
  assert.equal(rendererGrid.width, 3);
  assert.equal(rendererGrid.height, 3);
  assert.equal(rendererGrid.cells, '..#\n...\n...');

  const calls = [];
  const client = new tacticalGrid.TacticalBoardHttpClient(
    'https://gm.local',
    {
      async request(method, url, body) {
        calls.push({ method, url, body });
        if (method === 'GET') return sampleTacticalSnapshot('rev-4');
        const next = sampleTacticalSnapshot('rev-5');
        next.subjects[0].position = body.to;
        return {
          schemaVersion: tacticalGrid.TACTICAL_RESULT_SCHEMA,
          commandId: body.commandId,
          snapshot: next
        };
      }
    },
    { allowGmProjection: true }
  );
  const snapshots = [];
  const session = new tacticalGrid.TacticalBoardSession(client, snap => snapshots.push(snap));
  await session.open(42, 7);
  await session.move(intent, 'cmd-move-1');
  assert.equal(calls[0].url, 'https://gm.local/api/tactical-boards/42?campaignId=7');
  assert.equal(calls[1].url, 'https://gm.local/api/tactical-boards/42/commands');
  assert.equal(snapshots.at(-1).revision, 'rev-5');
  assert.deepEqual(snapshots.at(-1).subjects[0].position, { x: 1, y: 0 });
  session.dispose();
});

test('@elthoria/tactical-grid-view builds zero-Angular render state and presentation models', () => {
  const snapshot = tacticalGrid.readTacticalBoardSnapshot(sampleTacticalSnapshot('rev-6'), 42, 7);
  const state = tacticalGridView.createTacticalRenderState({
    grid: tacticalGrid.toTacticalRendererGrid(snapshot),
    revision: snapshot.revision,
    layout: snapshot.layout,
    mode: 'controlled',
    cellSize: 32,
    presentation: { showCoordinates: true, fogOfWarEnabled: false }
  });
  assert.equal(state.context.revision, 'rev-6');
  assert.equal(state.mode, 'controlled');
  assert.equal(state.cellSize, 32);
  assert.ok(Object.isFrozen(state));

  const model = new tacticalGridView.TacticalPresentationModel(state);
  assert.equal(model.cell(2, 0), '#');
  assert.match(model.getGridCellClasses(2, 0), /\bwall\b/);
  assert.equal(model.item(model.grid.entities, 0, 0)?.id, 'hero-1');
  assert.equal(model.getContentAsMarker(0, 0)?.type, 'entity');
  assert.match(model.getCellTitle(0, 0), /Aria/);
});
