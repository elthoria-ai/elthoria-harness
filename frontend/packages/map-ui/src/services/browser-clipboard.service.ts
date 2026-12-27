import { DOCUMENT } from '@angular/common';
import { Inject, Injectable } from '@angular/core';

/**
 * Browser clipboard capability port for reusable copy/paste workflows.
 *
 * Clipboard API access and platform detection stay behind this adapter so
 * player, authoring, and integration shells can replace browser behavior in
 * tests or alternate hosts.
 */
@Injectable({ providedIn: 'root' })
export class BrowserClipboardService {
  constructor(@Inject(DOCUMENT) private readonly document: Document) {}

  hasWriteText(): boolean {
    return typeof this.clipboard?.writeText === 'function';
  }

  hasReadText(): boolean {
    return typeof this.clipboard?.readText === 'function';
  }

  writeText(text: string): Promise<void> {
    const clipboard = this.clipboard;
    if (!clipboard?.writeText) {
      return Promise.reject(new Error('Clipboard API not available.'));
    }

    return clipboard.writeText(text);
  }

  readText(): Promise<string> {
    const clipboard = this.clipboard;
    if (!clipboard?.readText) {
      return Promise.reject(new Error('Clipboard API not available.'));
    }

    return clipboard.readText();
  }

  isIOS(): boolean {
    const browserWindow = this.document?.defaultView as (Window & { MSStream?: unknown }) | null;
    const userAgent = browserWindow?.navigator?.userAgent ?? '';
    return /iPad|iPhone|iPod/.test(userAgent) && !browserWindow?.MSStream;
  }

  private get clipboard(): Clipboard | undefined {
    return this.document?.defaultView?.navigator?.clipboard;
  }
}
