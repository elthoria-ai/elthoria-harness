import { InjectionToken } from '@angular/core';
import { Observable } from 'rxjs';

export type ElthoriaApiBaseUrlProvider = string | (() => string);

/**
 * Base URL prefix for Elthoria map/grid REST APIs (without trailing slash).
 * Defaults to '/api'. Hosts running behind a same-origin proxy (such as Kompile
 * Product Chat) can provide a dynamic function returning
 * `/api/agents/chat/product/domain/${runtimeId}/api`.
 */
export const ELTHORIA_MAP_API_BASE_URL = new InjectionToken<ElthoriaApiBaseUrlProvider>(
  'ELTHORIA_MAP_API_BASE_URL',
  { providedIn: 'root', factory: () => '/api' }
);

export function resolveElthoriaApiBase(provider: ElthoriaApiBaseUrlProvider | null | undefined): string {
  const raw = typeof provider === 'function' ? provider() : provider;
  const trimmed = (raw || '/api').trim();
  return trimmed.endsWith('/') ? trimmed.slice(0, -1) : trimmed;
}

export interface HexMapMutationEventLike {
  campaignMapId?: number;
  eventType: string;
}

export interface HexProposalsEventLike {
  mapId?: number;
  proposals?: any[];
  [key: string]: any;
}

export interface ElthoriaHexGridHost {
  getCurrentGameId?(): number | null;
  getCurrentActName?(): Promise<string | null>;
  getCurrentSceneId?(): Promise<number | null>;
  getHexMapMutations?(): Observable<HexMapMutationEventLike>;
  getHexProposals?(): Observable<HexProposalsEventLike>;
  hexWhisper?(x: number, y: number, gameId?: number | null): Promise<string | null>;
  openProposalDialog?(data: any): Observable<any>;
  openLlmPromptDialog?(data: any): Observable<any>;
  openLocationEditorDialog?(data: any): Observable<any>;
  searchNpcs?(query: string): Observable<any[]>;
  getLocationJournalEntries?(locationId: number): Observable<any[]>;
  createLocationJournalEntry?(locationId: number, entry: { title: string; content: string }): Observable<any>;
  updateLocationJournalEntry?(entryId: number, entry: { title: string; content: string }): Observable<any>;
  deleteLocationJournalEntry?(entryId: number): Observable<any>;
}

export const ELTHORIA_HEX_GRID_HOST = new InjectionToken<ElthoriaHexGridHost>('ELTHORIA_HEX_GRID_HOST');

export interface ElthoriaGridDisplayHost {
  openAssetLibrary?(data: any): Observable<any>;
  openSaveAsset?(data: any): Observable<any>;
  createContentAsset?(request: any): Observable<any>;
  hasAssetLibrary?: boolean;
  hasTableRoller?: boolean;
}

export const ELTHORIA_GRID_DISPLAY_HOST = new InjectionToken<ElthoriaGridDisplayHost>('ELTHORIA_GRID_DISPLAY_HOST');
