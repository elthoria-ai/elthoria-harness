import { copyBoardSnapshot, HexBoardView } from './hex-board-view.js';
import { HexBoardSnapshot } from './types.js';

export const HEX_BOARD_INTENT_EVENT = 'hex-board-intent';
export interface HexBoardElement extends HTMLElement {
  snapshot: HexBoardSnapshot | null;
  controls: boolean;
}
/** Pass the target window for iframes, tests or hosts with more than one DOM realm. */
export interface HexBoardElementRealm {
  readonly HTMLElement: typeof HTMLElement;
  readonly CustomEvent: typeof CustomEvent;
  readonly customElements: CustomElementRegistry;
}

/** No globals are accessed until this explicit browser-only registration call. */
export function registerHexBoardElement(
  realm: HexBoardElementRealm = globalThis as unknown as HexBoardElementRealm,
  tagName = 'elthoria-hex-board'
): CustomElementConstructor {
  if (!realm.HTMLElement || !realm.CustomEvent || !realm.customElements) {
    throw new Error('registerHexBoardElement requires a browser DOM realm');
  }
  const existing = realm.customElements.get(tagName);
  if (existing) return existing;
  class BoardElement extends realm.HTMLElement implements HexBoardElement {
    private value: HexBoardSnapshot | null = null;
    private enabled = false;
    private view: HexBoardView | null = null;

    get snapshot(): HexBoardSnapshot | null { return this.value; }
    set snapshot(value: HexBoardSnapshot | null) {
      const copy = value === null ? null : copyBoardSnapshot(value);
      this.view?.setSnapshot(copy);
      this.value = copy;
    }
    get controls(): boolean { return this.enabled; }
    set controls(value: boolean) {
      this.enabled = value === true;
      this.view?.setControls(this.enabled);
    }
    connectedCallback(): void {
      if (this.view) return;
      this.view = new HexBoardView(this, {
        controls: this.enabled,
        onIntent: intent => this.dispatchEvent(new realm.CustomEvent(HEX_BOARD_INTENT_EVENT, {
          detail: intent, bubbles: true, composed: true
        }))
      });
      this.view.setSnapshot(this.value);
    }
    disconnectedCallback(): void {
      this.view?.destroy();
      this.view = null;
    }
  }
  realm.customElements.define(tagName, BoardElement);
  return BoardElement;
}
