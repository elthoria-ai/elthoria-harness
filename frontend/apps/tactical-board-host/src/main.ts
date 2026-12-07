import { TacticalBoardHttpClient, TacticalBoardSession, toTacticalRendererGrid,
  type TacticalGridIntent, type TacticalLayout, type TacticalBoardSnapshot } from '@elthoria/tactical-grid';
import type { TacticalGridRenderState, TacticalGridPresentation } from '@elthoria/tactical-grid-view';
import { defineTacticalGridViewElement, createTacticalRenderState } from '@elthoria/tactical-grid-view/custom-element';

import { CandidateInspector } from './candidate-inspector';
import { DecisionInspector } from './decision-inspector';

/** Plain-browser host: transport and GM opt-in are here, never inside the renderer. */
interface ViewElement extends HTMLElement { state: TacticalGridRenderState | null; }
interface HostOptions { mode: 'controlled' | 'read-only'; layout: TacticalLayout; revision: string;
  cellSize: number; presentation: TacticalGridPresentation; }
function freeze<T>(value: T): T {
  if (value && typeof value === 'object') { Object.values(value).forEach(freeze); Object.freeze(value); }
  return value;
}
const preview = freeze({ id: 'fixture-grid', width: 3, height: 2, cells: '...\n.#.',
  entities: {actor: {id: 'actor', name: 'Guard', type: 'npc', symbol: 'G', position: {x: 0, y: 0}}},
  markers: {}, rooms: {}, traps: {}, puzzles: {}, loot: {}, obstacles: {}, passages: {} });

async function mount(): Promise<void> {
  await defineTacticalGridViewElement();
  const view = document.querySelector('elthoria-tactical-board-view') as ViewElement;
  if (!view) throw new Error('Missing standalone tactical board element');
  let grid: unknown = preview;
  let options: HostOptions = {mode: 'controlled', layout: {gridType: 'square'}, revision: 'preview-only-r1',
    cellSize: 24, presentation: {fogOfWarEnabled: false, showCoordinates: true}};
  const intents: TacticalGridIntent[] = [];
  const errors: string[] = [];
  let session: TacticalBoardSession | null = null;
  const candidateInspector = new CandidateInspector(document);
  const decisionInspector = new DecisionInspector(document);
  const publish = () => { view.state = createTacticalRenderState({grid, ...options}); };
  const root = () => view.shadowRoot ?? view;
  const cell = (x: number, y: number): HTMLElement => {
    if (!Number.isSafeInteger(x) || !Number.isSafeInteger(y)) throw new Error('Invalid host cell');
    const value = root().querySelector<HTMLElement>(`.grid-cell[data-x="${x}"][data-y="${y}"]`);
    if (!value) throw new Error('Cell is not rendered');
    return value;
  };
  view.addEventListener('tactical-intent', event => { intents.push((event as CustomEvent<TacticalGridIntent>).detail); });
  view.addEventListener('tactical-interaction-error', event => { errors.push(String((event as CustomEvent).detail)); });
  publish();
  const host = {
    intents, errors, canonical: preview, kind: 'aot-package-custom-element',
    async connect(savedGridId: number, campaignId: number, apiBaseUrl: string) {
      // Loopback discovery comes from get_play_connection on the SAME harness child.
      // This sample never starts a server, invents credentials or changes a campaign.
      session?.dispose();
      const client = new TacticalBoardHttpClient(apiBaseUrl, {async request(method, url, body) {
        const response = await fetch(url, {method, ...(body === undefined ? {} : {
          headers: {'Content-Type': 'application/json'}, body: JSON.stringify(body)})});
        if (!response.ok) {
          const payload = await response.json().catch(() => ({}));
          throw new Error('Tactical HTTP ' + response.status + (payload.code ? ' ' + payload.code : ''));
        }
        return response.json();
      }}, {allowGmProjection: true});
      session = new TacticalBoardSession(client, (snapshot: TacticalBoardSnapshot | null) => {
        if (!snapshot) { view.state = null; return; }
        grid = toTacticalRendererGrid(snapshot);
        // Confirmed data refresh must not escalate a read-only host or erase its mask.
        options = {...options, revision: snapshot.revision, layout: snapshot.layout};
        publish();
      });
      await session.open(savedGridId, campaignId);
    },
    refresh() { if (!session) throw new Error('No confirmed board session'); return session.refresh(); },
    persistMove(intent: TacticalGridIntent, commandId: string) {
      if (!session) throw new Error('No confirmed board session'); return session.move(intent, commandId);
    },
    persistedSnapshot() { return session?.snapshot; },
    inspectDecisions(scope: {campaignId:number;simulationId:number}, apiBaseUrl: string) {
      decisionInspector.inspect(scope, apiBaseUrl);
    },
    decisionInspectionState() { return decisionInspector.state; },
    inspectCandidates(scope: {campaignId:number;simulationId:number}, limit: number, apiBaseUrl: string) {
      return candidateInspector.inspect(scope, limit, apiBaseUrl);
    },
    layout(layout: TacticalLayout) { options = {...options, layout}; publish(); },
    revision(revision: string) { options = {...options, revision}; publish(); },
    mode(mode: HostOptions['mode']) { options = {...options, mode}; publish(); },
    mask(visibleCells: readonly string[]) {
      options = {...options, presentation: {...options.presentation, fogOfWarEnabled: true, visibleCells}}; publish();
    },
    presentation(presentation: TacticalGridPresentation) {
      options = {...options, presentation: {...options.presentation, ...presentation}}; publish();
    },
    renderState() { return view.state; },
    replaceGrid(value: unknown) { grid = value; publish(); },
    clearSelection() { options = {...options, presentation: {...options.presentation, selectedPosition: null}}; publish(); },
    // Exercise actual browser input, not private Angular methods or reconstructed source.
    begin(x = 0, y = 0, markerIndex = 0) {
      const target = cell(x, y);
      const marker = target.querySelectorAll<HTMLElement>('.marker')[markerIndex];
      if (!marker) throw new Error('No rendered marker at drag source');
      const box = marker.getBoundingClientRect();
      marker.dispatchEvent(new MouseEvent('mousedown', {bubbles: true, cancelable: true,
        clientX: box.x + box.width / 2, clientY: box.y + box.height / 2, button: 0}));
    },
    drop(x: number, y: number) {
      const box = cell(x, y).getBoundingClientRect();
      document.dispatchEvent(new MouseEvent('mouseup', {bubbles: true, clientX: box.x + box.width / 2,
        clientY: box.y + box.height / 2, button: 0}));
    },
    destroy() { decisionInspector.destroy(); candidateInspector.destroy(); session?.dispose(); session = null; view.remove(); }
  };
  // The public sample host API and a compatibility alias used by the opt-in probe.
  Object.assign(window, {tacticalBoardHost: host, tacticalFixture: host});
}
export { defineTacticalGridViewElement };
mount().catch(error => { Object.assign(window, {tacticalFixtureError: String(error.stack || error)}); });
