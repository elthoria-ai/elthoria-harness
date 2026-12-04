import { TacticalGridView } from './tactical-grid-view.js';
import type { TacticalGridRenderState } from './types.js';

export { createTacticalRenderState } from './types.js';
export type { TacticalGridRenderState, TacticalGridPresentation } from './types.js';

export interface TacticalGridElement extends HTMLElement {
  state: TacticalGridRenderState | null;
}

export interface TacticalGridElementRealm {
  readonly HTMLElement: typeof HTMLElement;
  readonly CustomEvent: typeof CustomEvent;
  readonly customElements: CustomElementRegistry;
}

/** Optional explicit browser-only registration. Zero Angular runtime; safe in any DOM realm. */
export async function defineTacticalGridViewElement(
  tagName = 'elthoria-tactical-board-view',
  realm: TacticalGridElementRealm = globalThis as unknown as TacticalGridElementRealm
): Promise<void> {
  if (!realm.customElements || !realm.HTMLElement || !realm.CustomEvent) {
    throw new Error('Custom elements require a browser');
  }
  if (!/^[a-z][a-z0-9]*(?:-[a-z0-9]+)+$/.test(tagName)) {
    throw new TypeError('Invalid tactical element tag');
  }
  if (realm.customElements.get(tagName)) return;

  class TacticalGridElementImpl extends realm.HTMLElement implements TacticalGridElement {
    private value: TacticalGridRenderState | null = null;
    private view: TacticalGridView | null = null;

    get state(): TacticalGridRenderState | null { return this.value; }
    set state(value: TacticalGridRenderState | null) {
      this.value = value;
      this.view?.setState(value);
    }

    connectedCallback(): void {
      if (Object.prototype.hasOwnProperty.call(this, 'state')) {
        const initial = this.state;
        delete (this as { state?: TacticalGridRenderState | null }).state;
        this.value = initial;
      }
      if (this.view) return;
      this.view = new TacticalGridView(this, {
        onIntent: detail => this.dispatchEvent(new realm.CustomEvent('tactical-intent', { detail, bubbles: true, composed: true })),
        onError: detail => this.dispatchEvent(new realm.CustomEvent('tactical-interaction-error', { detail, bubbles: true, composed: true }))
      });
      this.view.setState(this.value);
    }

    disconnectedCallback(): void {
      this.view?.destroy();
      this.view = null;
    }
  }

  realm.customElements.define(tagName, TacticalGridElementImpl);
}
