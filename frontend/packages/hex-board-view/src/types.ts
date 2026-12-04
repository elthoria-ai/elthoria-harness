/** The six directions used by the legacy flat-top campaign renderer. */
export enum HexDirection {
  North = 'NORTH',
  NorthEast = 'NORTHEAST',
  SouthEast = 'SOUTHEAST',
  South = 'SOUTH',
  SouthWest = 'SOUTHWEST',
  NorthWest = 'NORTHWEST'
}

export type CoordinateSystem = 'odd-q' | 'odd-r';
/** Pointy-top odd-r uses EAST/WEST instead of NORTH/SOUTH. */
export type BoardDirection = HexDirection | 'EAST' | 'WEST';
export interface HexCoordinate { readonly x: number; readonly y: number; }
export interface DirectionalCoordinate { readonly direction: HexDirection; readonly center: HexCoordinate; }

/** Only the document capability the drawer needs; no Angular service dependency. */
export interface HexDocumentPort {
  createElement<K extends keyof HTMLElementTagNameMap>(tagName: K): HTMLElementTagNameMap[K];
}

export interface HexLocationView {
  readonly name?: string | null;
  readonly description?: string | null;
  readonly type?: string | null;
}
export interface HexTileView extends HexCoordinate { readonly location: HexLocationView | null; }

export interface HexBoardTile extends HexCoordinate {
  /** Canonical source coordinate: `${x},${y}`. Never a display-normalized key. */
  readonly coordinate: string;
  readonly terrain: string;
  readonly name: string | null;
}
export interface HexBoardSnapshot {
  readonly schemaVersion: 'elthoria.hex-board.v1';
  readonly mapId: number;
  readonly campaignId: number | null;
  readonly revision: string;
  readonly title: string;
  readonly coordinateSystem: CoordinateSystem;
  readonly tiles: readonly HexBoardTile[];
}

export type HexEditAction = 'edit' | 'add' | 'delete' | 'load' | 'plot';
interface IntentContext extends HexCoordinate {
  readonly mapId: number;
  readonly campaignId: number | null;
  readonly revision: string;
  readonly coordinate: string;
}
/** Requests only. The host authorizes, performs commands and supplies a fresh snapshot. */
export type HexBoardIntent = IntentContext & (
  | { readonly type: 'select' | 'explore' }
  | { readonly type: 'edit'; readonly action: Exclude<HexEditAction, 'add'> }
  | { readonly type: 'edit'; readonly action: 'add'; readonly direction: BoardDirection }
);
export interface DomTileDrawerOptions {
  readonly coordinateSystem?: CoordinateSystem;
  /** Defaults false. Enables legacy edit/load/delete/plot and adjacent-add buttons. */
  readonly controls?: boolean;
}
export interface HexBoardViewOptions {
  readonly document?: HexDocumentPort;
  readonly tileSize?: number;
  readonly controls?: boolean;
  readonly onIntent?: (intent: HexBoardIntent) => void;
}
