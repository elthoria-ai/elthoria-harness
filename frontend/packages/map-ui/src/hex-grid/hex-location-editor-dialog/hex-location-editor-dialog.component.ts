import { Component, Inject, OnInit, OnDestroy, Optional } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef, MatDialogModule } from '@angular/material/dialog';
import { Subject, debounceTime, distinctUntilChanged, forkJoin, of } from 'rxjs';
import { takeUntil, catchError } from 'rxjs/operators';

// Material imports
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatSliderModule } from '@angular/material/slider';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatDividerModule } from '@angular/material/divider';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatBadgeModule } from '@angular/material/badge';
import { MatListModule } from '@angular/material/list';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatMenuModule } from '@angular/material/menu';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';

import {
  HexEnvironmentContext,
  TerrainType,
  ClimateType,
  WeatherType,
  SeasonType,
  PointOfInterestType,
  HexResource,
  ResourceType
} from '../../models/hex-environment-context';
import { ClipboardService } from '../../services/clipboard.service';
import { ELTHORIA_HEX_GRID_HOST, type ElthoriaHexGridHost } from '../../tokens';

export type NPC = any;
export type NPCSearchRequest = { namePattern?: string; limit?: number; [key: string]: any };
export type GridSuggestions = any;
export type NPCRecommendation = any;
export type ExplorationAIResponse = any;
export type RPGCharacter = any;
export type GenerationJob = any;

/**
 * A Point of Interest definition for the hex
 */
export interface HexPOI {
  id?: string;
  name: string;
  type: PointOfInterestType;
  description?: string;
  dangerRating?: number;
  discoveryDC?: number;
  secrets?: string[];
  questHooks?: string[];
}

/**
 * A connection/road from this hex
 */
export interface HexConnection {
  id?: string;
  targetHexId?: string;
  targetName?: string;
  type: 'road' | 'path' | 'river' | 'trail';
  travelTime?: string;
  difficulty?: 'easy' | 'moderate' | 'hard' | 'extreme';
  condition?: string;
}

/**
 * An event that can occur in this hex
 */
export interface HexEvent {
  id?: string;
  name: string;
  type: string;
  trigger?: string;
  description?: string;
  effects?: string[];
}

/**
 * NPC association with the hex
 */
export interface HexNPCAssociation {
  npc: NPC;
  role: 'resident' | 'patrol' | 'boss' | 'merchant' | 'quest_giver' | 'wandering';
  quantity: number;
  notes?: string;
}

/**
 * Complete hex location data
 */
export interface HexLocationData {
  // Core identity
  hexId?: string;
  coordinates?: { x: number; y: number };

  // Environment
  environment: Partial<HexEnvironmentContext>;

  // NPCs
  npcs: HexNPCAssociation[];

  // Points of Interest
  pointsOfInterest: HexPOI[];

  // Connections
  connections: HexConnection[];

  // Events
  events: HexEvent[];

  // Resources
  resources: HexResource[];

  // Tactical grid link
  linkedGridId?: number;

  // Raw ANTLR text (if any)
  antlrText?: string;

  // Notes
  dmNotes?: string;
  playerNotes?: string;
}

/**
 * Grid generation parameters. All fields are optional (null = auto/unspecified).
 * When null, the generator will use its own defaults based on terrain, difficulty, etc.
 * Only non-null values are sent to the backend.
 */
export interface GridGenerationParams {
  width: number | null;
  height: number | null;
  algorithm: string | null;
  biomeType: string | null;
  roomSizePreset: string | null;
  maxRooms: number | null;
  connectionDensity: string | null;
  passageWidth: number | null;
  numTraps: number | null;
  numPuzzles: number | null;
  numLoot: number | null;
  numEntities: number | null;
  numObstacles: number | null;
  numFurniture: number | null;
  numMagicalFeatures: number | null;
  numNaturalFeatures: number | null;
  numResourceNodes: number | null;
  entityDistribution: string | null;
  includeBosses: boolean | null;
  bossChance: number | null;
  defaultFloorTerrain: string | null;
  storyMode: string | null;
  storyTheme: string | null;
  questMode: string | null;
  numQuests: number | null;
  questDifficulty: number | null;
}

export interface HexLocationEditorDialogData {
  hexId?: string;
  coordinates?: { x: number; y: number };
  initialData?: Partial<HexLocationData>;
  /** The game ID used for loading journal entries and other game-scoped data */
  campaignId?: number;
  party?: RPGCharacter[];
}

@Component({
  selector: 'app-hex-location-editor-dialog',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatDialogModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatChipsModule,
    MatExpansionModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatCheckboxModule,
    MatButtonToggleModule,
    MatSliderModule,
    MatTabsModule,
    MatTooltipModule,
    MatDividerModule,
    MatSlideToggleModule,
    MatBadgeModule,
    MatListModule,
    MatAutocompleteModule,
    MatProgressSpinnerModule,
    MatMenuModule,
    MatSnackBarModule
  ],
  templateUrl: './hex-location-editor-dialog.component.html',
  styleUrls: ['./hex-location-editor-dialog.component.scss']
})
export class HexLocationEditorDialogComponent implements OnInit, OnDestroy {
  // Location data
  locationData: HexLocationData;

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
  resourceTypes: ResourceType[] = [
    'minerals', 'herbs', 'game', 'timber', 'water', 'magical_components', 'treasure'
  ];

  // NPC search
  npcSearchQuery = '';
  npcSearchResults: NPC[] = [];
  isSearchingNpcs = false;
  private searchSubject = new Subject<string>();

  // UI state
  activeTab = 0;
  showAntlrEditor = false;
  generateMode: 'ai' | 'procedural' = 'ai';

  // New item forms
  newPOI: Partial<HexPOI> = {};
  newConnection: Partial<HexConnection> = {};
  newEvent: Partial<HexEvent> = {};
  newResource: Partial<HexResource> = {};

  // Edit states
  editingPOIIndex: number | null = null;
  editingConnectionIndex: number | null = null;
  editingEventIndex: number | null = null;
  editingResourceIndex: number | null = null;

  // Party data for exploration components
  party: RPGCharacter[] = [];

  // Grid generation parameters — all null = auto (generator picks defaults)
  gridParams: GridGenerationParams = {
    width: null,
    height: null,
    algorithm: null,
    biomeType: null,
    roomSizePreset: null,
    maxRooms: null,
    connectionDensity: null,
    passageWidth: null,
    numTraps: null,
    numPuzzles: null,
    numLoot: null,
    numEntities: null,
    numObstacles: null,
    numFurniture: null,
    numMagicalFeatures: null,
    numNaturalFeatures: null,
    numResourceNodes: null,
    entityDistribution: null,
    includeBosses: null,
    bossChance: null,
    defaultFloorTerrain: null,
    storyMode: null,
    storyTheme: null,
    questMode: null,
    numQuests: null,
    questDifficulty: null
  };

  // Grid param dropdown options
  biomeTypes = [
    { value: 'dungeon', label: 'Dungeon' },
    { value: 'cave', label: 'Cave System' },
    { value: 'forest', label: 'Forest Clearing' },
    { value: 'jungle', label: 'Dense Jungle' },
    { value: 'desert', label: 'Desert Ruins' },
    { value: 'mountain', label: 'Mountain Pass' },
    { value: 'swamp', label: 'Swamp' },
    { value: 'arctic', label: 'Frozen Environment' },
    { value: 'volcanic', label: 'Volcanic Cavern' },
    { value: 'underwater', label: 'Submerged Ruins' },
    { value: 'urban', label: 'City / Urban' },
    { value: 'coastal', label: 'Coastal / Beach' },
    { value: 'grassland', label: 'Grassland / Plains' },
    { value: 'ruins', label: 'Ancient Ruins' },
    { value: 'sewer', label: 'Sewer / Underground' },
    { value: 'ship', label: 'Ship / Vessel' },
    { value: 'planar', label: 'Extraplanar' }
  ];

  algorithmOptions = [
    { value: 'default', label: 'Room & Corridor' },
    { value: 'cellular_automata', label: 'Cellular Automata' },
    { value: 'bsp', label: 'BSP Tree' }
  ];

  storyThemes = [
    { value: '', label: 'Random Theme' },
    { value: 'ancient_curse', label: 'Ancient Curse' },
    { value: 'dragon_lair', label: "Dragon's Lair" },
    { value: 'undead_crypt', label: 'Undead Crypt' },
    { value: 'elemental_temple', label: 'Elemental Temple' },
    { value: 'bandit_hideout', label: 'Bandit Hideout' },
    { value: 'demon_portal', label: 'Demon Portal' },
    { value: 'lost_civilization', label: 'Lost Civilization' },
    { value: 'treasure_vault', label: 'Treasure Vault' },
    { value: 'nature_corruption', label: "Nature's Corruption" },
    { value: 'goblin_warren', label: 'Goblin Warren' }
  ];

  floorTerrainOptions = [
    { value: 'stone_floor', label: 'Stone Floor' },
    { value: 'dirt_floor', label: 'Dirt Floor' },
    { value: 'grass', label: 'Grass' },
    { value: 'sand', label: 'Sand' },
    { value: 'cave_floor', label: 'Cave Floor' },
    { value: 'ice', label: 'Ice' },
    { value: 'water_shallow', label: 'Shallow Water' },
    { value: 'lava_rock', label: 'Lava Rock' }
  ];

  // Generation state
  showGenerationJobsPanel = false;
  generatedGridSuggestions: GridSuggestions | null = null;
  generatedNpcs: NPCRecommendation[] | null = null;

  private destroy$ = new Subject<void>();

  constructor(
    public dialogRef: MatDialogRef<HexLocationEditorDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: HexLocationEditorDialogData,
    private snackBar: MatSnackBar,
    private clipboardService: ClipboardService,
    @Optional() @Inject(ELTHORIA_HEX_GRID_HOST) private hexHost?: ElthoriaHexGridHost
  ) {
    // Initialize party from dialog data
    this.party = data.party || [];

    // Initialize with defaults or provided data
    this.locationData = {
      hexId: data.hexId,
      coordinates: data.coordinates,
      environment: data.initialData?.environment || {
        terrainType: 'plains',
        climate: 'temperate',
        currentWeather: 'clear',
        season: 'summer',
        dangerLevel: 1
      },
      npcs: data.initialData?.npcs || [],
      pointsOfInterest: data.initialData?.pointsOfInterest || [],
      connections: data.initialData?.connections || [],
      events: data.initialData?.events || [],
      resources: data.initialData?.resources || [],
      linkedGridId: data.initialData?.linkedGridId,
      antlrText: data.initialData?.antlrText,
      dmNotes: data.initialData?.dmNotes,
      playerNotes: data.initialData?.playerNotes
    };
  }

  ngOnInit(): void {
    // Set up NPC search with debounce
    this.searchSubject.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntil(this.destroy$)
    ).subscribe(query => {
      this.performNpcSearch(query);
    });

    // Randomize grid generation defaults so fields aren't all 0
    this.randomizeGridParams();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  // ===== NPC Search & Management =====

  onNpcSearchInput(): void {
    this.searchSubject.next(this.npcSearchQuery);
  }

  private performNpcSearch(query: string): void {
    if (!query || query.length < 2) {
      this.npcSearchResults = [];
      return;
    }

    if (!this.hexHost?.searchNpcs) {
      this.npcSearchResults = [];
      return;
    }

    this.isSearchingNpcs = true;
    this.hexHost.searchNpcs(query).pipe(
      takeUntil(this.destroy$)
    ).subscribe({
      next: (results: NPC[]) => {
        this.npcSearchResults = results;
        this.isSearchingNpcs = false;
      },
      error: () => {
        this.npcSearchResults = [];
        this.isSearchingNpcs = false;
      }
    });
  }

  addNpcToLocation(npc: NPC): void {
    // Check if already added
    if (this.locationData.npcs.some(n => n.npc.id === npc.id)) {
      return;
    }

    this.locationData.npcs.push({
      npc,
      role: 'resident',
      quantity: 1
    });

    // Clear search
    this.npcSearchQuery = '';
    this.npcSearchResults = [];
  }

  removeNpc(index: number): void {
    this.locationData.npcs.splice(index, 1);
  }

  getNpcRoleIcon(role: string): string {
    const icons: Record<string, string> = {
      'resident': 'home',
      'patrol': 'directions_walk',
      'boss': 'whatshot',
      'merchant': 'storefront',
      'quest_giver': 'assignment',
      'wandering': 'explore'
    };
    return icons[role] || 'person';
  }

  // ===== POI Management =====

  addPOI(): void {
    if (!this.newPOI.name || !this.newPOI.type) return;

    this.locationData.pointsOfInterest.push({
      id: this.generateId(),
      name: this.newPOI.name,
      type: this.newPOI.type,
      description: this.newPOI.description,
      dangerRating: this.newPOI.dangerRating,
      discoveryDC: this.newPOI.discoveryDC,
      secrets: this.newPOI.secrets || [],
      questHooks: this.newPOI.questHooks || []
    });

    this.newPOI = {};
  }

  editPOI(index: number): void {
    this.editingPOIIndex = index;
    this.newPOI = { ...this.locationData.pointsOfInterest[index] };
  }

  savePOIEdit(): void {
    if (this.editingPOIIndex !== null) {
      this.locationData.pointsOfInterest[this.editingPOIIndex] = {
        ...this.locationData.pointsOfInterest[this.editingPOIIndex],
        ...this.newPOI
      } as HexPOI;
      this.editingPOIIndex = null;
      this.newPOI = {};
    }
  }

  cancelPOIEdit(): void {
    this.editingPOIIndex = null;
    this.newPOI = {};
  }

  removePOI(index: number): void {
    this.locationData.pointsOfInterest.splice(index, 1);
  }

  // ===== Connection Management =====

  addConnection(): void {
    if (!this.newConnection.type) return;

    this.locationData.connections.push({
      id: this.generateId(),
      type: this.newConnection.type,
      targetName: this.newConnection.targetName,
      travelTime: this.newConnection.travelTime,
      difficulty: this.newConnection.difficulty,
      condition: this.newConnection.condition
    });

    this.newConnection = {};
  }

  removeConnection(index: number): void {
    this.locationData.connections.splice(index, 1);
  }

  getConnectionIcon(type: string): string {
    const icons: Record<string, string> = {
      'road': 'add_road',
      'path': 'directions_walk',
      'river': 'water',
      'trail': 'hiking'
    };
    return icons[type] || 'timeline';
  }

  // ===== Event Management =====

  addEvent(): void {
    if (!this.newEvent.name) return;

    this.locationData.events.push({
      id: this.generateId(),
      name: this.newEvent.name,
      type: this.newEvent.type || 'general',
      trigger: this.newEvent.trigger,
      description: this.newEvent.description,
      effects: this.newEvent.effects || []
    });

    this.newEvent = {};
  }

  removeEvent(index: number): void {
    this.locationData.events.splice(index, 1);
  }

  // ===== Resource Management =====

  addResource(): void {
    if (!this.newResource.name || !this.newResource.type) return;

    this.locationData.resources.push({
      type: this.newResource.type,
      name: this.newResource.name,
      abundance: this.newResource.abundance || 'moderate',
      harvestDifficulty: this.newResource.harvestDifficulty
    });

    this.newResource = {};
  }

  removeResource(index: number): void {
    this.locationData.resources.splice(index, 1);
  }

  getResourceIcon(type: ResourceType): string {
    const icons: Record<ResourceType, string> = {
      'minerals': 'diamond',
      'herbs': 'eco',
      'game': 'pets',
      'timber': 'park',
      'water': 'water_drop',
      'magical_components': 'auto_awesome',
      'treasure': 'paid'
    };
    return icons[type] || 'inventory_2';
  }

  // ===== ANTLR Text Generation =====

  generateAntlrText(): void {
    // Generate ANTLR text representation of this hex location
    let text = '';

    const env = this.locationData.environment;

    // Header
    text += `## HEADER\n`;
    text += `Title: ${env.poiName || 'Unnamed Location'}\n`;
    text += `Created: ${new Date().toISOString()}\n`;
    if (env.season) text += `Season: ${env.season}\n`;
    text += `\n`;

    // Location info
    if (this.locationData.coordinates) {
      text += `## LOCATIONS\n`;
      text += `loc_${this.locationData.hexId || 'main'}: ${this.locationData.coordinates.x},${this.locationData.coordinates.y}\n`;
      text += `  name = "${env.poiName || 'Location'}"\n`;
      if (env.terrainType) text += `  type = ${env.terrainType}\n`;
      if (env.poiDescription) text += `  description = "${env.poiDescription}"\n`;
      if (env.dangerLevel) text += `  danger_level = ${env.dangerLevel}\n`;
      if (env.controllingFaction) text += `  faction_control = ${env.controllingFaction}\n`;
      text += `\n`;
    }

    // Points of Interest
    if (this.locationData.pointsOfInterest.length > 0) {
      text += `## POINTS_OF_INTEREST\n`;
      this.locationData.pointsOfInterest.forEach((poi, i) => {
        text += `poi_${i + 1}:\n`;
        text += `  name = "${poi.name}"\n`;
        text += `  poi_type = ${poi.type}\n`;
        if (poi.description) text += `  history = "${poi.description}"\n`;
        if (poi.dangerRating) text += `  danger_rating = ${poi.dangerRating}\n`;
        if (poi.discoveryDC) text += `  discovery_dc = ${poi.discoveryDC}\n`;
        if (poi.secrets && poi.secrets.length > 0) {
          text += `  secrets = [${poi.secrets.map(s => `"${s}"`).join(', ')}]\n`;
        }
        if (poi.questHooks && poi.questHooks.length > 0) {
          text += `  quest_hooks = [${poi.questHooks.map(h => `"${h}"`).join(', ')}]\n`;
        }
        text += `\n`;
      });
    }

    // Connections
    if (this.locationData.connections.length > 0) {
      text += `## CONNECTIONS\n`;
      this.locationData.connections.forEach((conn, i) => {
        text += `path_${i + 1}:\n`;
        text += `  type = ${conn.type}\n`;
        if (conn.targetName) text += `  to_name = "${conn.targetName}"\n`;
        if (conn.travelTime) text += `  travel_time = ${conn.travelTime}\n`;
        if (conn.difficulty) text += `  difficulty = ${conn.difficulty}\n`;
        if (conn.condition) text += `  condition = "${conn.condition}"\n`;
        text += `\n`;
      });
    }

    // Events
    if (this.locationData.events.length > 0) {
      text += `## EVENTS\n`;
      this.locationData.events.forEach((event, i) => {
        text += `event_${i + 1}:\n`;
        text += `  name = "${event.name}"\n`;
        text += `  event_type = ${event.type}\n`;
        if (event.trigger) text += `  trigger = ${event.trigger}\n`;
        if (event.description) text += `  outcome = "${event.description}"\n`;
        if (event.effects && event.effects.length > 0) {
          text += `  effects = [${event.effects.map(e => `"${e}"`).join(', ')}]\n`;
        }
        text += `\n`;
      });
    }

    // Resources
    if (this.locationData.resources.length > 0) {
      text += `## RESOURCES\n`;
      this.locationData.resources.forEach((res, i) => {
        text += `resource_${i + 1}:\n`;
        text += `  name = "${res.name}"\n`;
        text += `  resource_type = ${res.type}\n`;
        text += `  abundance = ${res.abundance}\n`;
        if (res.harvestDifficulty) text += `  harvest_dc = ${res.harvestDifficulty}\n`;
        text += `\n`;
      });
    }

    // NPCs as entity references
    if (this.locationData.npcs.length > 0) {
      text += `## ENTITY_STATS\n`;
      this.locationData.npcs.forEach((npcAssoc, i) => {
        const npc = npcAssoc.npc;
        text += `// NPC: ${npc.name} (${npcAssoc.role}, qty: ${npcAssoc.quantity})\n`;
        text += `npc_${i + 1}: "${npc.name}" cr=${npc.challengeRating || '1'}\n`;
        if (npcAssoc.notes) text += `  // Notes: ${npcAssoc.notes}\n`;
        text += `\n`;
      });
    }

    // DM Notes as metadata
    if (this.locationData.dmNotes) {
      text += `## METADATA\n`;
      text += `notes:\n`;
      text += `  dm_notes = "${this.locationData.dmNotes.replace(/"/g, '\\"')}"\n`;
    }

    this.locationData.antlrText = text;
    this.showAntlrEditor = true;
  }

  copyAntlrToClipboard(): void {
    if (this.locationData.antlrText) {
      this.clipboardService.copyText(this.locationData.antlrText).catch(error => {
        console.error('Failed to copy ANTLR text:', error);
      });
    }
  }

  // ===== Environment Helpers =====

  getTerrainIcon(terrain: TerrainType): string {
    const icons: Record<TerrainType, string> = {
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
    const level = this.locationData.environment.dangerLevel || 1;
    if (level <= 2) return 'Safe';
    if (level <= 4) return 'Low';
    if (level <= 6) return 'Moderate';
    if (level <= 8) return 'High';
    return 'Deadly';
  }

  get dangerLevelColor(): string {
    const level = this.locationData.environment.dangerLevel || 1;
    if (level <= 2) return '#4caf50';
    if (level <= 4) return '#8bc34a';
    if (level <= 6) return '#ffeb3b';
    if (level <= 8) return '#ff9800';
    return '#f44336';
  }

  // ===== Utilities =====

  private generateId(): string {
    return Math.random().toString(36).substring(2, 9);
  }

  // ===== Grid Generation Param Helpers =====

  /**
   * Initialize grid params based on terrain type from the environment tab.
   * Called when terrain changes.
   */
  /** Returns a random integer between min and max (inclusive) */
  private randInt(min: number, max: number): number {
    return Math.floor(Math.random() * (max - min + 1)) + min;
  }

  /** Pick a random element from an array */
  private randPick<T>(arr: T[]): T {
    return arr[Math.floor(Math.random() * arr.length)];
  }

  /**
   * Randomize the content/population fields of gridParams.
   * Generates sensible random values for numeric fields that would otherwise be null/0.
   */
  randomizeGridParams(): void {
    this.gridParams.width = this.gridParams.width ?? this.randInt(15, 40);
    this.gridParams.height = this.gridParams.height ?? this.randInt(15, 40);
    this.gridParams.maxRooms = this.gridParams.maxRooms ?? this.randInt(3, 12);
    this.gridParams.passageWidth = this.gridParams.passageWidth ?? this.randInt(1, 3);
    this.gridParams.numEntities = this.gridParams.numEntities ?? this.randInt(2, 10);
    this.gridParams.numTraps = this.gridParams.numTraps ?? this.randInt(0, 6);
    this.gridParams.numPuzzles = this.gridParams.numPuzzles ?? this.randInt(0, 3);
    this.gridParams.numLoot = this.gridParams.numLoot ?? this.randInt(1, 8);
    this.gridParams.numObstacles = this.gridParams.numObstacles ?? this.randInt(1, 8);
    this.gridParams.numFurniture = this.gridParams.numFurniture ?? this.randInt(1, 8);
    this.gridParams.numMagicalFeatures = this.gridParams.numMagicalFeatures ?? this.randInt(0, 4);
    this.gridParams.numNaturalFeatures = this.gridParams.numNaturalFeatures ?? this.randInt(1, 6);
    this.gridParams.numResourceNodes = this.gridParams.numResourceNodes ?? this.randInt(0, 4);
    this.gridParams.includeBosses = this.gridParams.includeBosses ?? (Math.random() > 0.5);
    this.gridParams.bossChance = this.gridParams.bossChance ?? this.randInt(10, 50);
    this.gridParams.roomSizePreset = this.gridParams.roomSizePreset ?? this.randPick(['tiny', 'small', 'medium', 'large', 'huge']);
    this.gridParams.connectionDensity = this.gridParams.connectionDensity ?? this.randPick(['sparse', 'normal', 'dense']);
    this.gridParams.entityDistribution = this.gridParams.entityDistribution ?? this.randPick(['clustered', 'spread', 'random']);
    this.gridParams.algorithm = this.gridParams.algorithm ?? this.randPick(['default', 'cellular_automata', 'bsp']);
    this.onGridParamsChange();
  }

  initGridParamsFromTerrain(terrain: string): void {
    const terrainDefaults: Record<string, Partial<GridGenerationParams>> = {
      cave: { biomeType: 'cave', defaultFloorTerrain: 'cave_floor', algorithm: 'cellular_automata', maxRooms: 8 },
      dungeon: { biomeType: 'dungeon', defaultFloorTerrain: 'stone_floor', algorithm: 'default', maxRooms: 10 },
      forest: { biomeType: 'forest', defaultFloorTerrain: 'grass', algorithm: 'cellular_automata', maxRooms: 6 },
      jungle: { biomeType: 'jungle', defaultFloorTerrain: 'jungle_floor', algorithm: 'cellular_automata', maxRooms: 6 },
      urban: { biomeType: 'urban', defaultFloorTerrain: 'cobblestone', algorithm: 'default', maxRooms: 12, passageWidth: 2, connectionDensity: 'dense' },
      mountain: { biomeType: 'mountain', defaultFloorTerrain: 'stone_floor', algorithm: 'cellular_automata', maxRooms: 6 },
      desert: { biomeType: 'desert', defaultFloorTerrain: 'sand', algorithm: 'cellular_automata', maxRooms: 5 },
      swamp: { biomeType: 'swamp', defaultFloorTerrain: 'mud', algorithm: 'cellular_automata', maxRooms: 7 },
      arctic: { biomeType: 'arctic', defaultFloorTerrain: 'snow', algorithm: 'cellular_automata', maxRooms: 5 },
      volcanic: { biomeType: 'volcanic', defaultFloorTerrain: 'obsidian', algorithm: 'cellular_automata', maxRooms: 6 },
      underground: { biomeType: 'cave', defaultFloorTerrain: 'cave_floor', algorithm: 'cellular_automata', maxRooms: 8 },
      coastal: { biomeType: 'coastal', defaultFloorTerrain: 'beach_sand', algorithm: 'cellular_automata', maxRooms: 5 },
      hills: { biomeType: 'grassland', defaultFloorTerrain: 'short_grass', algorithm: 'cellular_automata', maxRooms: 6 },
      plains: { biomeType: 'grassland', defaultFloorTerrain: 'short_grass', algorithm: 'cellular_automata', maxRooms: 4 },
      badlands: { biomeType: 'desert', defaultFloorTerrain: 'sand', algorithm: 'cellular_automata', maxRooms: 5 },
      ocean: { biomeType: 'underwater', defaultFloorTerrain: 'shallow_water', algorithm: 'cellular_automata', maxRooms: 4 },
      ruins: { biomeType: 'ruins', defaultFloorTerrain: 'cracked_stone', algorithm: 'default', maxRooms: 8 },
      sewer: { biomeType: 'sewer', defaultFloorTerrain: 'sewer_stone', algorithm: 'default', maxRooms: 10, passageWidth: 1, connectionDensity: 'dense' },
      ship: { biomeType: 'ship', defaultFloorTerrain: 'wooden_deck', algorithm: 'default', maxRooms: 6 },
      planar: { biomeType: 'planar', defaultFloorTerrain: 'void_floor', algorithm: 'cellular_automata', maxRooms: 7 },
      temple: { biomeType: 'ruins', defaultFloorTerrain: 'cracked_stone', algorithm: 'default', maxRooms: 8 },
      crypt: { biomeType: 'dungeon', defaultFloorTerrain: 'stone_floor', algorithm: 'default', maxRooms: 10 },
      graveyard: { biomeType: 'ruins', defaultFloorTerrain: 'cracked_stone', algorithm: 'cellular_automata', maxRooms: 5 },
      farmland: { biomeType: 'grassland', defaultFloorTerrain: 'short_grass', algorithm: 'cellular_automata', maxRooms: 3 },
      harbor: { biomeType: 'coastal', defaultFloorTerrain: 'cobblestone', algorithm: 'default', maxRooms: 8, passageWidth: 2 },
      marketplace: { biomeType: 'urban', defaultFloorTerrain: 'cobblestone', algorithm: 'default', maxRooms: 10, passageWidth: 2, connectionDensity: 'dense' },
      battlefield: { biomeType: 'grassland', defaultFloorTerrain: 'short_grass', algorithm: 'cellular_automata', maxRooms: 4 }
    };

    const defaults = terrainDefaults[terrain] || {};
    this.gridParams = { ...this.gridParams, ...defaults };
    this.randomizeGridParams();
  }

  onTerrainTypeChange(): void {
    const terrain = this.locationData.environment.terrainType;
    if (terrain) {
      this.initGridParamsFromTerrain(terrain);
    }
  }

  /** Returns the effective biome — either explicitly set or inferred from terrain type */
  getEffectiveBiome(): string {
    if (this.gridParams.biomeType) {
      return this.gridParams.biomeType;
    }
    const terrain = (this.locationData.environment.terrainType || '').toLowerCase();
    const terrainToBiome: Record<string, string> = {
      cave: 'cave', dungeon: 'dungeon', forest: 'forest', jungle: 'jungle',
      urban: 'urban', mountain: 'mountain', desert: 'desert', swamp: 'swamp',
      arctic: 'arctic', volcanic: 'volcanic', underground: 'cave',
      coastal: 'coastal', hills: 'grassland', plains: 'grassland',
      badlands: 'desert', ocean: 'underwater', ruins: 'ruins', sewer: 'sewer',
      ship: 'ship', planar: 'planar', temple: 'ruins', crypt: 'dungeon',
      graveyard: 'ruins', farmland: 'grassland', harbor: 'coastal',
      marketplace: 'urban', battlefield: 'grassland'
    };
    return terrainToBiome[terrain] || terrain || 'dungeon';
  }

  /** Creates a new gridParams object reference so OnPush children detect changes */
  onGridParamsChange(): void {
    this.gridParams = { ...this.gridParams };
  }

  clearGridParams(): void {
    Object.keys(this.gridParams).forEach(key => {
      (this.gridParams as any)[key] = null;
    });
    this.onGridParamsChange();
  }

  applySmallDungeonPreset(): void {
    this.clearGridParams();
    Object.assign(this.gridParams, {
      width: 20, height: 20, algorithm: 'default', biomeType: 'dungeon',
      roomSizePreset: 'small', maxRooms: 5, connectionDensity: 'sparse',
      passageWidth: 1, numEntities: 3, defaultFloorTerrain: 'stone_floor'
    });
    this.onGridParamsChange();
  }

  applyLargeCavePreset(): void {
    this.clearGridParams();
    Object.assign(this.gridParams, {
      width: 40, height: 40, algorithm: 'cellular_automata', biomeType: 'cave',
      roomSizePreset: 'large', maxRooms: 15, connectionDensity: 'dense',
      passageWidth: 2, numEntities: 8, numNaturalFeatures: 6,
      defaultFloorTerrain: 'cave_floor', storyMode: 'generate'
    });
    this.onGridParamsChange();
  }

  applyWildernessPreset(): void {
    this.clearGridParams();
    Object.assign(this.gridParams, {
      width: 35, height: 35, algorithm: 'cellular_automata', biomeType: 'forest',
      roomSizePreset: 'large', maxRooms: 4, connectionDensity: 'sparse',
      passageWidth: 2, numEntities: 6, numNaturalFeatures: 8,
      defaultFloorTerrain: 'grass'
    });
    this.onGridParamsChange();
  }

  applySettlementPreset(): void {
    this.clearGridParams();
    Object.assign(this.gridParams, {
      width: 30, height: 30, algorithm: 'default', biomeType: 'dungeon',
      roomSizePreset: 'medium', maxRooms: 12, connectionDensity: 'dense',
      passageWidth: 2, numEntities: 8, numFurniture: 10,
      defaultFloorTerrain: 'stone_floor', storyMode: 'generate', questMode: 'generate'
    });
    this.onGridParamsChange();
  }

  // ===== Generation Handlers =====

  /**
   * Build HexEnvironmentContext from the current locationData.environment
   */
  getEnvironmentContext(): HexEnvironmentContext {
    const env = this.locationData.environment;
    return {
      hexId: this.locationData.hexId || 'unknown',
      hexCoordinates: this.locationData.coordinates || { x: 0, y: 0 },
      terrainType: (env.terrainType as TerrainType) || 'plains',
      climate: env.climate as ClimateType,
      currentWeather: env.currentWeather as WeatherType,
      season: env.season as SeasonType,
      dangerLevel: env.dangerLevel || 1,
      poiType: env.poiType as PointOfInterestType,
      poiName: env.poiName,
      poiDescription: env.poiDescription,
      controllingFaction: env.controllingFaction,
      factionInfluence: env.factionInfluence,
      resources: this.locationData.resources,
      linkedGridId: this.locationData.linkedGridId
    };
  }

  onGridSuggestionsAccepted(suggestions: GridSuggestions): void {
    this.generatedGridSuggestions = suggestions;
  }

  onNPCSelectionAccepted(npcs: NPCRecommendation[]): void {
    this.generatedNpcs = npcs;
  }

  onAntlrGenerated(antlrText: string): void {
    this.locationData.antlrText = antlrText;
  }

  onJobCreated(job: GenerationJob): void {
    this.showGenerationJobsPanel = true;
  }

  /**
   * Called when AI/procedural context override fields change.
   * Updates locationData.environment in real time so the Location tab stays in sync.
   */
  onEnvironmentChanged(overrides: Partial<HexEnvironmentContext>): void {
    if (!overrides) return;
    const env = this.locationData.environment;
    if (overrides.terrainType) env.terrainType = overrides.terrainType;
    if (overrides.climate) env.climate = overrides.climate;
    if (overrides.currentWeather) env.currentWeather = overrides.currentWeather;
    if (overrides.season) env.season = overrides.season;
    if (overrides.poiType) env.poiType = overrides.poiType;
    if (overrides.poiName != null) env.poiName = overrides.poiName;
    if (overrides.poiDescription != null) env.poiDescription = overrides.poiDescription;
    if (overrides.dangerLevel != null) env.dangerLevel = overrides.dangerLevel;
    if (overrides.controllingFaction != null) env.controllingFaction = overrides.controllingFaction;
    if (overrides.factionInfluence != null) env.factionInfluence = overrides.factionInfluence;
  }

  /**
   * Apply ALL generated data from AI/procedural response to the location.
   * - Grid suggestions → stored for grid generation
   * - NPCs → saved to NPC database AND added to location's NPC list
   * - Narrative → saved to DM notes, hooks→events, secrets→POIs
   * - ANTLR text → saved to location
   * - Biome/terrain → updates environment
   */
  onApplyAllToLocation(data: { response: ExplorationAIResponse; environmentOverrides: Partial<HexEnvironmentContext> }): void {
    const response = data.response;
    const envOverrides = data.environmentOverrides;

    // 0. Apply environment overrides to location metadata
    if (envOverrides) {
      const env = this.locationData.environment;
      if (envOverrides.terrainType) {
        env.terrainType = envOverrides.terrainType;
      }
      if (envOverrides.climate) {
        env.climate = envOverrides.climate;
      }
      if (envOverrides.currentWeather) {
        env.currentWeather = envOverrides.currentWeather;
      }
      if (envOverrides.season) {
        env.season = envOverrides.season;
      }
      if (envOverrides.poiType) {
        env.poiType = envOverrides.poiType;
      }
      if (envOverrides.poiName) {
        env.poiName = envOverrides.poiName;
      }
      if (envOverrides.poiDescription) {
        env.poiDescription = envOverrides.poiDescription;
      }
      if (envOverrides.dangerLevel != null) {
        env.dangerLevel = envOverrides.dangerLevel;
      }
      if (envOverrides.controllingFaction) {
        env.controllingFaction = envOverrides.controllingFaction;
      }
      if (envOverrides.factionInfluence != null) {
        env.factionInfluence = envOverrides.factionInfluence;
      }
    }

    // 1. Grid suggestions
    if (response.gridSuggestions) {
      this.generatedGridSuggestions = response.gridSuggestions;

      // Update grid params from suggestions
      if (response.gridSuggestions.biomeType) {
        this.gridParams.biomeType = response.gridSuggestions.biomeType;
      }
      if (response.gridSuggestions.width) {
        this.gridParams.width = response.gridSuggestions.width;
      }
      if (response.gridSuggestions.height) {
        this.gridParams.height = response.gridSuggestions.height;
      }
      if (response.gridSuggestions.storyTheme) {
        this.gridParams.storyTheme = response.gridSuggestions.storyTheme;
      }
      // Trigger change detection for OnPush children
      this.gridParams = { ...this.gridParams };
    }

    // 2. ANTLR text
    if (response.antlrText) {
      this.locationData.antlrText = response.antlrText;
    }

    // 3. Narrative → DM notes + events + POIs
    if (response.narrative) {
      const narrative = response.narrative;

      // Build DM notes from narrative
      const notesParts: string[] = [];
      if (narrative.description) {
        notesParts.push('## Description\n' + narrative.description);
      }
      if (narrative.readAloudText) {
        notesParts.push('## Read Aloud\n' + narrative.readAloudText);
      }
      if (narrative.gmNotes) {
        notesParts.push('## GM Notes\n' + narrative.gmNotes);
      }
      if (narrative.rewards?.length) {
        notesParts.push('## Rewards\n' + narrative.rewards.map(r => '- ' + r).join('\n'));
      }
      if (notesParts.length > 0) {
        this.locationData.dmNotes = notesParts.join('\n\n');
      }

      // Story hooks → location events (override existing)
      if (narrative.hooks?.length) {
        this.locationData.events = [];
        narrative.hooks.forEach(hook => {
          this.locationData.events.push({
            id: 'evt_' + Date.now() + '_' + Math.random().toString(36).substr(2, 6),
            name: hook.length > 60 ? hook.substring(0, 57) + '...' : hook,
            type: 'story_hook',
            description: hook,
            trigger: 'exploration'
          });
        });
      }

      // Secrets → POIs (override existing)
      if (narrative.secrets?.length) {
        this.locationData.pointsOfInterest = [];
        narrative.secrets.forEach(secret => {
          this.locationData.pointsOfInterest.push({
            id: 'poi_' + Date.now() + '_' + Math.random().toString(36).substr(2, 6),
            name: secret.length > 60 ? secret.substring(0, 57) + '...' : secret,
            type: 'landmark',
            description: secret,
            discoveryDC: 15,
            secrets: [secret]
          });
        });
      }

      // Player-facing description
      if (narrative.readAloudText || narrative.description) {
        this.locationData.playerNotes = narrative.readAloudText || narrative.description;
      }
    }

    // 4. NPCs → save to database, then add to location
    if (response.npcRecommendations?.length) {
      this.generatedNpcs = response.npcRecommendations;
      this.saveNPCsToDatabase(response.npcRecommendations);
    }

    // Build summary for notification
    const parts: string[] = [];
    if (response.gridSuggestions) parts.push(`${response.gridSuggestions.width}x${response.gridSuggestions.height} grid`);
    if (response.antlrText) parts.push('ANTLR');
    if (response.narrative) parts.push('narrative');
    if (response.npcRecommendations?.length) parts.push(`${response.npcRecommendations.length} NPCs`);
    this.snackBar.open(
      `Applied: ${parts.join(', ') || 'generated data'}`,
      'Close',
      { duration: 4000 }
    );

    console.log('[HexLocationEditor] Applied all generated data to location:', {
      hasGrid: !!response.gridSuggestions,
      hasAntlr: !!response.antlrText,
      hasNarrative: !!response.narrative,
      npcCount: response.npcRecommendations?.length || 0,
      environmentOverrides: envOverrides,
      locationData: this.locationData
    });
  }

  /**
   * Save NPC recommendations to the NPC database, then add them to this location's NPC list.
   */
  private saveNPCsToDatabase(npcs: NPCRecommendation[]): void {
    const saveObservables = npcs.map(npcRec => {
      // If this NPC already exists in the database, just use it
      if (npcRec.existingNPC && npcRec.npcId) {
        return of(npcRec.existingNPC);
      }

      // Build an NPC model from the recommendation
      const newNPC: NPC = {
        name: npcRec.name,
        type: npcRec.role || 'monster',
        challengeRating: String(npcRec.cr),
        xp: 0,
        size: 'Medium',
        alignment: 'N',
        creatureType: npcRec.role === 'boss' ? 'Boss' : npcRec.role === 'elite' ? 'Elite' : 'Standard',
        initiativeModifier: '+0',
        defense: { ac: 10, flatFootedAc: 10, touchAc: 10, hp: '10', fortitudeSave: 0, reflexSave: 0, willSave: 0, damageReduction: '', immunities: '', resistances: '', vulnerabilities: '' },
        offense: { speed: 30, meleeAttacks: [], rangedAttacks: [], spells: [], specialAttacks: [] },
        statistics: { strength: 10, dexterity: 10, constitution: 10, intelligence: 10, wisdom: 10, charisma: 10, baseAttackBonus: 0, combatManeuverBonus: 0, combatManeuverDefense: 10, feats: [] } as any,
        languages: [],
        combatGear: [],
        otherGear: [],
        description: npcRec.generatedStatBlock || `${npcRec.name} - CR ${npcRec.cr} ${npcRec.role}`,
        fullStatBlockText: npcRec.generatedStatBlock || undefined
      };

      return of(newNPC);
    });

    if (saveObservables.length === 0) return;

    forkJoin(saveObservables).pipe(
      takeUntil(this.destroy$)
    ).subscribe(savedNPCs => {
      // Override existing NPCs - clear the list before adding generated ones
      this.locationData.npcs = [];
      savedNPCs.forEach((savedNPC, index) => {
        const rec = npcs[index];
        const role = rec.role === 'boss' ? 'boss' :
                     rec.role === 'elite' ? 'patrol' :
                     rec.role === 'ally' ? 'quest_giver' :
                     rec.role === 'neutral' ? 'merchant' : 'resident';

        this.locationData.npcs.push({
          npc: savedNPC,
          role: role as any,
          quantity: rec.quantity || 1,
          notes: rec.generatedStatBlock ? 'AI-generated stat block attached' : undefined
        });
      });

      console.log(`[HexLocationEditor] Saved ${savedNPCs.length} NPCs to database and added to location`);
    });
  }

  onJobCompleted(job: GenerationJob): void {
    if (job.antlrText) {
      this.locationData.antlrText = job.antlrText;
    }
  }

  // ===== Dialog Actions =====

  onCancel(): void {
    this.dialogRef.close(null);
  }

  onSave(): void {
    // Include generation results in returned data
    const result: any = {
      ...this.locationData,
      generatedGridSuggestions: this.generatedGridSuggestions,
      generatedNpcs: this.generatedNpcs
    };
    this.snackBar.open('Location saved', 'Close', { duration: 2000 });
    this.dialogRef.close(result);
  }

  // ===== Summary Counts =====

  get totalElements(): number {
    return this.locationData.npcs.length +
           this.locationData.pointsOfInterest.length +
           this.locationData.connections.length +
           this.locationData.events.length +
           this.locationData.resources.length;
  }
}
