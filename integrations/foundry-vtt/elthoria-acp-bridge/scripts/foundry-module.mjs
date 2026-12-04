import { ElthoriaAcpClient, extractFoundrySceneSyncSnapshot } from './acp-client.mjs';

const MODULE_ID = 'elthoria-acp-bridge';

let client = null;
let pendingText = '';

function escapeHtml(text) {
  return String(text ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function gmWhisperIds() {
  return ChatMessage.getWhisperRecipients('GM').map(u => u.id);
}

async function ensureConnected() {
  if (!game.user?.isGM) {
    throw new Error('Elthoria ACP bridge is GM-only');
  }
  if (client?.connected && client.sessionId) {
    return client;
  }
  const url = game.settings.get(MODULE_ID, 'wsUrl');
  const token = game.settings.get(MODULE_ID, 'authToken');
  client = new ElthoriaAcpClient({
    url,
    token,
    onUpdate: params => {
      const update = params?.update;
      if (update?.sessionUpdate === 'agent_message_chunk' && update.content?.type === 'text') {
        pendingText += update.content.text ?? '';
      }
    },
    onPermissionRequest: async params => {
      const title = params?.toolCall?.title ?? 'Elthoria tool action';
      const approved = await Dialog.confirm({
        title: 'Elthoria GM Permission',
        content: `<p>Allow Elthoria to execute <strong>${escapeHtml(title)}</strong>?</p>`
      });
      return {
        outcome: {
          outcome: 'selected',
          optionId: approved ? 'allow_once' : 'reject_once'
        }
      };
    },
    onStatusChange: status => {
      if (status === 'connected') ui.notifications?.info('Connected to Elthoria ACP bridge.');
      else if (status === 'disconnected') ui.notifications?.warn('Disconnected from Elthoria ACP bridge.');
    }
  });
  await client.connect();
  await client.initialize({ name: 'foundry-vtt-elthoria-acp', version: '0.1.0' });
  await client.newSession({});
  return client;
}

async function sendGmPrompt(promptText) {
  const active = await ensureConnected();
  const campaignId = Number(game.settings.get(MODULE_ID, 'campaignId') || 1);
  const includeScene = Boolean(game.settings.get(MODULE_ID, 'includeActiveScene'));
  let sceneContext = null;
  if (includeScene && canvas?.scene) {
    sceneContext = extractFoundrySceneSyncSnapshot(canvas.scene, {
      campaignId,
      audience: 'GM'
    });
  }
  pendingText = '';
  await active.prompt(promptText, sceneContext);
  const narration = pendingText.trim() || '(Elthoria completed the turn with no narration text.)';

  const card = `
    <div class="elthoria-gm-card">
      <header class="elthoria-gm-card-header">
        <strong>Elthoria GM (Private Whisper)</strong>
        <button type="button" class="elthoria-reveal-btn" data-elthoria-reveal="1">Reveal to Players</button>
      </header>
      <div class="elthoria-gm-card-body">${escapeHtml(narration).replaceAll('\n', '<br>')}</div>
    </div>
  `;
  await ChatMessage.create({
    content: card,
    whisper: gmWhisperIds(),
    flags: { [MODULE_ID]: { rawNarration: narration } }
  });
}

Hooks.once('init', () => {
  game.settings.register(MODULE_ID, 'wsUrl', {
    name: 'Elthoria ACP WebSocket URL',
    hint: 'Localhost URL printed by `elthoria acp --ws` (default: ws://127.0.0.1:9188/acp).',
    scope: 'client',
    config: true,
    restricted: true,
    type: String,
    default: 'ws://127.0.0.1:9188/acp'
  });
  game.settings.register(MODULE_ID, 'authToken', {
    name: 'Elthoria ACP Auth Token',
    hint: 'GM-only token printed by `elthoria acp --ws`. Stored locally in your browser client settings.',
    scope: 'client',
    config: true,
    restricted: true,
    type: String,
    default: ''
  });
  game.settings.register(MODULE_ID, 'campaignId', {
    name: 'Elthoria Campaign ID',
    hint: 'Numeric Elthoria campaign ID attached to Foundry scene sync snapshots.',
    scope: 'world',
    config: true,
    restricted: true,
    type: Number,
    default: 1
  });
  game.settings.register(MODULE_ID, 'includeActiveScene', {
    name: 'Attach Active Foundry Scene Snapshot (GM-only)',
    hint: 'Includes current scene grid and token positions (marking hidden tokens privately) with /elthoria prompts.',
    scope: 'world',
    config: true,
    restricted: true,
    type: Boolean,
    default: true
  });
});

Hooks.once('ready', () => {
  const mod = game.modules.get(MODULE_ID);
  if (mod) {
    mod.api = {
      connect: ensureConnected,
      disconnect: () => client?.disconnect(),
      prompt: sendGmPrompt,
      extractSceneSnapshot: (audience = 'GM') =>
        canvas?.scene
          ? extractFoundrySceneSyncSnapshot(canvas.scene, {
              campaignId: Number(game.settings.get(MODULE_ID, 'campaignId') || 1),
              audience
            })
          : null
    };
  }
});

Hooks.on('chatMessage', (_chatLog, messageText) => {
  if (!game.user?.isGM) return true;
  const trimmed = String(messageText ?? '').trim();
  if (!trimmed.startsWith('/elthoria')) return true;
  const promptText = trimmed.slice('/elthoria'.length).trim();
  if (!promptText) {
    ui.notifications?.info('Usage: /elthoria <ask your GM or run a turn>');
    return false;
  }
  sendGmPrompt(promptText).catch(err => {
    ui.notifications?.error(`Elthoria ACP error: ${err.message}`);
  });
  return false;
});

Hooks.on('renderChatMessage', (message, html) => {
  if (!game.user?.isGM) return;
  const root = html?.[0] ?? html;
  const btn = root?.querySelector?.('[data-elthoria-reveal="1"]');
  if (!btn) return;
  btn.addEventListener('click', async () => {
    const raw = message.getFlag(MODULE_ID, 'rawNarration');
    if (!raw) return;
    await ChatMessage.create({
      content: `<div class="elthoria-public-narration">${escapeHtml(raw).replaceAll('\n', '<br>')}</div>`
    });
  });
});
