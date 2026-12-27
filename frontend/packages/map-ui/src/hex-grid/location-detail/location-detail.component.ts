import { Component, OnInit, OnDestroy, Inject, Optional } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule, FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogRef, MatDialogModule } from '@angular/material/dialog';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';

// Material imports
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatChipsModule } from '@angular/material/chips';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { HexLocation } from '../../models/HexLocation';
import {
  TerrainType,
  ClimateType,
  WeatherType,
  SeasonType,
  PointOfInterestType
} from '../../models/hex-environment-context';
import { ELTHORIA_HEX_GRID_HOST, type ElthoriaHexGridHost } from '../../tokens';

export interface JournalEntry {
  id?: number;
  title: string;
  content: string;
  createdAt?: string;
  updatedAt?: string;
  [key: string]: any;
}

export interface LocationDetailDialogData {
  location: HexLocation;
}

@Component({
  selector: 'app-location-detail',
  templateUrl: './location-detail.component.html',
  styleUrls: ['./location-detail.component.scss'],
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule,
    MatSliderModule,
    MatIconModule,
    MatDividerModule,
    MatExpansionModule,
    MatChipsModule,
    MatTooltipModule,
    MatProgressSpinnerModule
  ]
})
export class LocationDetailComponent implements OnInit, OnDestroy {
  form: FormGroup;
  isNew: boolean = true;
  location: HexLocation;

  // Journal entries
  journalEntries: JournalEntry[] = [];
  journalLoading = false;
  newJournalTitle = '';
  newJournalContent = '';
  isAddingJournal = false;
  editingJournalId: number | null = null;
  editJournalTitle = '';
  editJournalContent = '';

  private destroy$ = new Subject<void>();

  // Environment options
  terrainTypes: TerrainType[] = [
    'plains', 'forest', 'mountain', 'desert', 'swamp', 'arctic',
    'volcanic', 'cave', 'dungeon', 'urban', 'coastal', 'ocean',
    'hills', 'jungle', 'badlands', 'underground'
  ];

  climateTypes: ClimateType[] = [
    'tropical', 'temperate', 'arctic', 'arid', 'mediterranean',
    'continental', 'subarctic', 'volcanic'
  ];

  weatherTypes: WeatherType[] = [
    'clear', 'cloudy', 'rain', 'storm', 'snow', 'blizzard',
    'fog', 'hail', 'sandstorm', 'ashfall', 'magical'
  ];

  seasonTypes: SeasonType[] = ['spring', 'summer', 'autumn', 'winter'];

  poiTypes: PointOfInterestType[] = [
    'dungeon', 'ruin', 'settlement', 'fortress', 'temple', 'cave',
    'landmark', 'resource_node', 'monster_lair', 'shrine', 'portal',
    'camp', 'tower', 'mine', 'grove', 'battlefield'
  ];

  sizeOptions = ['tiny', 'small', 'medium', 'large', 'huge', 'vast'];
  accessibilityOptions = ['open', 'restricted', 'hidden', 'locked', 'magical', 'dangerous'];
  securityOptions = ['none', 'minimal', 'moderate', 'heavy', 'fortified', 'magical'];

  constructor(
    private fb: FormBuilder,
    public dialogRef: MatDialogRef<LocationDetailComponent>,
    @Inject(MAT_DIALOG_DATA) public data: LocationDetailDialogData,
    @Optional() @Inject(ELTHORIA_HEX_GRID_HOST) private hexHost?: ElthoriaHexGridHost
  ) {
    this.location = data.location;
    this.form = this.fb.group({
      // Core identity
      name: ['', Validators.required],
      description: [''],
      x: [0, Validators.required],
      y: [0, Validators.required],

      // Environment
      type: ['plains'],
      terrainType: ['plains'],
      climate: ['temperate'],
      weather: ['clear'],
      season: ['summer'],
      dangerLevel: [1],

      // Location details
      poiType: [''],
      size: ['medium'],
      accessibility: ['open'],
      security: ['none'],

      // Resources & Features
      resources: [''],
      magicalProperties: [''],
      specialRules: [''],

      // Lore & History
      history: [''],
      reputation: [''],
      timeProperties: [''],

      // Faction
      controllingFaction: [''],
      factionInfluence: [50],

      // Notes
      dmNotes: [''],
      playerNotes: ['']
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  ngOnInit(): void {
    if (this.location) {
      this.isNew = !this.location.id;
      if (this.location.id) {
        this.loadJournalEntries();
      }
      // Patch form with existing location data
      this.form.patchValue({
        name: this.location.name || '',
        description: this.location.description || '',
        x: this.location.x,
        y: this.location.y,
        type: (this.location as any).type || 'plains',
        terrainType: (this.location as any).terrainType || (this.location as any).type || 'plains',
        climate: (this.location as any).climate || 'temperate',
        weather: (this.location as any).weather || 'clear',
        season: (this.location as any).season || 'summer',
        dangerLevel: (this.location as any).dangerLevel || 1,
        poiType: (this.location as any).poiType || '',
        size: (this.location as any).size || 'medium',
        accessibility: (this.location as any).accessibility || 'open',
        security: (this.location as any).security || 'none',
        resources: (this.location as any).resources || '',
        magicalProperties: (this.location as any).magical_properties || (this.location as any).magicalProperties || '',
        specialRules: (this.location as any).special_rules || (this.location as any).specialRules || '',
        history: (this.location as any).history || '',
        reputation: (this.location as any).reputation || '',
        timeProperties: (this.location as any).time_properties || (this.location as any).timeProperties || '',
        controllingFaction: (this.location as any).controllingFaction || '',
        factionInfluence: (this.location as any).factionInfluence || 50,
        dmNotes: (this.location as any).dmNotes || '',
        playerNotes: (this.location as any).playerNotes || ''
      });
    }
  }

  onSubmit(): void {
    if (this.form.valid) {
      const formValue = this.form.value;
      const location: HexLocation = {
        ...this.location,
        name: formValue.name,
        description: formValue.description,
        x: formValue.x,
        y: formValue.y,
        // Extended properties
        type: formValue.terrainType || formValue.type,
        terrainType: formValue.terrainType,
        climate: formValue.climate,
        weather: formValue.weather,
        season: formValue.season,
        dangerLevel: formValue.dangerLevel,
        poiType: formValue.poiType,
        size: formValue.size,
        accessibility: formValue.accessibility,
        security: formValue.security,
        resources: formValue.resources,
        magical_properties: formValue.magicalProperties,
        special_rules: formValue.specialRules,
        history: formValue.history,
        reputation: formValue.reputation,
        time_properties: formValue.timeProperties,
        controllingFaction: formValue.controllingFaction,
        factionInfluence: formValue.factionInfluence,
        dmNotes: formValue.dmNotes,
        playerNotes: formValue.playerNotes
      } as any;

      this.dialogRef.close(location);
    }
  }

  onCancel(): void {
    this.dialogRef.close(null);
  }

  onDelete(): void {
    this.dialogRef.close({ delete: true });
  }

  // ===== Journal Entry Methods =====

  loadJournalEntries(): void {
    if (!this.location?.id || !this.hexHost?.getLocationJournalEntries) return;
    this.journalLoading = true;
    this.hexHost.getLocationJournalEntries(this.location.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: entries => {
          this.journalEntries = entries;
          this.journalLoading = false;
        },
        error: err => {
          console.error('Error loading location journal entries:', err);
          this.journalLoading = false;
        }
      });
  }

  startAddingJournal(): void {
    this.isAddingJournal = true;
    this.newJournalTitle = '';
    this.newJournalContent = '';
  }

  cancelAddingJournal(): void {
    this.isAddingJournal = false;
    this.newJournalTitle = '';
    this.newJournalContent = '';
  }

  createJournalEntry(): void {
    if (!this.location?.id || !this.newJournalTitle.trim() || !this.hexHost?.createLocationJournalEntry) return;
    this.hexHost.createLocationJournalEntry(this.location.id, {
      title: this.newJournalTitle,
      content: this.newJournalContent
    }).pipe(takeUntil(this.destroy$))
      .subscribe({
        next: entry => {
          this.journalEntries.unshift(entry);
          this.cancelAddingJournal();
        },
        error: err => console.error('Error creating journal entry:', err)
      });
  }

  startEditingJournal(entry: JournalEntry): void {
    this.editingJournalId = entry.id ?? null;
    this.editJournalTitle = entry.title;
    this.editJournalContent = entry.content;
  }

  cancelEditingJournal(): void {
    this.editingJournalId = null;
    this.editJournalTitle = '';
    this.editJournalContent = '';
  }

  saveJournalEntry(entry: JournalEntry): void {
    if (!entry.id || !this.hexHost?.updateLocationJournalEntry) return;
    this.hexHost.updateLocationJournalEntry(entry.id, {
      title: this.editJournalTitle,
      content: this.editJournalContent
    }).pipe(takeUntil(this.destroy$))
      .subscribe({
        next: updated => {
          const idx = this.journalEntries.findIndex(e => e.id === updated.id);
          if (idx !== -1) this.journalEntries[idx] = updated;
          this.cancelEditingJournal();
        },
        error: err => console.error('Error updating journal entry:', err)
      });
  }

  deleteJournalEntry(entry: JournalEntry): void {
    if (!entry.id || !this.hexHost?.deleteLocationJournalEntry || !confirm(`Delete "${entry.title}"?`)) return;
    this.hexHost.deleteLocationJournalEntry(entry.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.journalEntries = this.journalEntries.filter(e => e.id !== entry.id);
        },
        error: err => console.error('Error deleting journal entry:', err)
      });
  }

  formatJournalDate(dateString: string | undefined): string {
    if (!dateString) return '';
    const date = new Date(dateString);
    return date.toLocaleDateString() + ' ' + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  // Helper methods for UI
  getTerrainIcon(terrain: string): string {
    const icons: Record<string, string> = {
      plains: 'grass',
      forest: 'park',
      mountain: 'terrain',
      desert: 'wb_sunny',
      swamp: 'water_drop',
      arctic: 'ac_unit',
      volcanic: 'local_fire_department',
      cave: 'explore',
      dungeon: 'castle',
      urban: 'location_city',
      coastal: 'beach_access',
      ocean: 'waves',
      hills: 'landscape',
      jungle: 'forest',
      badlands: 'public',
      underground: 'brightness_3'
    };
    return icons[terrain] || 'terrain';
  }

  get dangerLevelLabel(): string {
    const level = this.form.get('dangerLevel')?.value || 1;
    if (level <= 2) return 'Safe';
    if (level <= 4) return 'Low';
    if (level <= 6) return 'Moderate';
    if (level <= 8) return 'High';
    return 'Deadly';
  }

  get dangerLevelColor(): string {
    const level = this.form.get('dangerLevel')?.value || 1;
    if (level <= 2) return '#4caf50';
    if (level <= 4) return '#8bc34a';
    if (level <= 6) return '#ffeb3b';
    if (level <= 8) return '#ff9800';
    return '#f44336';
  }
}
