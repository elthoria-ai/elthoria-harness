import { Injectable } from '@angular/core';
import { BrowserDocumentService } from './browser-document.service';
import { BrowserWindowService } from './browser-window.service';

@Injectable({ providedIn: 'root' })
export class BrowserFileDownloadService {
  constructor(
    private readonly browserDocument: BrowserDocumentService,
    private readonly browserWindow: BrowserWindowService
  ) {}

  downloadBlob(blob: Blob, filename: string): boolean {
    const url = this.browserWindow.createObjectUrl(blob);
    if (!url) {
      return false;
    }

    const anchor = this.browserDocument.createElement('a');
    anchor.href = url;
    anchor.download = filename;
    anchor.style.display = 'none';
    if (!this.browserDocument.appendToBody(anchor)) {
      this.browserWindow.revokeObjectUrl(url);
      return false;
    }

    try {
      anchor.click();
      return true;
    } finally {
      this.browserDocument.removeFromBody(anchor);
      this.browserWindow.revokeObjectUrl(url);
    }
  }
}
