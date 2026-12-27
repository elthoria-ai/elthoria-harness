import { Component, OnInit, Input } from '@angular/core';
import { HexGridService, HexCampaignMap } from '../hex-grid.service';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog } from '@angular/material/dialog';
import { ClipboardService } from '../../services/clipboard.service';
import { BrowserFileDownloadService } from '../../services/browser-file-download.service';
import { BrowserTextFileReaderService } from '../../services/browser-text-file-reader.service';

@Component({
  selector: 'app-campaign-map-manager',
  templateUrl: './campaign-map-manager.component.html',
  styleUrls: ['./campaign-map-manager.component.scss']
})
export class CampaignMapManagerComponent implements OnInit {
  @Input() currentMap?: HexCampaignMap;
  
  mapText: string = '';
  parsedMap?: HexCampaignMap;
  validationErrors: string[] = [];
  isValid: boolean = true;
  loading: boolean = false;
  grammarInfo: any;
  
  // Display modes
  showTextEditor: boolean = true;
  showJsonEditor: boolean = false;
  showValidation: boolean = false;

  constructor(
    private hexGridService: HexGridService,
    private snackBar: MatSnackBar,
    private dialog: MatDialog,
    private clipboardService: ClipboardService,
    private browserFileDownloadService: BrowserFileDownloadService,
    private browserTextFileReaderService: BrowserTextFileReaderService
  ) {}

  ngOnInit(): void {
    this.loadGrammarInfo();
    
    if (this.currentMap) {
      this.generateTextFromMap();
    }
  }

  loadGrammarInfo(): void {
    this.hexGridService.getGrammarInfo().subscribe(
      info => {
        this.grammarInfo = info;
      },
      error => {
        this.showError('Failed to load grammar info');
      }
    );
  }

  createNewMap(): void {
    this.loading = true;
    this.hexGridService.createCampaignMapTemplate(10, 10, 'offset-odd-r').subscribe(
      response => {
        if (response.success && response.template) {
          this.currentMap = response.template;
          this.parsedMap = response.template;
          this.generateTextFromMap();
          this.showSuccess('New map template created');
        }
        this.loading = false;
      },
      error => {
        this.showError('Failed to create template');
        this.loading = false;
      }
    );
  }

  parseMap(): void {
    if (!this.mapText.trim()) {
      this.showError('Map text is empty');
      return;
    }

    this.loading = true;
    this.hexGridService.parseAndValidateCampaignMap(this.mapText).subscribe(
      response => {
        if (response.success && response.data) {
          this.parsedMap = response.data;
          this.currentMap = response.data;
          this.isValid = response.valid ?? true;
          this.validationErrors = response.validationErrors || [];
          
          if (this.isValid) {
            this.showSuccess('Map parsed successfully');
          } else {
            this.showWarning('Map parsed with validation errors');
          }
        } else {
          this.showError(response.error || 'Parse failed');
        }
        this.loading = false;
      },
      error => {
        this.showError('Failed to parse map: ' + (error.error?.error || error.message));
        this.loading = false;
      }
    );
  }

  generateTextFromMap(): void {
    if (!this.currentMap) {
      this.showError('No map data to generate');
      return;
    }

    this.loading = true;
    this.hexGridService.generateCampaignMapText(this.currentMap).subscribe(
      response => {
        if (response.success && response.mapText) {
          this.mapText = response.mapText;
          this.showSuccess('Map text generated successfully');
        } else {
          this.showError(response.error || 'Generation failed');
        }
        this.loading = false;
      },
      error => {
        this.showError('Failed to generate text');
        this.loading = false;
      }
    );
  }

  validateMap(): void {
    if (!this.currentMap) {
      this.showError('No map data to validate');
      return;
    }

    this.loading = true;
    this.hexGridService.validateCampaignMap(this.currentMap).subscribe(
      response => {
        this.isValid = response.valid;
        this.validationErrors = response.errors;
        this.showValidation = true;
        
        if (this.isValid) {
          this.showSuccess('Map is valid');
        } else {
          this.showWarning(`Map has ${this.validationErrors.length} validation error(s)`);
        }
        this.loading = false;
      },
      error => {
        this.showError('Failed to validate map');
        this.loading = false;
      }
    );
  }

  downloadMapText(): void {
    if (!this.mapText) {
      this.showError('No map text to download');
      return;
    }

    const downloaded = this.browserFileDownloadService.downloadBlob(
      new Blob([this.mapText], { type: 'text/plain' }),
      `${this.currentMap?.header?.title || 'map'}.hexmap`
    );
    if (downloaded) {
      this.showSuccess('Map downloaded');
    } else {
      this.showError('Unable to download the map in this browser');
    }
  }

  uploadMapText(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;

    const file = input.files[0];
    this.browserTextFileReaderService.readText(file).then(
      text => {
        this.mapText = text;
        this.parseMap();
        this.showSuccess('Map file loaded');
      },
      () => this.showError('Failed to read file')
    );
  }

  copyToClipboard(): void {
    this.clipboardService.copyText(this.mapText).then(
      () => this.showSuccess('Map text copied to clipboard'),
      () => this.showError('Failed to copy to clipboard')
    );
  }

  toggleView(view: 'text' | 'json' | 'validation'): void {
    this.showTextEditor = view === 'text';
    this.showJsonEditor = view === 'json';
    this.showValidation = view === 'validation';
  }

  private showSuccess(message: string): void {
    this.snackBar.open(message, 'Close', {
      duration: 3000,
      panelClass: ['success-snackbar']
    });
  }

  private showError(message: string): void {
    this.snackBar.open(message, 'Close', {
      duration: 5000,
      panelClass: ['error-snackbar']
    });
  }

  private showWarning(message: string): void {
    this.snackBar.open(message, 'Close', {
      duration: 4000,
      panelClass: ['warning-snackbar']
    });
  }
}
