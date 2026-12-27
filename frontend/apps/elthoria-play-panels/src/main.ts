import type { HexBoardSnapshot } from '@elthoria/hex-board';
import { registerHexBoardElement } from '@elthoria/hex-board-view';
import { toTacticalRendererGrid } from '@elthoria/tactical-grid';
import { defineTacticalGridViewElement, createTacticalRenderState } from '@elthoria/tactical-grid-view/custom-element';
import type { TacticalGridRenderState } from '@elthoria/tactical-grid-view';
import { CandidateInspector } from './candidate-inspector';
import { DecisionInspector } from './decision-inspector';
import { PlayPanelsController, type InspectionReaders, type PanelState } from './controller';
import {
  CANDIDATE_LIMIT,
  PLAY_PANELS_PROTOCOL,
  readPanelView,
  type ChildMessage,
  type CreateWorkspaceKind
} from './protocol';

interface BoardElement extends HTMLElement {
  state: TacticalGridRenderState | null;
}

interface HexBoardElementRef extends HTMLElement {
  snapshot: HexBoardSnapshot | null;
}

function bindParentThemeSync(): () => void {
  const apply = (dark: boolean) => {
    document.body.classList.toggle('dark-theme', dark);
    document.body.classList.toggle('light-theme', !dark);
  };
  const readTheme = (): boolean => {
    try {
      if (window.parent && window.parent !== window && window.parent.document?.body) {
        const cls = window.parent.document.body.classList;
        if (cls.contains('dark-theme')) return true;
        if (cls.contains('light-theme')) return false;
      }
    } catch {
      // Cross-origin parent fallback
    }
    try {
      const stored = window.localStorage.getItem('kompile-theme');
      if (stored === 'dark') return true;
      if (stored === 'light') return false;
    } catch {
      // Storage unavailable
    }
    return window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? true;
  };

  apply(readTheme());
  let themeObserver: MutationObserver | null = null;
  try {
    if (window.parent && window.parent !== window && window.parent.document?.body) {
      themeObserver = new MutationObserver(() => apply(readTheme()));
      themeObserver.observe(window.parent.document.body, { attributes: true, attributeFilter: ['class'] });
    }
  } catch {
    themeObserver = null;
  }
  const onStorage = (event: StorageEvent) => {
    if (event.key === 'kompile-theme') apply(readTheme());
  };
  window.addEventListener('storage', onStorage);
  return () => {
    themeObserver?.disconnect();
    window.removeEventListener('storage', onStorage);
  };
}

async function mount(): Promise<void> {
  const stopThemeSync = bindParentThemeSync();
  const view = readPanelView(window.location.hash);
  const inlineBoard = view === 'inline-board';
  document.body.dataset['view'] = view;
  if (inlineBoard) {
    document.title = 'Elthoria read-only tactical board';
    document.getElementById('panel-heading')!.textContent = 'Read-only tactical board';
    document.querySelectorAll<HTMLElement>('[data-full-pane]').forEach(element => {
      element.hidden = true;
    });
  }
  const status = document.getElementById('panel-status')!;
  const errors = document.getElementById('panel-error')!;
  const board = document.querySelector<BoardElement>('elthoria-tactical-board-view')!;
  const boardLabel = document.getElementById('board-label')!;
  const boardMeta = document.getElementById('board-meta');
  const tacticalSection = document.getElementById('tactical-board-section')!;
  const tacticalContents = document.getElementById('tactical-contents');
  const tacticalZoom = document.getElementById('tactical-zoom') as HTMLSelectElement | null;
  const hexBoard = document.querySelector<HexBoardElementRef>('elthoria-hex-board')!;
  const hexBoardLabel = document.getElementById('hex-board-label')!;
  const hexBoardMeta = document.getElementById('hex-board-meta');
  const hexSection = document.getElementById('hex-board-section')!;
  const hexContents = document.getElementById('hex-contents');
  const worldSection = document.getElementById('world-inspection')!;
  const worldMeta = document.getElementById('world-meta');
  const allowHexEdits = document.getElementById('allow-hex-edits') as HTMLInputElement;
  const hexCoordinate = document.getElementById('hex-coordinate') as HTMLInputElement;
  const hexTerrain = document.getElementById('hex-terrain') as HTMLSelectElement;
  const approveHexEdit = document.getElementById('approve-hex-edit') as HTMLButtonElement;
  const scopeLabel = document.getElementById('scope-label')!;
  const proposalLabel = document.getElementById('proposal-label')!;
  const allowProposals = document.getElementById('allow-proposals') as HTMLInputElement;
  const approve = document.getElementById('approve-move') as HTMLButtonElement;
  const reject = document.getElementById('reject-move') as HTMLButtonElement;
  const inspectorsMount = document.getElementById('inspectors')!;
  const inspectionLabel = document.getElementById('inspection-label')!;
  const tabButtons = Array.from(document.querySelectorAll<HTMLButtonElement>('#panel-tabs .panel-tab'));
  const panelSections = Array.from(document.querySelectorAll<HTMLElement>('section[data-panel-group]'));
  const detachedCta = document.getElementById('detached-cta');
  const createButtons = Array.from(document.querySelectorAll<HTMLButtonElement>('[data-create-kind]'));

  const selectTab = (tab: string) => {
    for (const button of tabButtons) {
      button.setAttribute('aria-selected', String(button.dataset['tab'] === tab));
    }
    for (const section of panelSections) {
      const group = section.dataset['panelGroup'] ?? '';
      const hide = tab !== 'all' && group !== tab;
      section.dataset['panelHidden'] = String(hide);
    }
  };
  if (!inlineBoard) {
    for (const button of tabButtons) {
      button.addEventListener('click', () => {
        const targetTab = button.dataset['tab'] ?? 'all';
        selectTab(targetTab);
      });
    }
  }

  const origin = window.location.origin;
  const parent = window.parent;
  if (parent === window || origin === 'null') {
    status.textContent =
      'Open this managed document in the trusted same-origin chat iframe. No standalone connection or preview board is provided.';
    return;
  }
  const send = (message: ChildMessage) => {
    if (message.type === 'error') errors.textContent = message.message;
    else if (message.type === 'status' && message.status === 'loading') errors.textContent = '';
    parent.postMessage(message, origin);
  };
  let lastSnapshot: PanelState['snapshot'] = null;
  let lastHexSnapshot: PanelState['hexSnapshot'] = null;
  let lastMode: PanelState['mode'] = 'read-only';
  let lastCellSize = 28;

  const TERRAIN_SWATCH: Readonly<Record<string, string>> = {
    plains: '#90ee90', forest: '#228b22', mountain: '#696969', hills: '#8b7355',
    desert: '#f4a460', swamp: '#556b2f', water: '#4682b4', river: '#87ceeb',
    tundra: '#e0ffff', jungle: '#006400', city: '#808080', village: '#d2b48c',
    ruins: '#696969', dungeon: '#2f4f4f', special: '#ff69b4', road: '#a9a9a9'
  };

  const renderTacticalContents = (snapshot: PanelState['snapshot']) => {
    if (!tacticalContents) return;
    tacticalContents.replaceChildren();
    if (!snapshot) return;
    const legendItems: Array<[string, string]> = [
      ['Floor', '#d6cfc2'],
      ['Wall', '#3b4252'],
      ['Door', '#b45309']
    ];
    for (const [label, color] of legendItems) {
      const chip = document.createElement('span');
      chip.className = 'content-chip';
      const swatch = document.createElement('span');
      swatch.className = 'chip-swatch';
      swatch.style.backgroundColor = color;
      chip.append(swatch, document.createTextNode(label));
      tacticalContents.appendChild(chip);
    }
    for (const subject of snapshot.subjects) {
      const chip = document.createElement('span');
      chip.className = 'content-chip content-chip-token';
      chip.textContent = (subject.name || subject.id) + ' @ (' + subject.position.x + ',' + subject.position.y + ')';
      tacticalContents.appendChild(chip);
    }
  };

  const renderHexContents = (hexSnapshot: PanelState['hexSnapshot']) => {
    if (!hexContents) return;
    hexContents.replaceChildren();
    if (!hexSnapshot) return;
    const counts = new Map<string, number>();
    const landmarks: Array<{ coordinate: string; name: string }> = [];
    for (const tile of hexSnapshot.tiles) {
      counts.set(tile.terrain, (counts.get(tile.terrain) ?? 0) + 1);
      if (tile.name) landmarks.push({ coordinate: tile.coordinate, name: tile.name });
    }
    const topTerrains = Array.from(counts.entries()).sort((a, b) => b[1] - a[1]).slice(0, 6);
    for (const [terrain, count] of topTerrains) {
      const chip = document.createElement('span');
      chip.className = 'content-chip';
      const swatch = document.createElement('span');
      swatch.className = 'chip-swatch';
      swatch.style.backgroundColor = TERRAIN_SWATCH[terrain] ?? '#94a3b8';
      const label = terrain.charAt(0).toUpperCase() + terrain.slice(1) + ' (' + count + ')';
      chip.append(swatch, document.createTextNode(label));
      hexContents.appendChild(chip);
    }
    for (const loc of landmarks.slice(0, 6)) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'content-chip content-chip-landmark';
      btn.textContent = loc.name + ' [' + loc.coordinate + ']';
      btn.addEventListener('click', () => {
        hexCoordinate.value = loc.coordinate;
      });
      hexContents.appendChild(btn);
    }
  };

  const renderTacticalBoard = (snapshot: PanelState['snapshot'], mode: PanelState['mode']) => {
    const cellSize = Number(tacticalZoom?.value) || 28;
    board.state = snapshot
      ? createTacticalRenderState({
          grid: toTacticalRendererGrid(snapshot),
          revision: snapshot.revision,
          layout: snapshot.layout,
          mode: inlineBoard ? 'read-only' : mode,
          cellSize,
          presentation: { showCoordinates: true, fogOfWarEnabled: false }
        })
      : null;
    lastCellSize = cellSize;
  };
  const changed = (state: PanelState) => {
    status.textContent = state.message;
    const context = state.context;
    if (detachedCta && !inlineBoard) {
      detachedCta.hidden = Boolean(context);
    }
    scopeLabel.textContent = context
      ? 'Campaign #' +
        context.scope.campaignId +
        (context.scope.savedGridId === undefined ? '' : ' · Board #' + context.scope.savedGridId) +
        (context.scope.mapId === undefined ? '' : ' · Map #' + context.scope.mapId) +
        (context.scope.simulationId === undefined ? '' : ' · Sim #' + context.scope.simulationId)
      : 'Not attached';

    const hasSim = context?.scope.simulationId !== undefined;
    worldSection.dataset['empty'] = String(!hasSim);
    if (worldMeta) worldMeta.textContent = hasSim ? 'Simulation #' + context!.scope.simulationId : '';
    inspectionLabel.textContent = hasSim
      ? 'Read-only story candidates and decision workbench for the active simulation.'
      : 'No world simulation selected. Pick one in Play Workspace above or click + New to create one.';

    const snapshot = state.snapshot;
    tacticalSection.dataset['empty'] = String(!snapshot);
    if (boardMeta) {
      boardMeta.textContent = snapshot
        ? snapshot.width + '×' + snapshot.height + ' · ' + (state.mode === 'controlled' ? 'GM Edit' : 'Read-only')
        : '';
    }
    boardLabel.textContent = snapshot
      ? 'Board #' + snapshot.savedGridId + ' · ' + snapshot.subjects.length + ' token' + (snapshot.subjects.length === 1 ? '' : 's')
      : 'No tactical board selected. Pick one in Play Workspace above or click + New to create one.';
    const cellSize = Number(tacticalZoom?.value) || 28;
    if (snapshot !== lastSnapshot || state.mode !== lastMode || cellSize !== lastCellSize) {
      renderTacticalBoard(snapshot, state.mode);
      renderTacticalContents(snapshot);
      lastSnapshot = snapshot;
      lastMode = state.mode;
    }

    const hexSnapshot = state.hexSnapshot;
    hexSection.dataset['empty'] = String(!hexSnapshot);
    if (hexBoardMeta) {
      hexBoardMeta.textContent = hexSnapshot
        ? hexSnapshot.tiles.length + ' hexes · ' + (state.hexEditEnabled ? 'GM Edit' : 'Read-only')
        : '';
    }
    hexBoardLabel.textContent = hexSnapshot
      ? hexSnapshot.title + ' (Map #' + hexSnapshot.mapId + ')'
      : 'No hex map loaded yet.';
    if (!inlineBoard && hexSnapshot !== lastHexSnapshot) {
      hexBoard.snapshot = hexSnapshot;
      renderHexContents(hexSnapshot);
      if (!hexSnapshot) hexCoordinate.value = '';
      lastHexSnapshot = hexSnapshot;
    }

    for (const tab of tabButtons) {
      const target = tab.dataset['tab'];
      if (target === 'tactical') tab.dataset['loaded'] = String(Boolean(snapshot));
      else if (target === 'hex') tab.dataset['loaded'] = String(Boolean(hexSnapshot));
      else if (target === 'world') tab.dataset['loaded'] = String(hasSim);
    }

    allowProposals.checked = state.mode === 'controlled';
    allowProposals.disabled = inlineBoard || !snapshot || state.busy || state.blocked;
    const proposal = state.proposal;
    proposalLabel.textContent = proposal
      ? 'Pending move: ' +
        proposal.intent.subject.id +
        ' from (' +
        proposal.intent.from.x +
        ', ' +
        proposal.intent.from.y +
        ') → (' +
        proposal.intent.to.x +
        ', ' +
        proposal.intent.to.y +
        ')'
      : 'No pending move proposal.';
    approve.disabled = inlineBoard || !proposal || state.busy || state.mode !== 'controlled' || state.blocked;
    reject.disabled = inlineBoard || !proposal || state.busy;

    allowHexEdits.checked = state.hexEditEnabled;
    allowHexEdits.disabled = inlineBoard || !hexSnapshot || state.busy || state.blocked;
    const hexEditReady = !inlineBoard && !!hexSnapshot && state.hexEditEnabled && !state.busy && !state.blocked;
    hexCoordinate.disabled = !hexEditReady;
    hexTerrain.disabled = !hexEditReady;
    approveHexEdit.disabled = !hexEditReady;
  };

  const createInspectors = (): InspectionReaders => {
    const candidates = new CandidateInspector(document);
    const decisions = new DecisionInspector(document);
    const decisionPanel = document.getElementById('decision-inspector')!;
    inspectorsMount.append(document.getElementById('candidate-inspector')!, decisionPanel);
    let observer: MutationObserver | null = null;
    let cancelDecision: (() => void) | null = null;
    return {
      inspect(scope, baseUrl) {
        const decisionRead = new Promise<void>((resolve, reject) => {
          const clean = () => {
            observer?.disconnect();
            observer = null;
            cancelDecision = null;
          };
          const settled = () => {
            const stateStatus = decisions.state.status;
            if (stateStatus !== 'ready' && stateStatus !== 'error') return;
            clean();
            if (stateStatus === 'ready') resolve();
            else reject(new Error('Decision inspection failed'));
          };
          observer = new MutationObserver(settled);
          observer.observe(decisionPanel, { childList: true, subtree: true, characterData: true });
          cancelDecision = () => {
            clean();
            reject(new Error('Decision inspection canceled'));
          };
          try {
            decisions.inspect(scope, baseUrl);
            settled();
          } catch {
            clean();
            reject(new Error('Decision inspection failed'));
          }
        });
        return Promise.all([decisionRead, candidates.inspect(scope, CANDIDATE_LIMIT, baseUrl)]).then(() => undefined);
      },
      destroy() {
        cancelDecision?.();
        observer?.disconnect();
        candidates.destroy();
        decisions.destroy();
      }
    };
  };

  await defineTacticalGridViewElement();
  if (!inlineBoard) {
    registerHexBoardElement();
  }
  const controller = new PlayPanelsController({
    view,
    origin,
    parent,
    fetch: window.fetch.bind(window),
    send,
    changed,
    createInspectors
  });
  const receive = (event: MessageEvent) => {
    void controller.receive(event);
  };
  window.addEventListener('message', receive);
  board.addEventListener('tactical-interaction-error', () => controller.reportRendererError());
  if (!inlineBoard) {
    tacticalZoom?.addEventListener('change', () => {
      if (controller.state.snapshot) {
        renderTacticalBoard(controller.state.snapshot, controller.state.mode);
      }
    });
    const validCreateKinds = new Set<CreateWorkspaceKind>(['campaign', 'simulation', 'tactical', 'hex']);
    for (const btn of createButtons) {
      btn.addEventListener('click', event => {
        if (!event.isTrusted) return;
        const kind = btn.dataset['createKind'] as CreateWorkspaceKind | undefined;
        if (kind && validCreateKinds.has(kind)) {
          send({ protocol: PLAY_PANELS_PROTOCOL, type: 'open-create', kind });
        }
      });
    }
    board.addEventListener('tactical-intent', event => controller.propose((event as CustomEvent).detail));
    hexBoard.addEventListener('hex-board-intent', event => {
      const intent = (event as CustomEvent<{ coordinate?: string }>).detail;
      if (intent?.coordinate) {
        hexCoordinate.value = intent.coordinate;
        const tile = controller.state.hexSnapshot?.tiles.find(t => t.coordinate === intent.coordinate);
        if (tile?.terrain && Array.from(hexTerrain.options).some(opt => opt.value === tile.terrain)) {
          hexTerrain.value = tile.terrain;
        }
      }
    });
    allowProposals.addEventListener('change', event => {
      if (!event.isTrusted) {
        allowProposals.checked = controller.state.mode === 'controlled';
        return;
      }
      controller.setProposalsEnabled(allowProposals.checked);
    });
    reject.addEventListener('click', event => {
      if (event.isTrusted) controller.rejectProposal();
    });
    approve.addEventListener('click', event => {
      if (!event.isTrusted || !allowProposals.checked || !controller.state.proposal) return;
      const proposal = controller.state.proposal;
      // One command ID per explicitly approved proposal; no automatic retry/rebase on any failure.
      if (typeof crypto.randomUUID !== 'function') {
        errors.textContent = 'Secure command identity unavailable. Move was not submitted.';
        return;
      }
      void controller.persistMove(proposal, crypto.randomUUID(), true);
    });
    allowHexEdits.addEventListener('change', event => {
      if (!event.isTrusted) {
        allowHexEdits.checked = controller.state.hexEditEnabled;
        return;
      }
      controller.setHexEditsEnabled(allowHexEdits.checked);
    });
    approveHexEdit.addEventListener('click', event => {
      if (!event.isTrusted || !allowHexEdits.checked || !controller.state.hexSnapshot) return;
      if (typeof crypto.randomUUID !== 'function') {
        errors.textContent = 'Secure command identity unavailable. Hex terrain edit was not submitted.';
        return;
      }
      void controller.persistHexTerrain(hexCoordinate.value, hexTerrain.value, crypto.randomUUID(), true);
    });
  }
  window.addEventListener(
    'pagehide',
    () => {
      stopThemeSync();
      window.removeEventListener('message', receive);
      controller.destroy();
    },
    { once: true }
  );
  // Ready is capability/lifecycle only. No read, engine advance, provider call, or mutation occurs before attach.
  send({ protocol: PLAY_PANELS_PROTOCOL, type: 'ready' });
}

mount().catch(() => {
  const error = document.getElementById('panel-error');
  if (error) error.textContent = 'Unable to initialize the compiled play panels. No board connection was started.';
  if (window.parent !== window && window.location.origin !== 'null') {
    window.parent.postMessage(
      {
        protocol: PLAY_PANELS_PROTOCOL,
        type: 'error',
        requestId: null,
        generation: null,
        scope: null,
        runtimeId: null,
        code: 'initialization-failed',
        message: 'Unable to initialize the compiled play panels.'
      } satisfies ChildMessage,
      window.location.origin
    );
  }
});
