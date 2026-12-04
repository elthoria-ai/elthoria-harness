import { Observable, take, type Subscription } from 'rxjs';
import { WorldNarrativeCandidateHttpReadSource } from '@elthoria/world-simulation-http';
import type {
  WorldNarrativeCandidateSet,
  WorldSimulationInspectionScope
} from '@elthoria/world-simulation-api/reasoning-api';

/** Host-owned read UI: no mutation or model-backed realization capability. */
export class CandidateInspector {
  private readonly panel: HTMLElement;
  private active: Subscription | null = null;
  private rejectPending: ((error: Error) => void) | null = null;
  private generation = 0;
  private destroyed = false;

  constructor(document: Document) {
    this.panel = document.createElement('section');
    this.panel.id = 'candidate-inspector';
    this.panel.setAttribute('aria-label', 'Read-only candidate inspection');
    document.body.append(this.panel);
  }

  inspect(
    scope: WorldSimulationInspectionScope,
    limit: number,
    apiBaseUrl: string
  ): Promise<WorldNarrativeCandidateSet> {
    if (this.destroyed) return Promise.reject(new Error('Inspector is closed'));
    this.cancel();
    const generation = ++this.generation;
    this.panel.replaceChildren();
    delete this.panel.dataset['basis'];
    this.panel.textContent = 'Loading scoped possibilities…';
    const source = new WorldNarrativeCandidateHttpReadSource({
      baseUrl: apiBaseUrl + '/api/world-sim',
      transport: {
        get: <T>(url: string) =>
          new Observable<T>(observer => {
            const abort = new AbortController();
            fetch(url, { signal: abort.signal })
              .then(async response => {
                if (!response.ok) throw new Error('Candidate HTTP ' + response.status);
                return response.json() as Promise<T>;
              })
              .then(
                value => {
                  observer.next(value);
                  observer.complete();
                },
                error => observer.error(error)
              );
            return () => abort.abort();
          })
      }
    });
    return new Promise((resolve, reject) => {
      this.rejectPending = reject;
      const subscription = source
        .candidates(scope, limit)
        .pipe(take(1))
        .subscribe({
          next: set => {
            if (this.destroyed || generation !== this.generation) return;
            this.rejectPending = null;
            this.panel.replaceChildren();
            const heading = this.panel.ownerDocument.createElement('h2');
            heading.textContent = 'Possible turns — world ' + set.simulationId + ', week ' + set.week;
            this.panel.append(heading);
            this.panel.dataset['basis'] = set.basisToken;
            for (const candidate of set.candidates) {
              const card = this.panel.ownerDocument.createElement('article');
              card.className = 'candidate';
              const title = this.panel.ownerDocument.createElement('h3');
              title.textContent = candidate.title;
              const summary = this.panel.ownerDocument.createElement('p');
              summary.textContent = candidate.summary;
              const evidence = this.panel.ownerDocument.createElement('p');
              evidence.textContent = candidate.evidenceLabels.join(' · ');
              card.append(title, summary, evidence);
              this.panel.append(card);
            }
            resolve(set);
          },
          error: error => {
            if (generation !== this.generation) return;
            this.rejectPending = null;
            this.panel.textContent = 'Candidate inspection failed.';
            reject(error);
          }
        });
      this.active = subscription.closed ? null : subscription;
    });
  }

  private cancel(): void {
    this.active?.unsubscribe();
    this.active = null;
    this.rejectPending?.(new Error('Candidate inspection was canceled'));
    this.rejectPending = null;
  }

  destroy(): void {
    this.destroyed = true;
    ++this.generation;
    this.cancel();
    this.panel.remove();
  }
}
