/**
 * Hex Environment Context Model
 *
 * Captures environment metadata from hex map locations for use in:
 * - Tactical grid generation
 * - AI-assisted encounter design
 * - NPC selection based on terrain/climate
 */

export interface HexEnvironmentContext {
  // Core hex identification
  hexId: string;
  hexCoordinates: { x: number; y: number };

  // Terrain and climate
  terrainType: TerrainType;
  climate?: ClimateType;
  currentWeather?: WeatherType;
  season?: SeasonType;

  // Danger assessment
  dangerLevel: number;  // 1-10 scale

  // Location details
  poiType?: PointOfInterestType;
  poiName?: string;
  poiDescription?: string;

  // Resources and features
  resources?: HexResource[];
  travelModifiers?: TravelModifier[];
  specialFeatures?: string[];

  // Faction presence
  controllingFaction?: string;
  factionInfluence?: number;  // 0-100

  // Linked tactical grid (if already explored)
  linkedGridId?: number;
  explored?: boolean;
  explorationProgress?: number;  // 0-100
}

export type TerrainType =
  | 'plains'
  | 'forest'
  | 'mountain'
  | 'desert'
  | 'swamp'
  | 'arctic'
  | 'volcanic'
  | 'cave'
  | 'dungeon'
  | 'urban'
  | 'coastal'
  | 'ocean'
  | 'hills'
  | 'jungle'
  | 'badlands'
  | 'underground';

export type ClimateType =
  | 'tropical'
  | 'temperate'
  | 'arctic'
  | 'arid'
  | 'mediterranean'
  | 'continental'
  | 'subarctic'
  | 'volcanic';

export type WeatherType =
  | 'clear'
  | 'cloudy'
  | 'rain'
  | 'storm'
  | 'snow'
  | 'blizzard'
  | 'fog'
  | 'hail'
  | 'sandstorm'
  | 'ashfall'
  | 'magical';

export type SeasonType =
  | 'spring'
  | 'summer'
  | 'autumn'
  | 'winter';

export type PointOfInterestType =
  | 'dungeon'
  | 'ruin'
  | 'settlement'
  | 'fortress'
  | 'temple'
  | 'cave'
  | 'landmark'
  | 'resource_node'
  | 'monster_lair'
  | 'shrine'
  | 'portal'
  | 'camp'
  | 'tower'
  | 'mine'
  | 'grove'
  | 'battlefield';

export interface HexResource {
  type: ResourceType;
  name: string;
  abundance: 'scarce' | 'moderate' | 'abundant';
  harvestDifficulty?: number;  // DC for harvesting
}

export type ResourceType =
  | 'minerals'
  | 'herbs'
  | 'game'
  | 'timber'
  | 'water'
  | 'magical_components'
  | 'treasure';

export interface TravelModifier {
  type: 'speed' | 'stealth' | 'perception' | 'navigation';
  modifier: number;
  reason: string;
}

/**
 * Mapping tables for environment-to-grid conversion
 */
export const TERRAIN_TO_BIOME_MAP: Record<TerrainType, string> = {
  plains: 'grassland',
  forest: 'forest',
  mountain: 'mountain',
  desert: 'desert',
  swamp: 'swamp',
  arctic: 'arctic',
  volcanic: 'volcanic',
  cave: 'cave',
  dungeon: 'dungeon',
  urban: 'urban',
  coastal: 'coastal',
  ocean: 'underwater',
  hills: 'hills',
  jungle: 'jungle',
  badlands: 'wasteland',
  underground: 'underdark'
};

export const CLIMATE_TO_SPECIAL_TERRAINS: Record<ClimateType, string[]> = {
  tropical: ['dense_vegetation', 'water_features'],
  temperate: [],
  arctic: ['ice', 'snow', 'frozen_water'],
  arid: ['sand', 'cracked_earth'],
  mediterranean: ['light_vegetation'],
  continental: [],
  subarctic: ['snow', 'permafrost'],
  volcanic: ['lava', 'obsidian', 'ash']
};

export const WEATHER_TO_TERRAIN_EFFECTS: Record<WeatherType, string[]> = {
  clear: [],
  cloudy: [],
  rain: ['slippery', 'mud'],
  storm: ['slippery', 'difficult_terrain', 'lightning_hazard'],
  snow: ['snow', 'cold'],
  blizzard: ['heavy_snow', 'obscured', 'extreme_cold'],
  fog: ['obscured', 'concealment'],
  hail: ['difficult_terrain', 'minor_hazard'],
  sandstorm: ['obscured', 'difficult_terrain', 'abrasive'],
  ashfall: ['obscured', 'difficult_terrain', 'choking'],
  magical: ['wild_magic', 'unpredictable']
};

export const POI_TO_STORY_THEME: Record<PointOfInterestType, string> = {
  dungeon: 'exploration',
  ruin: 'discovery',
  settlement: 'social',
  fortress: 'siege',
  temple: 'divine',
  cave: 'survival',
  landmark: 'mystery',
  resource_node: 'resource',
  monster_lair: 'combat',
  shrine: 'pilgrimage',
  portal: 'planar',
  camp: 'rest',
  tower: 'arcane',
  mine: 'industrial',
  grove: 'nature',
  battlefield: 'warfare'
};

/**
 * Calculate entity scaling based on danger level
 */
/**
 * Neighbor hex info used for context inference.
 */
export interface NeighborHexInfo {
  coordinates: { x: number; y: number };
  terrain?: string;
  location?: any;
  dangerLevel?: number;
  climate?: string;
  description?: string;
  name?: string;
}

export function getDangerScaling(dangerLevel: number): {
  numEntities: number;
  numTraps: number;
  crModifier: number;
} {
  return {
    numEntities: Math.max(1, Math.floor(dangerLevel / 2)),
    numTraps: Math.max(0, Math.floor((dangerLevel - 3) / 2)),
    crModifier: Math.floor((dangerLevel - 5) / 2)
  };
}
