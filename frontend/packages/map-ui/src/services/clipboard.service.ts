import { Injectable } from '@angular/core';
import { BrowserClipboardService } from './browser-clipboard.service';
import { BrowserDocumentService } from './browser-document.service';

/**
 * Service for handling clipboard operations with mobile-compatible fallbacks.
 *
 * This service provides reliable copy/paste functionality across desktop and mobile browsers,
 * including iOS Safari which has stricter clipboard restrictions.
 *
 * Usage:
 * - copyText(text): Copy text to clipboard
 * - pasteText(): Read text from clipboard
 *
 * Both methods return promises that resolve on success or reject on failure.
 */
@Injectable({
  providedIn: 'root'
})
export class ClipboardService {
  constructor(
    private readonly browserDocument: BrowserDocumentService,
    private readonly browserClipboard: BrowserClipboardService
  ) {}

  /**
   * Copy text to clipboard with mobile-compatible fallback.
   *
   * Strategy:
   * 1. Try modern Clipboard API (works on HTTPS and localhost)
   * 2. Fall back to textarea selection method (works on iOS Safari and older browsers)
   *
   * @param text The text to copy to clipboard
   * @returns Promise that resolves when copy succeeds, rejects on failure
   */
  async copyText(text: string): Promise<void> {
    if (!text) {
      return Promise.reject(new Error('No text provided to copy'));
    }

    // Try modern Clipboard API first
    if (this.browserClipboard.hasWriteText()) {
      try {
        await this.browserClipboard.writeText(text);
        return Promise.resolve();
      } catch (err) {
        console.warn('Clipboard API failed, trying fallback method:', err);
        // If modern API fails, try fallback
        return this.fallbackCopyText(text);
      }
    }

    // If Clipboard API not available, use fallback
    return this.fallbackCopyText(text);
  }

  /**
   * Fallback method for copying text using textarea selection.
   *
   * This method creates a temporary textarea, selects its content, and uses
   * document.execCommand('copy'). It includes special handling for iOS Safari.
   *
   * @param text The text to copy
   * @returns Promise that resolves on success, rejects on failure
   */
  private fallbackCopyText(text: string): Promise<void> {
    return new Promise((resolve, reject) => {
      try {
        // Create textarea element
        const textArea = this.browserDocument.createElement('textarea');
        textArea.value = text;

        // iOS Safari specific styles and properties
        textArea.contentEditable = 'true';
        textArea.readOnly = false;

        // Position off-screen but keep in viewport
        // (iOS Safari requires element to be in viewport)
        textArea.style.position = 'fixed';
        textArea.style.top = '0';
        textArea.style.left = '0';
        textArea.style.width = '2em';
        textArea.style.height = '2em';
        textArea.style.padding = '0';
        textArea.style.border = 'none';
        textArea.style.outline = 'none';
        textArea.style.boxShadow = 'none';
        textArea.style.background = 'transparent';
        textArea.style.opacity = '0';
        textArea.style.pointerEvents = 'none';

        this.browserDocument.appendToBody(textArea);

        // iOS Safari requires specific selection handling
        if (this.browserClipboard.isIOS()) {
          const range = this.browserDocument.createRange();
          range.selectNodeContents(textArea);
          const selection = this.browserDocument.getSelection();
          if (selection) {
            selection.removeAllRanges();
            selection.addRange(range);
          }
          textArea.setSelectionRange(0, text.length);
        } else {
          // Standard selection for other browsers
          textArea.focus();
          textArea.select();
        }

        // Attempt to copy
        const successful = this.browserDocument.execCommand('copy');

        // Clean up
        this.browserDocument.removeFromBody(textArea);

        if (successful) {
          resolve();
        } else {
          reject(new Error('execCommand("copy") returned false'));
        }
      } catch (err) {
        reject(err);
      }
    });
  }

  /**
   * Read text from clipboard.
   *
   * Note: This only works with the modern Clipboard API and requires
   * user permission. The fallback textarea method cannot read clipboard content.
   *
   * @returns Promise that resolves with clipboard text, rejects on failure
   */
  async pasteText(): Promise<string> {
    if (this.browserClipboard.hasReadText()) {
      try {
        const text = await this.browserClipboard.readText();
        return Promise.resolve(text);
      } catch (err) {
        return Promise.reject(new Error('Failed to read clipboard. Permission may be denied.'));
      }
    }

    return Promise.reject(new Error('Clipboard API not available. Paste manually using Ctrl+V or Cmd+V.'));
  }

  /**
   * Check if running on iOS device.
   * Used to apply iOS-specific clipboard handling.
   *
   * @returns true if iOS, false otherwise
   */
  /**
   * Check if Clipboard API is available.
   * Useful for showing/hiding clipboard buttons based on browser support.
   *
   * @returns true if Clipboard API is available
   */
  isClipboardAPIAvailable(): boolean {
    return this.browserClipboard.hasWriteText();
  }
}
