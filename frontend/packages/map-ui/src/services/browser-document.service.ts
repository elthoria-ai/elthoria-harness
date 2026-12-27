import { DOCUMENT } from '@angular/common';
import { Inject, Injectable } from '@angular/core';

/**
 * Browser document interaction port for player-level pointer and drag behavior.
 *
 * Global document listeners and hit-testing stay replaceable for SSR, tests,
 * and alternate host shells.
 */
@Injectable({ providedIn: 'root' })
export class BrowserDocumentService {
  constructor(@Inject(DOCUMENT) private readonly document: Document) {}

  listen(type: string, listener: EventListener, options?: boolean | AddEventListenerOptions): () => void {
    if (!this.document) {
      return () => undefined;
    }

    this.document.addEventListener(type, listener, options);
    return () => this.document.removeEventListener(type, listener, options);
  }

  elementFromPoint(x: number, y: number): Element | null {
    return this.document?.elementFromPoint?.(x, y) ?? null;
  }

  createElement<K extends keyof HTMLElementTagNameMap>(tagName: K): HTMLElementTagNameMap[K] {
    return this.document.createElement(tagName);
  }

  getElementById(elementId: string): HTMLElement | null {
    return this.document?.getElementById(elementId) ?? null;
  }

  querySelector<E extends Element = Element>(selector: string): E | null {
    return this.document?.querySelector(selector) as E | null;
  }

  querySelectorAll<E extends Element = Element>(selector: string): NodeListOf<E> {
    return this.document?.querySelectorAll(selector) as NodeListOf<E>;
  }

  getStyleSheets(): StyleSheetList {
    return this.document.styleSheets;
  }

  getSelection(): Selection | null {
    return this.document?.defaultView?.getSelection() ?? null;
  }

  createRange(): Range {
    return this.document.createRange();
  }

  appendToBody(element: Node): boolean {
    if (!this.document?.body) {
      return false;
    }

    this.document.body.appendChild(element);
    return true;
  }

  removeFromBody(element: Node): void {
    element.parentNode?.removeChild(element);
  }

  createTextNode(data: string): Text {
    return this.document.createTextNode(data);
  }

  execCommand(command: string, value?: string): boolean {
    return this.document?.execCommand?.(command, false, value) ?? false;
  }
}
