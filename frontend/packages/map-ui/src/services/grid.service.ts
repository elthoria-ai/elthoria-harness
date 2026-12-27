import { Inject, Injectable, Optional } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, BehaviorSubject } from 'rxjs';
import { map } from 'rxjs/operators';
import { 
  Grid, 
  GridGenerationRequest, 
  GridResponse,
  Quest,
  StoryContext,
  Marker,
  Position
} from '../models/grid.model';
import { ParsedAntlrData, ParsedAntlrDataResponse } from '../models/parsed-antlr-data.model';
import { ELTHORIA_MAP_API_BASE_URL, type ElthoriaApiBaseUrlProvider, resolveElthoriaApiBase } from '../tokens';

@Injectable({
  providedIn: 'root'
})
export class GridService {
  private get gridApiUrl(): string {
    return `${resolveElthoriaApiBase(this.apiBaseUrl)}/grid`;
  }
  private get ttrpgMapApiUrl(): string {
    return `${resolveElthoriaApiBase(this.apiBaseUrl)}/ttrpg-map`;
  }
  private get savedGridsApiUrl(): string {
    return `${resolveElthoriaApiBase(this.apiBaseUrl)}/saved-grids`;
  }

  // Add marker management properties
  private markersSubject = new BehaviorSubject<Map<string, Marker>>(new Map());
  public markers$ = this.markersSubject.asObservable();

  constructor(
    private http: HttpClient,
    @Optional() @Inject(ELTHORIA_MAP_API_BASE_URL) private apiBaseUrl?: ElthoriaApiBaseUrlProvider
  ) { }

  /**
   * Add NPC to grid at position
   */
  addNPCToGrid(gridId: string, npcId: number, x: number, y: number): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.gridApiUrl}/${gridId}/add-npc`,
      { npcId, x, y }
    );
  }

  /**
   * Replace CR marker with NPC
   */
  replaceCRMarkerWithNPC(gridId: string, markerId: string, npcId: number): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.gridApiUrl}/${gridId}/replace-marker/${markerId}`,
      { npcId }
    );
  }

  /**
   * Generate a new grid with provided parameters
   */
  generateGrid(request: GridGenerationRequest): Observable<GridResponse> {
    return this.http.post<GridResponse>(`${this.gridApiUrl}/generate`, request);
  }

  /**
   * Generate a random grid with default or specified parameters
   */
  generateRandomGrid(
    width?: number, 
    height?: number, 
    type?: string, 
    algorithm?: string,
    storyTheme?: string,
    generateStory?: boolean,
    generateQuests?: boolean
  ): Observable<GridResponse> {
    let url = `${this.gridApiUrl}/random`;
    
    // Add optional parameters
    const params: string[] = [];
    if (width) params.push(`width=${width}`);
    if (height) params.push(`height=${height}`);
    if (type) params.push(`type=${type}`);
    if (algorithm) params.push(`algorithm=${algorithm}`);
    if (storyTheme) params.push(`storyTheme=${encodeURIComponent(storyTheme)}`);
    if (generateStory !== undefined) params.push(`generateStory=${generateStory}`);
    if (generateQuests !== undefined) params.push(`generateQuests=${generateQuests}`);
    
    if (params.length > 0) {
      url += '?' + params.join('&');
    }
    
    return this.http.get<GridResponse>(url);
  }

  /**
   * Regenerate story and quests for an existing grid
   */
  regenerateStoryAndQuests(gridId: string, storyTheme?: string): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.gridApiUrl}/${gridId}/regenerate-story-quests`,
      { storyTheme }
    );
  }

  /**
   * Generate a random TTRPG map with default or specified parameters
   */
  generateRandomTTRPGMap(
    width?: number, 
    height?: number, 
    title?: string, 
    author?: string, 
    campaign?: string, 
    algorithm?: string
  ): Observable<any> {
    let url = `${this.gridApiUrl}/random-ttrpg`;
    
    // Add optional parameters
    const params: string[] = [];
    if (width) params.push(`width=${width}`);
    if (height) params.push(`height=${height}`);
    if (title) params.push(`title=${encodeURIComponent(title)}`);
    if (author) params.push(`author=${encodeURIComponent(author)}`);
    if (campaign) params.push(`campaign=${encodeURIComponent(campaign)}`);
    if (algorithm) params.push(`algorithm=${algorithm}`);
    
    if (params.length > 0) {
      url += '?' + params.join('&');
    }
    
    return this.http.get<any>(url);
  }

  /**
   * Get a grid by ID
   */
  getGrid(gridId: string): Observable<GridResponse> {
    return this.http.get<GridResponse>(`${this.gridApiUrl}/${gridId}`);
  }

  /**
   * Parse ANTLR data for a grid
   */
  parseAntlrData(gridId: string): Observable<ParsedAntlrDataResponse> {
    return this.http.get<ParsedAntlrDataResponse>(`${this.gridApiUrl}/${gridId}/parse-antlr`);
  }

  /**
   * Get ANTLR text representation of a grid by ID (for saved grids)
   */
  getAntlrText(gridId: string): Observable<{ gridId: string; antlrText: string }> {
    return this.http.get<{ gridId: string; antlrText: string }>(`${this.gridApiUrl}/${gridId}/antlr-text`);
  }

  /**
   * Get ANTLR text for a grid by sending gridId in request body
   */
  convertGridToAntlrText(grid: Grid): Observable<{ gridId: string; antlrText: string }> {
    return this.http.post<{ gridId: string; antlrText: string }>(`${this.gridApiUrl}/antlr-text`, { gridId: grid.id });
  }

  /**
   * Generate a grid from a map file
   */
  generateFromFile(filePath: string): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.gridApiUrl}/generate-from-file`, 
      { filePath }
    );
  }

  /**
   * Generate a grid from pasted markup text
   */
  generateFromMarkup(markupText: string, type: string = 'dungeon'): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.gridApiUrl}/generate-from-markup`, 
      { markupText, type }
    );
  }

  /**
   * Generate from ANTLR markup
   */
  generateFromAntlrMarkup(antlrText: string, type: string = 'dungeon'): Observable<GridResponse> {
    return this.http.post<GridResponse>(
        `${this.gridApiUrl}/generate-from-antlr`,
        { antlrText, type }
    );
  }

  /**
   * Validate TTRPG map markup
   */
  validateGridMarkup(markupText: string): Observable<any> {
    return this.http.post(
      `${this.gridApiUrl}/validate-markup`,
      { markupText }
    );
  }

  /**
   * Delete a grid by ID
   */
  deleteGrid(gridId: string): Observable<any> {
    return this.http.delete(`${this.gridApiUrl}/${gridId}`);
  }

  /**
   * Save a grid to a file
   */
  saveGridToFile(gridId: string, filePath: string, detailed: boolean = false): Observable<any> {
    return this.http.post(
      `${this.gridApiUrl}/${gridId}/save`, 
      { filePath, detailed }
    );
  }

  /**
   * Save a grid to the database
   */
  saveGridToDatabase(
      gridId: string,
      name: string,
      description: string,
      campaign: string,
      tags: string,
      discoveryState: any,
      boardRevision?: string
  ): Observable<any> {
    const url = `${this.savedGridsApiUrl}/save/${gridId}`;
    const body = {
      name,
      description,
      campaign,
      tags,
      ...(boardRevision === undefined ? {} : { boardRevision }),
      discoveryState: {
        ...discoveryState,
        markers: this.getAllMarkers()
      }
    };
    return this.http.post<any>(url, body);
  }

  /**
   * Get all saved grids from database with pagination
   */
  getDatabaseGrids(page: number = 0, size: number = 20, sort: string = 'updatedAt,desc'): Observable<any> {
    const url = `${this.savedGridsApiUrl}?page=${page}&size=${size}&sort=${sort}`;
    return this.http.get<any>(url);
  }

  /**
   * Get a specific saved grid by ID
   */
  getDatabaseGrid(id: number): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${id}`;
    return this.http.get<any>(url);
  }

  /**
   * Load a saved grid from database into memory
   */
  loadGridFromDatabase(id: number): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${id}/load`;
    return this.http.post<any>(url, {}).pipe(
      map(response => {
        // Marker state is a client draft. Never mutate the loaded response or its canonical metadata.
        if (response.discoveryState && response.discoveryState.markers) {
          const { markers, ...discoveryState } = response.discoveryState;
          this.importMarkers(markers.map((marker: Marker) => ({ ...marker,
            position: marker.position ? { ...marker.position } : marker.position })));
          return { ...response, discoveryState };
        }
        return response;
      })
    );
  }

  /**
   * Update an existing saved grid
   */
  updateGridInDatabase(
      id: number,
      name: string,
      description: string,
      campaign: string,
      tags: string,
      discoveryState: any,
      boardRevision?: string
  ): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${id}`;
    const body = {
      name,
      description,
      campaign,
      tags,
      discoveryState,
      ...(boardRevision === undefined ? {} : { boardRevision })
    };
    return this.http.put<any>(url, body);
  }

  /**
   * Delete a saved grid from database
   */
  deleteGridFromDatabase(id: number): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${id}`;
    return this.http.delete<any>(url);
  }

  /**
   * Search saved grids by name
   */
  searchDatabaseGrids(name: string): Observable<any> {
    const url = `${this.savedGridsApiUrl}/search?name=${encodeURIComponent(name)}`;
    return this.http.get<any>(url);
  }

  /**
   * Get saved grids by campaign
   */
  getDatabaseGridsByCampaign(campaign: string): Observable<any> {
    const url = `${this.savedGridsApiUrl}/campaign/${encodeURIComponent(campaign)}`;
    return this.http.get<any>(url);
  }

  /**
   * Get recent saved grids
   */
  getRecentDatabaseGrids(limit: number = 10): Observable<any> {
    const url = `${this.savedGridsApiUrl}/recent?limit=${limit}`;
    return this.http.get<any>(url);
  }

  /**
   * Export complete grid state
   */
  exportDatabaseGrid(id: number): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${id}/export`;
    return this.http.get<any>(url);
  }

  /**
   * Update only the discovery state for a saved grid
   */
  updateDiscoveryState(gridId: string, discoveryState: any, boardRevision?: string): Observable<any> {
    const url = `${this.savedGridsApiUrl}/${gridId}/discovery-state`;
    return this.http.put<any>(url, { ...discoveryState,
      ...(boardRevision === undefined ? {} : { boardRevision }) });
  }

  // Marker management methods (client-side only)

  /**
   * Add a marker to the grid (client-side only)
   */
  addMarker(gridId: string, marker: Marker): Observable<any> {
    // Return a successful response for API consistency
    return of({ success: true, message: 'Marker added (client-side only)' });
  }

  /**
   * Update an existing marker (client-side only)
   */
  updateMarker(gridId: string, markerId: string, marker: Marker): Observable<any> {
    // Return a successful response for API consistency
    return of({ success: true, message: 'Marker updated (client-side only)' });
  }

  /**
   * Delete a marker (client-side only)
   */
  deleteMarker(gridId: string, markerId: string): Observable<any> {
    // Return a successful response for API consistency
    return of({ success: true, message: 'Marker deleted (client-side only)' });
  }

  /**
   * Get all markers for a grid (client-side only)
   */
  getMarkers(gridId: string): Observable<Marker[]> {
    // Return an empty array for API consistency
    return of([]);
  }

  /**
   * Add a marker to the grid locally (client-side only)
   */
  addMarkerLocally(grid: Grid, marker: Marker): Grid {
    if (!grid) return grid;

    const updatedGrid = { ...grid };
    
    if (!updatedGrid.markers) {
      updatedGrid.markers = {};
    }
    
    updatedGrid.markers[marker.id] = marker;
    
    return updatedGrid;
  }

  /**
   * Remove a marker locally (client-side only)
   */
  removeMarkerLocally(grid: Grid, markerId: string): Grid {
    if (!grid || !grid.markers || !grid.markers[markerId]) return grid;

    const updatedGrid = { ...grid };
    const updatedMarkers = { ...updatedGrid.markers };
    
    delete updatedMarkers[markerId];
    updatedGrid.markers = updatedMarkers;
    
    return updatedGrid;
  }

  /**
   * Clear all markers
   */
  clearAllMarkers(): void {
    if (this.markersSubject) {
      this.markersSubject.next(new Map());
    }
  }

  /**
   * Import markers
   */
  importMarkers(markers: Marker[]): void {
    if (!markers || !this.markersSubject) return;
    const markerMap = new Map<string, Marker>();
    for (const marker of markers) {
      if (marker && marker.id) {
        markerMap.set(marker.id, marker);
      }
    }
    this.markersSubject.next(markerMap);
  }

  /**
   * Get all markers
   */
  getAllMarkers(): Marker[] {
    if (!this.markersSubject) return [];
    return Array.from(this.markersSubject.value.values());
  }

  /**
   * Get marker at position
   */
  getMarkerAt(position: Position): Marker | undefined {
    if (!position || !this.markersSubject) return undefined;
    for (const marker of this.markersSubject.value.values()) {
      if (marker.position && marker.position.x === position.x && marker.position.y === position.y) {
        return marker;
      }
    }
    return undefined;
  }

  /**
   * Remove marker
   */
  removeMarker(markerId: string): void {
    if (!markerId || !this.markersSubject) return;
    const markers = new Map(this.markersSubject.value);
    for (const [key, marker] of markers.entries()) {
      if (marker.id === markerId) {
        markers.delete(key);
        this.markersSubject.next(markers);
        return;
      }
    }
  }

  // TTRPG Map methods

  /**
   * Generate a TTRPG map from an existing grid
   */
  generateTTRPGMapFromGrid(gridId: string, request: any): Observable<any> {
    return this.http.post<any>(
      `${this.ttrpgMapApiUrl}/generate-from-grid/${gridId}`, 
      request
    );
  }

  /**
   * Generate a TTRPG map directly with parameters
   */
  generateTTRPGMapDirect(request: any): Observable<any> {
    return this.http.post<any>(
      `${this.ttrpgMapApiUrl}/generate`, 
      request
    );
  }

  /**
   * Generate a TTRPG map from pasted markup text
   */
  generateTTRPGMapFromMarkup(markupText: string, title: string, author: string, campaign: string): Observable<any> {
    return this.http.post<any>(
      `${this.ttrpgMapApiUrl}/generate-from-markup`, 
      { markupText, title, author, campaign }
    );
  }

  /**
   * Get a TTRPG map by ID
   */
  getTTRPGMap(mapId: string): Observable<any> {
    return this.http.get<any>(`${this.ttrpgMapApiUrl}/${mapId}`);
  }

  /**
   * Validate a TTRPG map against the grammar
   */
  validateTTRPGMap(mapId: string): Observable<any> {
    return this.http.get(`${this.ttrpgMapApiUrl}/${mapId}/validate`);
  }

  /**
   * Validate pasted TTRPG map markup against the grammar
   */
  validateTTRPGMapMarkup(markupText: string): Observable<any> {
    return this.http.post(
      `${this.ttrpgMapApiUrl}/validate-markup`, 
      { markupText }
    );
  }

  /**
   * Delete a TTRPG map by ID
   */
  deleteTTRPGMap(mapId: string): Observable<any> {
    return this.http.delete(`${this.ttrpgMapApiUrl}/${mapId}`);
  }

  /**
   * Save a TTRPG map to a file
   */
  saveTTRPGMapToFile(mapId: string, filePath: string): Observable<any> {
    return this.http.post(
      `${this.ttrpgMapApiUrl}/${mapId}/save`, 
      { filePath }
    );
  }

  /**
   * Export a grid to TTRPG map format
   */
  exportGridToTTRPGMap(gridId: string, title: string, author: string, campaign: string): Observable<any> {
    return this.http.post<any>(
      `${this.gridApiUrl}/${gridId}/export-to-ttrpg`, 
      { title, author, campaign }
    );
  }

  /**
   * Import a TTRPG map to grid format
   */
  importTTRPGMapToGrid(mapId: string): Observable<GridResponse> {
    return this.http.post<GridResponse>(
      `${this.ttrpgMapApiUrl}/${mapId}/import-to-grid`, 
      {}
    );
  }
}
