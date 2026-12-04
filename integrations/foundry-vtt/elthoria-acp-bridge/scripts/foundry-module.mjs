import {
  ElthoriaAcpClient,
  extractFoundrySceneSyncSnapshot,
  resolveConnectionTarget
} from './acp-client.mjs';

const MODULE_ID = 'elthoria-acp-bridge';
const MODULE_VERSION = '0.2.0';

let client = null;
let activeTurn = null;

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

async function confirmDialog(title, htmlContent) {
  if (globalThis.foundry?.applications?.api?.DialogV2?.confirm) {
    return Boolean(await globalThis.foundry.applications.api.DialogV2.confirm({
      window: { title },
      content: htmlContent
    }));
  }
  return Boolean(await Dialog.confirm({ title, content: htmlContent }));
}

function renderCardHtml({ state = 'done', narration = '', statusLine = '', label = 'Elthoria GM (Private Whisper)' }) {
  const isStreaming = state === 'streaming';
  const body = narration
    ? escapeHtml(narration).replaceAll('\n', '<br>')
    : (isStreaming ? '<em>Elthoria GM is thinking…</em>' : '<em>(Elthoria completed the turn with no narration text.)</em>');
  const actionButton = isStreaming
    ? '<button type="button" class="elthoria-cancel-btn" data-elthoria-cancel="1">Cancel</button>'
    : '<button type="button" class="elthoria-reveal-btn" data-elthoria-reveal="1">Reveal to Players</button>';
  const statusBadge = statusLine
    ? `<div class="elthoria-gm-status">${escapeHtml(statusLine)}</div>`
    : '';

  return `
    <div class="elthoria-gm-card ${isStreaming ? 'is-streaming' : 'is-complete'}">
      <header class="elthoria-gm-card-header">
        <strong>${escapeHtml(label)}</strong>
        ${actionButton}
      </header>
      ${statusBadge}
      <div class="elthoria-gm-card-body">${body}</div>
    </div>
  `;
}

async function postGmWhisper(html, flags = {}) {
  return ChatMessage.create({
    content: html,
    whisper: gmWhisperIds(),
    flags: { [MODULE_ID]: flags }
  });
}

async function ensureConnected({ forceReconnect = false } = {}) {
  if (!game.user?.isGM) {
    throw new Error('Elthoria ACP bridge is GM-only');
  }
  if (forceReconnect && client) {
    client.disconnect();
    client = null;
  }
  if (client?.connected && client.sessionId) {
    return client;
  }

  const url = game.settings.get(MODULE_ID, 'wsUrl');
  const token = game.settings.get(MODULE_ID, 'authToken');
  // Validate early so missing tokens produce a clear GM notification.
  resolveConnectionTarget(url, token);

  client = new ElthoriaAcpClient({
    url,
    token,
    onUpdate: params => {
      const update = params?.update;
      if (!activeTurn || !update) return;
      if (update.sessionUpdate === 'agent_message_chunk' && update.content?.type === 'text') {
        activeTurn.text += update.content.text ?? '';
        scheduleTurnCardFlush();
      } else if (update.sessionUpdate === 'tool_call' || update.sessionUpdate === 'tool_call_update') {
        const title = update.title || update.toolCall?.title || '';
        const status = update.status ? ` (${update.status})` : '';
        if (title) {
          activeTurn.statusLine = `Running: ${title}${status}`;
          scheduleTurnCardFlush();
        }
      }
    },
    onPermissionRequest: async params => {
      const title = params?.toolCall?.title ?? 'Elthoria tool action';
      const approved = await confirmDialog(
        'Elthoria GM Permission',
        `<p>Allow Elthoria to execute <strong>${escapeHtml(title)}</strong>?</p>`
      );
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
  await client.initialize({ name: 'foundry-vtt-elthoria-acp', version: MODULE_VERSION });
  await client.newSession({});
  return client;
}

function scheduleTurnCardFlush() {
  if (!activeTurn || activeTurn.flushTimer) return;
  activeTurn.flushTimer = setTimeout(async () => {
    if (!activeTurn) return;
    activeTurn.flushTimer = null;
    try {
      await activeTurn.message.update({
        content: renderCardHtml({
          state: 'streaming',
          narration: activeTurn.text,
          statusLine: activeTurn.statusLine
        })
      });
    } catch {
      // Ignore transient update races if the card was deleted by the GM.
    }
  }, 250);
}

async function sendGmPrompt(promptText, { label = 'Elthoria GM (Private Whisper)', includeSceneOverride = null } = {}) {
  if (activeTurn) {
    ui.notifications?.warn('Elthoria is already finishing a turn — click Cancel or run /elthoria-cancel first.');
    return;
  }

  const active = await ensureConnected();
  const campaignId = Number(game.settings.get(MODULE_ID, 'campaignId') || 1);
  const includeScene = includeSceneOverride !== null
    ? Boolean(includeSceneOverride)
    : Boolean(game.settings.get(MODULE_ID, 'includeActiveScene'));

  let sceneContext = null;
  if (includeScene && canvas?.scene) {
    sceneContext = extractFoundrySceneSyncSnapshot(canvas.scene, {
      campaignId,
      audience: 'GM'
    });
  }

  const placeholder = await postGmWhisper(
    renderCardHtml({ state: 'streaming', statusLine: 'Sending prompt to Elthoria…', label }),
    { streaming: true }
  );

  activeTurn = {
    message: placeholder,
    text: '',
    statusLine: 'Thinking…',
    flushTimer: null
  };

  try {
    await active.prompt(promptText, sceneContext);
    const narration = activeTurn.text.trim() || '(Elthoria completed the turn with no narration text.)';
    if (activeTurn.flushTimer) clearTimeout(activeTurn.flushTimer);
    await placeholder.update({
      content: renderCardHtml({ state: 'done', narration, label }),
      flags: { [MODULE_ID]: { rawNarration: narration, streaming: false } }
    });
  } catch (err) {
    if (activeTurn.flushTimer) clearTimeout(activeTurn.flushTimer);
    const partial = activeTurn.text.trim();
    const errorMsg = `Elthoria error: ${err.message}`;
    await placeholder.update({
      content: renderCardHtml({
        state: 'done',
        narration: partial ? `${partial}\n\n[${errorMsg}]` : errorMsg,
        statusLine: 'Turn interrupted',
        label
      }),
      flags: { [MODULE_ID]: { rawNarration: partial || errorMsg, streaming: false } }
    });
    throw err;
  } finally {
    activeTurn = null;
  }
}

async function showStatusWhisper() {
  const rawUrl = game.settings.get(MODULE_ID, 'wsUrl');
  const rawToken = game.settings.get(MODULE_ID, 'authToken');
  const campaignId = Number(game.settings.get(MODULE_ID, 'campaignId') || 1);
  const includeScene = Boolean(game.settings.get(MODULE_ID, 'includeActiveScene'));
  let urlSummary = rawUrl || '(not set)';
  let tokenPresent = false;
  try {
    const resolved = resolveConnectionTarget(rawUrl, rawToken);
    urlSummary = resolved.baseUrl;
    tokenPresent = Boolean(resolved.token);
  } catch {
    tokenPresent = Boolean(String(rawToken ?? '').trim());
  }

  const lines = [
    `Status: ${client?.connected ? 'Connected' : 'Disconnected'}`,
    `Bridge URL: ${urlSummary}`,
    `Auth Token: ${tokenPresent ? 'Configured' : 'Missing'}`,
    `ACP Session: ${client?.sessionId ?? '(none)'}`,
    `Campaign ID: ${campaignId}`,
    `Active Foundry Scene: ${canvas?.scene?.name ?? '(none)'} (sync ${includeScene ? 'ON' : 'OFF'})`
  ];
  await postGmWhisper(renderCardHtml({
    state: 'done',
    narration: lines.join('\n'),
    label: `Elthoria GM Status (v${MODULE_VERSION})`
  }));
}

async function openQuickPromptDialog() {
  if (!game.user?.isGM) return;
  const content = `
    <form class="elthoria-quick-dialog">
      <div class="form-group">
        <label for="elthoria-quick-input">Prompt for Elthoria GM (private whisper by default)</label>
        <textarea id="elthoria-quick-input" name="prompt" rows="4" placeholder="Example: Rowan scans the fogbound pier — roll Perception against hidden enemies."></textarea>
      </div>
    </form>
  `;
  if (globalThis.foundry?.applications?.api?.DialogV2?.prompt) {
    const result = await globalThis.foundry.applications.api.DialogV2.prompt({
      window: { title: 'Ask Elthoria GM' },
      content,
      ok: {
        label: 'Send to Elthoria',
        callback: (_event, button) => button.form?.elements?.prompt?.value ?? ''
      }
    });
    if (result && String(result).trim()) {
      await sendGmPrompt(String(result).trim());
    }
    return;
  }
  new Dialog({
    title: 'Ask Elthoria GM',
    content,
    buttons: {
      send: {
        label: 'Send to Elthoria',
        callback: html => {
          const val = html.find('#elthoria-quick-input').val();
          if (val && String(val).trim()) {
            sendGmPrompt(String(val).trim()).catch(err => ui.notifications?.error(`Elthoria ACP error: ${err.message}`));
          }
        }
      },
      status: {
        label: 'Check Status',
        callback: () => showStatusWhisper()
      }
    },
    default: 'send'
  }).render(true);
}

function bindCardButtons(message, rootElement) {
  if (!game.user?.isGM || !rootElement) return;
  const root = rootElement instanceof HTMLElement ? rootElement : rootElement?.[0];
  if (!root || root.dataset?.elthoriaBound === '1') return;

  const revealBtn = root.querySelector?.('[data-elthoria-reveal="1"]');
  if (revealBtn) {
    root.dataset.elthoriaBound = '1';
    revealBtn.addEventListener('click', async () => {
      const raw = message.getFlag(MODULE_ID, 'rawNarration');
      if (!raw) return;
      await ChatMessage.create({
        content: `<div class="elthoria-public-narration">${escapeHtml(raw).replaceAll('\n', '<br>')}</div>`
      });
    });
  }

  const cancelBtn = root.querySelector?.('[data-elthoria-cancel="1"]');
  if (cancelBtn) {
    root.dataset.elthoriaBound = '1';
    cancelBtn.addEventListener('click', () => {
      client?.cancel();
      ui.notifications?.info('Sent cancel request to Elthoria GM.');
    });
  }
}

Hooks.once('init', () => {
  game.settings.register(MODULE_ID, 'wsUrl', {
    name: 'Elthoria ACP WebSocket URL (or full Connect URL)',
    hint: 'Paste either ws://127.0.0.1:9188/acp OR the full Connect URL (with ?token=...) printed by `elthoria acp --ws`.',
    scope: 'client',
    config: true,
    restricted: true,
    type: String,
    default: 'ws://127.0.0.1:9188/acp'
  });
  game.settings.register(MODULE_ID, 'authToken', {
    name: 'Elthoria ACP Auth Token',
    hint: 'GM-only token printed by `elthoria acp --ws` (optional if you already pasted ?token=... in the URL field above).',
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
      version: MODULE_VERSION,
      connect: ensureConnected,
      reconnect: () => ensureConnected({ forceReconnect: true }),
      disconnect: () => client?.disconnect(),
      cancel: () => client?.cancel(),
      status: showStatusWhisper,
      prompt: sendGmPrompt,
      openPromptDialog: openQuickPromptDialog,
      listSessions: async () => (await ensureConnected()).listSessions(),
      resumeSession: async sessionId => (await ensureConnected()).resumeSession(sessionId),
      setModel: async modelId => (await ensureConnected()).setModel(modelId),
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

// Add a GM-only toolbar button in Token controls (supports both Foundry v12 array & v13 object hooks).
Hooks.on('getSceneControlButtons', controls => {
  if (!game.user?.isGM) return;
  const toolSpec = {
    name: 'elthoria-gm-prompt',
    title: 'Ask Elthoria GM',
    icon: 'fa-solid fa-hat-wizard',
    button: true,
    onChange: () => openQuickPromptDialog(),
    onClick: () => openQuickPromptDialog()
  };
  if (Array.isArray(controls)) {
    const tokenControls = controls.find(c => c.name === 'token');
    if (tokenControls && Array.isArray(tokenControls.tools)) {
      tokenControls.tools.push(toolSpec);
    }
  } else if (controls?.tokens?.tools) {
    controls.tokens.tools['elthoria-gm-prompt'] = toolSpec;
  }
});

Hooks.on('chatMessage', (_chatLog, messageText) => {
  if (!game.user?.isGM) return true;
  const trimmed = String(messageText ?? '').trim();
  if (!trimmed.startsWith('/elthoria')) return true;

  const firstSpace = trimmed.indexOf(' ');
  const cmd = (firstSpace === -1 ? trimmed : trimmed.slice(0, firstSpace)).toLowerCase();
  const arg = firstSpace === -1 ? '' : trimmed.slice(firstSpace + 1).trim();

  if (cmd === '/elthoria-status') {
    showStatusWhisper().catch(err => ui.notifications?.error(`Elthoria error: ${err.message}`));
    return false;
  }
  if (cmd === '/elthoria-connect' || cmd === '/elthoria-reconnect') {
    ensureConnected({ forceReconnect: cmd === '/elthoria-reconnect' })
      .then(() => showStatusWhisper())
      .catch(err => ui.notifications?.error(`Elthoria ACP error: ${err.message}`));
    return false;
  }
  if (cmd === '/elthoria-disconnect') {
    client?.disconnect();
    ui.notifications?.info('Disconnected from Elthoria ACP bridge.');
    return false;
  }
  if (cmd === '/elthoria-cancel') {
    client?.cancel();
    ui.notifications?.info('Sent cancel request to Elthoria GM.');
    return false;
  }
  if (cmd === '/elthoria-ooc') {
    if (!arg) {
      ui.notifications?.info('Usage: /elthoria-ooc <rules, stat breakdown, or GM question>');
      return false;
    }
    sendGmPrompt(`OOC: ${arg}`, { label: 'Elthoria GM (OOC Whisper)', includeSceneOverride: false })
      .catch(err => ui.notifications?.error(`Elthoria ACP error: ${err.message}`));
    return false;
  }
  if (cmd === '/elthoria-play' || cmd === '/elthoria-turn' || cmd === '/elthoria-recap' || cmd === '/elthoria-rules') {
    const fullPrompt = arg ? `${cmd} ${arg}` : cmd;
    sendGmPrompt(fullPrompt, { includeSceneOverride: cmd === '/elthoria-turn' })
      .catch(err => ui.notifications?.error(`Elthoria ACP error: ${err.message}`));
    return false;
  }
  if (cmd === '/elthoria') {
    if (!arg) {
      ui.notifications?.info('Usage: /elthoria <prompt> | /elthoria-ooc <question> | /elthoria-recap | /elthoria-status');
      return false;
    }
    sendGmPrompt(arg).catch(err => {
      ui.notifications?.error(`Elthoria ACP error: ${err.message}`);
    });
    return false;
  }
  return true;
});

// Foundry v13 hook (HTMLElement) + Foundry v12 fallback (jQuery)
Hooks.on('renderChatMessageHTML', (message, html) => bindCardButtons(message, html));
Hooks.on('renderChatMessage', (message, html) => bindCardButtons(message, html));
