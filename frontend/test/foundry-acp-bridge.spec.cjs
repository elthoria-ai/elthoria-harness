'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const moduleUrl = pathToFileURL(
  path.resolve(__dirname, '../../integrations/foundry-vtt/elthoria-acp-bridge/scripts/acp-client.mjs')
).href;

test('extractFoundrySceneSyncSnapshot enforces GM vs PLAYER visibility and hidden token stripping', async () => {
  const { extractFoundrySceneSyncSnapshot, VTT_SCENE_SYNC_SCHEMA } = await import(moduleUrl);

  const mockScene = {
    id: 'scene-pier',
    name: 'Greywater Pier',
    width: 2000,
    height: 1500,
    grid: { size: 100, type: 1 },
    tokens: [
      { id: 'tok-1', actorId: 'act-1', name: 'Rowan', x: 200, y: 300, elevation: 0, disposition: 1, hidden: false, actor: { statuses: new Set(['bless']) } },
      { id: 'tok-2', actorId: 'act-2', name: 'Shadow Rogue', x: 700, y: 400, elevation: 5, disposition: -1, hidden: true, actor: { statuses: new Set(['invisible']) } }
    ]
  };

  const gmSnap = extractFoundrySceneSyncSnapshot(mockScene, {
    campaignId: 7,
    audience: 'GM',
    revision: 'rev-1',
    gmNotes: 'Ambush behind crate'
  });
  assert.equal(gmSnap.schemaVersion, VTT_SCENE_SYNC_SCHEMA);
  assert.equal(gmSnap.playerSafe, false);
  assert.equal(gmSnap.width, 20);
  assert.equal(gmSnap.height, 15);
  assert.equal(gmSnap.tokens.length, 2);
  assert.equal(gmSnap.tokens[1].hidden, true);
  assert.equal(gmSnap.gmNotes, 'Ambush behind crate');

  const playerSnap = extractFoundrySceneSyncSnapshot(mockScene, {
    campaignId: 7,
    audience: 'PLAYER',
    revision: 'rev-1',
    gmNotes: 'Should be stripped'
  });
  assert.equal(playerSnap.playerSafe, true);
  assert.equal(playerSnap.gmNotes, null);
  assert.equal(playerSnap.tokens.length, 1);
  assert.equal(playerSnap.tokens[0].name, 'Rowan');
});

test('ElthoriaAcpClient completes ACP v1 initialize, session/new, prompt, and streaming updates', async () => {
  const { ElthoriaAcpClient } = await import(moduleUrl);

  const sent = [];
  let fakeWs;
  const updates = [];

  const client = new ElthoriaAcpClient({
    url: 'ws://127.0.0.1:9188/acp',
    token: 'secret-tok',
    onUpdate: params => updates.push(params),
    webSocketFactory: target => {
      assert.equal(target, 'ws://127.0.0.1:9188/acp?token=secret-tok');
      fakeWs = {
        readyState: 1,
        send(raw) {
          const msg = JSON.parse(raw);
          sent.push(msg);
          if (msg.method === 'initialize') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { protocolVersion: 1 } }) });
          } else if (msg.method === 'session/new') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { sessionId: 'sess-42' } }) });
          } else if (msg.method === 'session/prompt') {
            this.onmessage({
              data: JSON.stringify({
                jsonrpc: '2.0',
                method: 'session/update',
                params: {
                  sessionId: 'sess-42',
                  update: { sessionUpdate: 'agent_message_chunk', content: { type: 'text', text: 'Fog rolls across the pier.' } }
                }
              })
            });
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { stopReason: 'end_turn' } }) });
          }
        },
        close() {
          this.readyState = 3;
          if (this.onclose) this.onclose();
        }
      };
      queueMicrotask(() => fakeWs.onopen && fakeWs.onopen());
      return fakeWs;
    }
  });

  await client.connect();
  const init = await client.initialize();
  assert.equal(init.protocolVersion, 1);

  const created = await client.newSession({});
  assert.equal(created.sessionId, 'sess-42');

  const promptResult = await client.prompt('Describe the dock', { schemaVersion: 'elthoria.vtt-scene-sync.v1' });
  assert.equal(promptResult.stopReason, 'end_turn');
  assert.equal(updates.length, 1);
  assert.equal(updates[0].update.content.text, 'Fog rolls across the pier.');
  assert.equal(sent[2].params.prompt.length, 2);

  client.disconnect();
  assert.equal(client.connected, false);
});
