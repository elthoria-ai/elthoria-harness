import { DOCUMENT } from '@angular/common';
import { Inject, Injectable } from '@angular/core';

/**
 * Browser window/navigation port for player-facing links and pop-out tools.
 *
 * Components depend on this seam instead of reaching for the global window object,
 * keeping browser-only behavior replaceable for SSR, tests, and host integrations.
 */
@Injectable({ providedIn: 'root' })
export class BrowserWindowService {
  constructor(@Inject(DOCUMENT) private readonly document: Document) {}

  reload(): void {
    this.document?.defaultView?.location.reload();
  }

  getLocationHref(): string | null {
    return this.document?.defaultView?.location?.href ?? null;
  }

  getInnerWidth(): number | null {
    return this.document?.defaultView?.innerWidth ?? null;
  }

  getScreenSize(): { width: number; height: number } | null {
    const screen = this.document?.defaultView?.screen;
    if (!screen) {
      return null;
    }

    return { width: screen.width, height: screen.height };
  }

  isOnline(): boolean {
    return this.document?.defaultView?.navigator?.onLine ?? false;
  }

  vibrate(duration: number): boolean {
    return this.document?.defaultView?.navigator?.vibrate?.(duration) ?? false;
  }

  dispatch(type: string): boolean {
    const browserWindow = this.document?.defaultView;
    if (!browserWindow) {
      return false;
    }

    return browserWindow.dispatchEvent(new browserWindow.Event(type));
  }

  listen(type: string, listener: EventListener, options?: boolean | AddEventListenerOptions): () => void {
    const browserWindow = this.document?.defaultView;
    if (!browserWindow) {
      return () => undefined;
    }

    browserWindow.addEventListener(type, listener, options);
    return () => browserWindow.removeEventListener(type, listener, options);
  }

  open(url: string, target = '_blank', features?: string): Window | null {
    const browserWindow = this.document?.defaultView;
    if (!browserWindow || typeof browserWindow.open !== 'function') {
      return null;
    }

    return browserWindow.open(url, target, features);
  }

  createObjectUrl(blob: Blob): string | null {
    const objectUrlApi = this.document?.defaultView?.URL;
    if (!objectUrlApi || typeof objectUrlApi.createObjectURL !== 'function') {
      return null;
    }

    return objectUrlApi.createObjectURL(blob);
  }

  revokeObjectUrl(url: string): void {
    this.document?.defaultView?.URL?.revokeObjectURL?.(url);
  }
}
