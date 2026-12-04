'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const moduleRoot = path.resolve(__dirname, '../../integrations/foundry-vtt/elthoria-acp-bridge');
const moduleUrl = pathToFileURL(path.join(moduleRoot, 'scripts/acp-client.mjs')).href;
const publishedFoundryDir = path.resolve(__dirname, '../../docs/public/foundry');

test('resolveConnectionTarget supports separate URL + token AND pasted full Connect URLs', async () => {
  const { resolveConnectionTarget } = await import(moduleUrl);

  const separate = resolveConnectionTarget('ws://127.0.0.1:9188/acp', 'tok-123');
  assert.equal(separate.fullUrl, 'ws://127.0.0.1:9188/acp?token=tok-123');
  assert.equal(separate.baseUrl, 'ws://127.0.0.1:9188/acp');
  assert.equal(separate.healthUrl, 'http://127.0.0.1:9188/health');
  assert.equal(separate.token, 'tok-123');

  // Pasting the Connect URL directly into the WebSocket URL field with blank token box works cleanly.
  const embedded = resolveConnectionTarget('ws://127.0.0.1:9188/acp?token=pasted-tok', '');
  assert.equal(embedded.fullUrl, 'ws://127.0.0.1:9188/acp?token=pasted-tok');
  assert.equal(embedded.token, 'pasted-tok');

  // Explicit token overrides embedded query parameter cleanly without duplicating ?token=.
  const overridden = resolveConnectionTarget('ws://127.0.0.1:9188/acp?token=old', 'new-tok');
  assert.equal(overridden.fullUrl, 'ws://127.0.0.1:9188/acp?token=new-tok');

  assert.throws(() => resolveConnectionTarget('ws://127.0.0.1:9188/acp', ''), /auth token is required/i);
  assert.throws(() => resolveConnectionTarget('http://127.0.0.1:9188/acp', 'tok'), /ws:\/\/ or wss:\/\//i);
});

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

test('ElthoriaAcpClient completes ACP v1 handshake, prompt, session/list, resume, setModel, cancel & permission requests', async () => {
  const { ElthoriaAcpClient } = await import(moduleUrl);

  const sent = [];
  let fakeWs;
  const updates = [];
  const permissionRequests = [];

  const client = new ElthoriaAcpClient({
    url: 'ws://127.0.0.1:9188/acp?token=secret-tok',
    onUpdate: params => updates.push(params),
    onPermissionRequest: async params => {
      permissionRequests.push(params);
      return { outcome: { outcome: 'selected', optionId: 'allow_once' } };
    },
    webSocketFactory: target => {
      assert.equal(target, 'ws://127.0.0.1:9188/acp?token=secret-tok');
      fakeWs = {
        readyState: 1,
        send(raw) {
          const msg = JSON.parse(raw);
          sent.push(msg);
          if (msg.method === 'initialize') {
            this.onmessage({
              data: JSON.stringify({
                jsonrpc: '2.0',
                id: msg.id,
                result: { protocolVersion: 1, agentInfo: { name: 'kompile', version: '0.1.0' } }
              })
            });
          } else if (msg.method === 'session/new') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { sessionId: 'sess-42' } }) });
          } else if (msg.method === 'session/list') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { sessions: [{ sessionId: 'sess-42' }] } }) });
          } else if (msg.method === 'session/resume') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: { sessionId: msg.params.sessionId } }) });
          } else if (msg.method === 'session/set_model') {
            this.onmessage({ data: JSON.stringify({ jsonrpc: '2.0', id: msg.id, result: {} }) });
          } else if (msg.method === 'session/prompt') {
            this.onmessage({
              data: JSON.stringify({
                jsonrpc: '2.0',
                id: 999,
                method: 'session/request_permission',
                params: { toolCall: { title: 'Roll Perception' } }
              })
            });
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
          if (this.onclose) this.onclose({});
        }
      };
      queueMicrotask(() => fakeWs.onopen && fakeWs.onopen());
      return fakeWs;
    }
  });

  await client.connect();
  const init = await client.initialize();
  assert.equal(init.protocolVersion, 1);
  assert.equal(client.serverInfo.name, 'kompile');

  const created = await client.newSession({});
  assert.equal(created.sessionId, 'sess-42');

  const listed = await client.listSessions();
  assert.equal(listed.sessions.length, 1);

  await client.setModel('gpt-5.6-sol');
  await client.resumeSession('sess-99');
  assert.equal(client.sessionId, 'sess-99');

  const promptResult = await client.prompt('Describe the dock', { schemaVersion: 'elthoria.vtt-scene-sync.v1' });
  assert.equal(promptResult.stopReason, 'end_turn');
  assert.equal(updates.length, 1);
  assert.equal(updates[0].update.content.text, 'Fog rolls across the pier.');
  assert.equal(permissionRequests.length, 1);

  client.cancel();
  assert.ok(sent.some(m => m.method === 'session/cancel' && m.params.sessionId === 'sess-99'));

  client.disconnect();
  assert.equal(client.connected, false);
});

test('Foundry module manifest and packaged GitHub Pages artifacts are valid and in sync', () => {
  const srcManifest = JSON.parse(fs.readFileSync(path.join(moduleRoot, 'module.json'), 'utf8'));
  assert.equal(srcManifest.id, 'elthoria-acp-bridge');
  assert.equal(srcManifest.manifest, 'https://elthoria-ai.github.io/elthoria-harness/foundry/module.json');
  assert.equal(srcManifest.download, 'https://elthoria-ai.github.io/elthoria-harness/foundry/elthoria-acp-bridge.zip');
  for (const rel of [...srcManifest.esmodules, ...srcManifest.styles]) {
    assert.ok(fs.existsSync(path.join(moduleRoot, rel)), `Missing declared module asset: ${rel}`);
  }

  const publishedManifestPath = path.join(publishedFoundryDir, 'module.json');
  const publishedZipPath = path.join(publishedFoundryDir, 'elthoria-acp-bridge.zip');
  const publishedShaPath = path.join(publishedFoundryDir, 'elthoria-acp-bridge.zip.sha256');
  assert.ok(fs.existsSync(publishedManifestPath), 'Missing docs/public/foundry/module.json');
  assert.ok(fs.existsSync(publishedZipPath), 'Missing docs/public/foundry/elthoria-acp-bridge.zip');
  assert.ok(fs.existsSync(publishedShaPath), 'Missing docs/public/foundry/elthoria-acp-bridge.zip.sha256');

  const publishedManifest = JSON.parse(fs.readFileSync(publishedManifestPath, 'utf8'));
  assert.deepEqual(publishedManifest, srcManifest);
  assert.ok(fs.statSync(publishedZipPath).size > 1000, 'Packaged Foundry ZIP looks unexpectedly empty');
});
