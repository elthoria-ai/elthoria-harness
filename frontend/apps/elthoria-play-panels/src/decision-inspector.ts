import { Observable, type Subscription } from 'rxjs';
import { WorldDecisionWorkbenchHttpReadSource } from '@elthoria/world-simulation-http';
import {
  createInitialWorldDecisionWorkbenchWorkflowState,
  WorldDecisionWorkbenchWorkflowController,
  type WorldDecisionWorkbenchWorkflowState,
  type WorldDecisionNode,
  type WorldSimulationInspectionScope
} from '@elthoria/world-simulation-api/reasoning-api';

/** Read-only decision inspector. One SDK controller owns scope, validation and cancellation. */
export class DecisionInspector {
  private readonly panel: HTMLElement;
  private controller: WorldDecisionWorkbenchWorkflowController | null = null;
  private subscription: Subscription | null = null;
  private origin: string | null = null;
  private refresh = 0;
  private destroyed = false;
  state: WorldDecisionWorkbenchWorkflowState = createInitialWorldDecisionWorkbenchWorkflowState();

  constructor(document: Document) {
    this.panel = document.createElement('section');
    this.panel.id = 'decision-inspector';
    document.body.append(this.panel);
  }

  inspect(scope: WorldSimulationInspectionScope, apiBaseUrl: string): void {
    if (this.destroyed) throw new Error('Decision inspector is closed');
    if (this.origin !== apiBaseUrl || !this.controller) {
      this.subscription?.unsubscribe();
      this.controller?.destroy();
      this.origin = apiBaseUrl;
      const source = new WorldDecisionWorkbenchHttpReadSource({
        baseUrl: apiBaseUrl + '/api/world-sim',
        transport: {
          get: <T>(url: string) =>
            new Observable<T>(observer => {
              const abort = new AbortController();
              fetch(url, { signal: abort.signal })
                .then(async response => {
                  if (!response.ok) throw new Error('Decision HTTP ' + response.status);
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
      this.controller = new WorldDecisionWorkbenchWorkflowController(source);
      this.subscription = this.controller.state$.subscribe(state => {
        this.state = state;
        this.paint();
      });
    }
    this.controller.synchronize(scope, ++this.refresh);
  }

  private paint(): void {
    this.panel.replaceChildren();
    const doc = this.panel.ownerDocument;
    const heading = doc.createElement('h2');
    heading.textContent = 'Decision workbench — trusted local inspection';
    const status = doc.createElement('p');
    status.textContent = this.state.status + (this.state.error ? ': ' + this.state.error : '');
    this.panel.append(heading, status);
    const workbench = this.state.workbench;
    this.panel.dataset['stale'] = String(this.state.status !== 'ready');
    if (!workbench) return;
    const row = (className: string, label: string) => {
      const value = doc.createElement('p');
      value.className = className;
      value.textContent = label;
      this.panel.append(value);
    };
    row('decision-context', (workbench.title ?? 'Latest saved decisions') + ' — week ' + workbench.week);
    for (const choice of workbench.choices) {
      row('decision-choice', (choice.label ?? choice.id) + ' — ' + (choice.description ?? ''));
      row(
        'decision-source',
        [...choice.sources.eventIds, ...choice.sources.pressurePacketIds, ...choice.sources.situationIds].join(' · ')
      );
      row('decision-score', 'Importance ' + choice.importanceScore + '; magnitude ' + choice.magnitude);
      row('decision-context-labels', [...choice.domains, ...choice.risks, ...choice.opportunities].join(' · '));
      if (choice.visibility) {
        row(
          'decision-visibility',
          [
            choice.visibility.playerKnowledge,
            choice.visibility.revealLevel,
            choice.visibility.presentationMode,
            'score ' + choice.visibility.score,
            ...choice.visibility.reasonTags,
            ...choice.visibility.evidenceLabels
          ]
            .filter(value => value != null)
            .join(' · ')
        );
      }
      if (choice.continuity) {
        row(
          'decision-continuity',
          [
            choice.continuity.source,
            'score ' + choice.continuity.score,
            ...choice.continuity.reasonTags,
            ...choice.continuity.sourceTags
          ]
            .filter(value => value != null)
            .join(' · ')
        );
      }
      // Suggestions are text only: no click handler, command transport or automatic execution.
      if (choice.action.preparable) {
        row('decision-affordance', 'Inert suggested action: ' + choice.action.actionId);
      }
    }
    for (const consequence of workbench.consequences) {
      row('decision-consequence', (consequence.title ?? consequence.id) + ': ' + (consequence.description ?? ''));
    }
    const tree = (node: WorldDecisionNode) => {
      row('decision-tree-node', (node.label ?? node.id ?? 'Decision') + ' — score ' + node.score);
      node.children.forEach(tree);
    };
    if (workbench.decisionTree) tree(workbench.decisionTree);
    for (const risk of workbench.terminalRisks) {
      row(
        'decision-risk',
        (risk.label ?? risk.terminalId) + ' — probability ' + risk.probability + '; ' + risk.drivers.join(' · ')
      );
    }
  }

  destroy(): void {
    this.destroyed = true;
    this.subscription?.unsubscribe();
    this.controller?.destroy();
    this.subscription = null;
    this.controller = null;
    this.state = createInitialWorldDecisionWorkbenchWorkflowState();
    this.panel.remove();
  }
}
