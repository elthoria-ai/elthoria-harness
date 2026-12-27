import { BrowserDocumentService } from '../services/browser-document.service';
import { DomTileDrawer as ReusableDomTileDrawer } from '@elthoria/hex-board-view';

/** Keep the campaign app's constructor and editable appearance while using the extracted renderer. */
export class DomTileDrawer extends ReusableDomTileDrawer {
  constructor(container: HTMLElement, tileSize: number, browserDocument: BrowserDocumentService) {
    super(container, tileSize, browserDocument, { controls: true, coordinateSystem: 'odd-q' });
  }
}
