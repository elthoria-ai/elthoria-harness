import { registerHexBoardElement } from '@elthoria/hex-board-view';
import type { HexBoardSnapshot } from '@elthoria/hex-board';
import { HexBoardHost } from './host';

registerHexBoardElement();
const view = document.querySelector('elthoria-hex-board') as HTMLElement & { snapshot: HexBoardSnapshot | null };
const status = document.querySelector('#status') as HTMLElement;
const connection = document.querySelector('#connection') as HTMLFormElement;
const editor = document.querySelector('#editor') as HTMLFormElement;
const coordinate = document.querySelector('#coordinate') as HTMLInputElement;
const polling = document.querySelector('#poll') as HTMLInputElement;
let host: HexBoardHost | null = null;
let timer: ReturnType<typeof setTimeout> | null = null;
let disposed = false;

function stopPolling(): void {
  if (timer !== null) clearTimeout(timer);
  timer = null;
}

function showError(error: unknown): void {
  status.textContent = error instanceof Error ? error.message : String(error);
}

function schedule(): void {
  stopPolling();
  if (!polling.checked || !host || disposed) return;
  const selected = host;
  timer = setTimeout(async () => {
    try {
      await selected.refresh();
    } catch (error) {
      if (selected === host) showError(error);
    }
    if (selected === host) schedule();
  }, 2000);
}

connection.addEventListener('submit', event => {
  event.preventDefault();
  stopPolling();
  host?.dispose();
  const data = new FormData(connection);
  host = new HexBoardHost(
    String(data.get('baseUrl') || ''),
    {
      async request(method, url, body) {
        const response = await fetch(url, {
          method,
          credentials: 'same-origin',
          headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
          ...(body === undefined ? {} : { body: JSON.stringify(body) })
        });
        if (!response.ok) {
          throw new Error('Board request failed: HTTP ' + response.status + '. Refresh before submitting another edit.');
        }
        return response.json();
      }
    },
    view,
    snapshot => {
      status.textContent = snapshot ? snapshot.title + ' — revision ' + snapshot.revision : 'No board loaded';
      if (!snapshot) coordinate.value = '';
    }
  );
  const selected = host;
  void selected.open(Number(data.get('mapId')), Number(data.get('campaignId')))
    .then(() => { if (selected === host) schedule(); })
    .catch(error => { if (selected === host) showError(error); });
});

editor.addEventListener('submit', event => {
  event.preventDefault();
  if (!host) return;
  const data = new FormData(editor);
  // A new explicit submission is a new intent. No automatic stale-command retries.
  const selected = host;
  void selected.setTerrain(String(data.get('coordinate')), String(data.get('terrain')), crypto.randomUUID())
    .catch(error => { if (selected === host) showError(error); });
});

view.addEventListener('hex-board-intent', event => {
  const intent = (event as CustomEvent<{ coordinate?: string }>).detail;
  if (intent?.coordinate) coordinate.value = intent.coordinate;
});

(document.querySelector('#refresh') as HTMLButtonElement).addEventListener('click', () => {
  const selected = host;
  void selected?.refresh().catch(error => { if (selected === host) showError(error); });
});

polling.addEventListener('change', schedule);
window.addEventListener('pagehide', () => {
  disposed = true;
  stopPolling();
  host?.dispose();
});
