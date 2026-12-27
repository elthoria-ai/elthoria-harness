import { Inject, Injectable, Optional } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HexLocation } from '../models/HexLocation';
import { HexMap } from '../models/HexMap';
import { ELTHORIA_MAP_API_BASE_URL, type ElthoriaApiBaseUrlProvider, resolveElthoriaApiBase } from '../tokens';

export interface HexCampaignMap {
  id?: number;
  gameId?: number;
  /** Loaded authoring revision; mandatory when replacing an existing persisted map. */
  boardRevision?: string;
  header?: {
    title?: string;
    created?: string;
    campaign?: string;
    scale?: { value: number; unit: string };
    season?: string;
    date?: string;
  };
  mapDefinition?: {
    coordinateSystem?: string;
    width?: number;
    height?: number;
  };
  hexGrid?: string[][];
  locations?: any[];
  pointsOfInterest?: any[];
  connections?: any[];
  blockers?: any[];
  events?: any[];
  encounters?: any[];
  weather?: any[];
  resources?: any[];
  timeCalendar?: any[];
  visibility?: any[];
  travelModifiers?: any[];
  tacticalInfo?: any[];
  magicalFeatures?: any[];
  factions?: any[];
  regions?: any[];
  metadata?: any[];
}

export interface WorldGenerationConfig {
  width?: number;
  height?: number;
  hexScale?: number;
  seed?: number;
  worldTitle?: string;
  campaignName?: string;
  coordinateSystem?: string;
  theme?: string;
  civilizationDensity?: string;
  magicLevel?: string;
  dangerLevel?: string;
  terrainRoughness?: number;
  moistureLevel?: number;
  temperatureVariation?: number;
  minCities?: number;
  maxCities?: number;
  minVillages?: number;
  maxVillages?: number;
  minFactions?: number;
  maxFactions?: number;
  poiDensity?: number;
  ruinDensity?: number;
  dungeonDensity?: number;
  currentSeason?: string;
  currentDate?: string;
}

export interface WorldGenerationResponse {
  success: boolean;
  worldData?: HexCampaignMap;
  mapText?: string;
  config?: any;
  error?: string;
  timestamp?: number;
}

export interface GenerationOptions {
  themes?: Array<{value: string; label: string}>;
  civilizationDensities?: Array<{value: string; label: string; multiplier: number}>;
  magicLevels?: Array<{value: string; label: string; multiplier: number}>;
  dangerLevels?: Array<{value: string; label: string; multiplier: number}>;
  defaults?: any;
}

export interface CampaignMapResponse {
  success: boolean;
  data?: HexCampaignMap;
  id?: number;
  error?: string;
  timestamp?: number;
}

export interface CampaignMapListResponse {
  success: boolean;
  maps?: Array<{id: number; title: string; campaign: string; lastModified: number}>;
  count?: number;
  timestamp?: number;
}

@Injectable({
  providedIn: 'root'
})
export class HexGridService {
  private get apiUrl(): string {
    return `${resolveElthoriaApiBase(this.apiBaseUrl)}/hex-locations`;
  }
  private get campaignMapUrl(): string {
    return `${resolveElthoriaApiBase(this.apiBaseUrl)}/hex-campaign-maps`;
  }

  constructor(
    private http: HttpClient,
    @Optional() @Inject(ELTHORIA_MAP_API_BASE_URL) private apiBaseUrl?: ElthoriaApiBaseUrlProvider
  ) {}

  // ============================================================================
  // WORLD GENERATION API
  // ============================================================================

  /**
   * Generate a complete procedural world
   */
  generateWorld(config: WorldGenerationConfig): Observable<WorldGenerationResponse> {
    return this.http.post<WorldGenerationResponse>(`${this.campaignMapUrl}/generate-world`, config);
  }

  /**
   * Generate a world with default configuration
   */
  generateDefaultWorld(seed?: number): Observable<WorldGenerationResponse> {
    const body = seed ? { seed } : {};
    return this.http.post<WorldGenerationResponse>(`${this.campaignMapUrl}/generate-world/default`, body);
  }

  /**
   * Get available world generation options
   */
  getGenerationOptions(): Observable<GenerationOptions> {
    return this.http.get<GenerationOptions>(`${this.campaignMapUrl}/generation-options`);
  }

  // ============================================================================
  // LEGACY HEX LOCATION API
  // ============================================================================

  saveMap(map: HexMap): Observable<HexMap> {
    return this.http.post<HexMap>(this.apiUrl + '/map', map);
  }

  updateMap(map: HexMap): Observable<HexMap> {
    return this.http.post<HexMap>(`${this.apiUrl}/map/update`, map);
  }

  getMap(id: number): Observable<HexMap> {
    return this.http.get<HexMap>(`${this.apiUrl}/map/${id}`);
  }

  updateLocation(location: HexLocation): Observable<HexLocation> {
    return this.http.put<HexLocation>(`${this.apiUrl}/${location.id}`, location);
  }

  getAllMaps(): Observable<HexMap[]> {
    return this.http.get<HexMap[]>(`${this.apiUrl}/maps`);
  }

  /**
   * Generate a map with world generation and save to database
   */
  generateAndSaveMap(config: WorldGenerationConfig): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/map/generate`, {
      name: config.worldTitle || 'Generated World',
      description: config.campaignName || 'A procedurally generated world',
      config
    });
  }

  // ============================================================================
  // CAMPAIGN MAP PERSISTENCE API
  // ============================================================================

  saveCampaignMap(mapData: HexCampaignMap): Observable<CampaignMapResponse> {
    return this.http.post<CampaignMapResponse>(`${this.campaignMapUrl}/save`, mapData);
  }

  loadCampaignMap(id: number): Observable<CampaignMapResponse> {
    return this.http.get<CampaignMapResponse>(`${this.campaignMapUrl}/${id}`);
  }

  listCampaignMaps(gameId?: number): Observable<CampaignMapListResponse> {
    const params: any = {};
    if (gameId) {
      params.gameId = gameId;
    }
    return this.http.get<CampaignMapListResponse>(`${this.campaignMapUrl}/list`, { params });
  }

  deleteCampaignMap(id: number): Observable<CampaignMapResponse> {
    return this.http.delete<CampaignMapResponse>(`${this.campaignMapUrl}/${id}`);
  }

  // ============================================================================
  // CAMPAIGN MAP GRAMMAR API
  // ============================================================================

  parseCampaignMap(mapText: string): Observable<CampaignMapResponse> {
    return this.http.post<CampaignMapResponse>(`${this.campaignMapUrl}/parse`, { mapText });
  }

  generateCampaignMapText(mapData: HexCampaignMap): Observable<{success: boolean; mapText?: string; error?: string}> {
    return this.http.post<{success: boolean; mapText?: string; error?: string}>(
      `${this.campaignMapUrl}/generate-text`, 
      mapData
    );
  }

  validateCampaignMap(mapData: HexCampaignMap): Observable<{valid: boolean; errors: string[]}> {
    return this.http.post<{valid: boolean; errors: string[]}>(`${this.campaignMapUrl}/validate`, mapData);
  }

  parseAndValidateCampaignMap(mapText: string): Observable<CampaignMapResponse & {valid?: boolean; validationErrors?: string[]}> {
    return this.http.post<CampaignMapResponse & {valid?: boolean; validationErrors?: string[]}>(
      `${this.campaignMapUrl}/parse-and-validate`, 
      { mapText }
    );
  }

  createCampaignMapTemplate(width: number = 10, height: number = 10, coordinateSystem: string = 'offset-odd-r'): Observable<{success: boolean; template?: HexCampaignMap}> {
    return this.http.post<{success: boolean; template?: HexCampaignMap}>(`${this.campaignMapUrl}/template`, {
      width,
      height,
      coordinateSystem
    });
  }

  getGrammarInfo(): Observable<any> {
    return this.http.get<any>(`${this.campaignMapUrl}/grammar-info`);
  }

  // ============================================================================
  // CONVERSION UTILITIES
  // ============================================================================

  convertToCampaignMap(hexMap: HexMap): HexCampaignMap {
    const width = Math.max(...hexMap.hexLocations.map(loc => loc.x), 0) + 1;
    const height = Math.max(...hexMap.hexLocations.map(loc => loc.y), 0) + 1;

    const grid: string[][] = [];
    for (let y = 0; y < height; y++) {
      const row: string[] = [];
      for (let x = 0; x < width; x++) {
        row.push('?');
      }
      grid.push(row);
    }

    hexMap.hexLocations.forEach(loc => {
      if (loc.y >= 0 && loc.y < height && loc.x >= 0 && loc.x < width) {
        grid[loc.y][loc.x] = 'P';
      }
    });

    return {
      header: {
        title: hexMap.name || 'Converted Map',
        created: new Date().toISOString(),
        campaign: 'Campaign'
      },
      mapDefinition: {
        coordinateSystem: 'offset-odd-r',
        width,
        height
      },
      hexGrid: grid,
      locations: hexMap.hexLocations.map(loc => {
        const extLoc = loc as any;
        return {
          id: `loc_${loc.id}`,
          coordinate: `${loc.x},${loc.y}`,
          name: loc.name,
          description: loc.description,
          type: extLoc.type || 'location'
        };
      }),
      pointsOfInterest: [],
      connections: [],
      blockers: [],
      events: [],
      encounters: [],
      regions: [],
      factions: []
    };
  }

  convertFromCampaignMap(campaignMap: HexCampaignMap): HexMap {
    const locations: HexLocation[] = [];

    if (campaignMap.locations) {
      campaignMap.locations.forEach((loc: any) => {
        const [x, y] = loc.coordinate.split(',').map(Number);
        locations.push({
          id: parseInt(loc.id.replace('loc_', '') || '0'),
          x,
          y,
          name: loc.name || '',
          description: loc.description || ''
        } as any);
      });
    }

    return {
      name: campaignMap.header?.title || 'Unnamed Map',
      description: campaignMap.header?.campaign || '',
      hexLocations: locations
    };
  }
}
