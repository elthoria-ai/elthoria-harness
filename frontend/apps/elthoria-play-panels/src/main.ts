import type { HexBoardSnapshot } from '@elthoria/hex-board';
import { registerHexBoardElement } from '@elthoria/hex-board-view';
import { toTacticalRendererGrid } from '@elthoria/tactical-grid';
import { defineTacticalGridViewElement, createTacticalRenderState } from '@elthoria/tactical-grid-view/custom-element';
import type { TacticalGridRenderState } from '@elthoria/tactical-grid-view';
import { CandidateInspector } from './candidate-inspector';
import { DecisionInspector } from './decision-inspector';
import { PlayPanelsController, type InspectionReaders, type PanelState } from './controller';
import { CANDIDATE_LIMIT, PLAY_PANELS_PROTOCOL, readPanelView, type ChildMessage } from './protocol';

interface BoardElement extends HTMLElement {
  state: TacticalGridRenderState | null;
}

interface HexBoardElementRef extends HTMLElement {
  snapshot: HexBoardSnapshot | null;
}

async function mount(): Promise<void> {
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
  const hexBoard = document.querySelector<HexBoardElementRef>('elthoria-hex-board')!;
  const hexBoardLabel = document.getElementById('hex-board-label')!;
  const allowHexEdits = document.getElementById('allow-hex-edits') as HTMLInputElement;
  const hexCoordinate = document.getElementById('hex-coordinate') as HTMLInputElement;
  const hexTerrain = document.getElementById('hex-terrain') as HTMLInputElement;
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
  const changed = (state: PanelState) => {
    status.textContent = state.message;
    const context = state.context;
    scopeLabel.textContent = context
      ? 'Campaign ' +
        context.scope.campaignId +
        (context.scope.simulationId === undefined ? '' : ' · simulation ' + context.scope.simulationId) +
        (context.scope.mapId === undefined ? '' : ' · map ' + context.scope.mapId) +
        ' · runtime ' +
        context.runtimeId +
        ' · generation ' +
        context.generation
      : 'Not attached';
    inspectionLabel.textContent =
      context?.scope.simulationId === undefined
        ? 'No simulation selected. No candidates or decisions are loaded.'
        : 'Read-only possibilities and decision knowledge labels; not confirmed board state or executable actions.';

    const snapshot = state.snapshot;
    boardLabel.textContent = snapshot
      ? 'Confirmed saved board ' +
        snapshot.savedGridId +
        (inlineBoard ? ' · current live revision ' : ' · revision ') +
        snapshot.revision +
        ' · GM projection · NOT player-safe · ' +
        state.mode
      : 'No confirmed saved board loaded.';
    if (snapshot !== lastSnapshot || state.mode !== lastMode) {
      board.state = snapshot
        ? createTacticalRenderState({
            grid: toTacticalRendererGrid(snapshot),
            revision: snapshot.revision,
            layout: snapshot.layout,
            mode: inlineBoard ? 'read-only' : state.mode,
            cellSize: 28,
            presentation: { showCoordinates: true, fogOfWarEnabled: false }
          })
        : null;
      lastSnapshot = snapshot;
      lastMode = state.mode;
    }

    const hexSnapshot = state.hexSnapshot;
    hexBoardLabel.textContent = hexSnapshot
      ? 'Confirmed hex map ' +
        hexSnapshot.mapId +
        ' (' +
        hexSnapshot.title +
        ') · revision ' +
        hexSnapshot.revision +
        ' · ' +
        (state.hexEditEnabled ? 'gm-edit' : 'read-only')
      : 'No confirmed hex map loaded.';
    if (!inlineBoard && hexSnapshot !== lastHexSnapshot) {
      hexBoard.snapshot = hexSnapshot;
      if (!hexSnapshot) hexCoordinate.value = '';
      lastHexSnapshot = hexSnapshot;
    }

    allowProposals.checked = state.mode === 'controlled';
    allowProposals.disabled = inlineBoard || !snapshot || state.busy || state.blocked;
    const proposal = state.proposal;
    proposalLabel.textContent = proposal
      ? 'PROPOSED ONLY: entity ' +
        proposal.intent.subject.id +
        ' from (' +
        proposal.intent.from.x +
        ', ' +
        proposal.intent.from.y +
        ') to (' +
        proposal.intent.to.x +
        ', ' +
        proposal.intent.to.y +
        ') against revision ' +
        proposal.intent.revision +
        '. No game-rule validation; GM approval required.'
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
    board.addEventListener('tactical-intent', event => controller.propose((event as CustomEvent).detail));
    hexBoard.addEventListener('hex-board-intent', event => {
      const intent = (event as CustomEvent<{ coordinate?: string }>).detail;
      if (intent?.coordinate) hexCoordinate.value = intent.coordinate;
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
