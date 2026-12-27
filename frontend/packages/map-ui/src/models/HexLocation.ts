import { TerrainType, ClimateType, PointOfInterestType } from './hex-environment-context';

export interface HexLocation {
  id?: number;
  hexId?: string;
  name: string;
  description: string;
  x: number;
  y: number;
  act?: any;

  // Tactical grid link fields
  linkedGridId?: number;
  poiType?: PointOfInterestType;
  explored?: boolean;
  explorationProgress?: number;

  // Environment context fields
  terrainType?: TerrainType;
  climate?: ClimateType;
  dangerLevel?: number;

  // Exploration state (JSON serialized)
  explorationState?: string;
}
