/**
 * Position on a grid
 */
export interface Position {
  x: number;
  y: number;
}

/**
 * Grid layout types
 */
export type GridType = 'square' | 'hex-pointy' | 'hex-flat';

/**
 * Grid configuration for layout
 */
export interface GridConfig {
  gridType: GridType;
  hexSize?: number; // Size of hex (radius for pointy, side length for flat)
  hexOrientation?: 'pointy' | 'flat';
  offsetType?: 'even-q' | 'odd-q' | 'even-r' | 'odd-r';
}

/**
 * Base class for grid elements
 */
export interface GridElement {
  id: string;
  position: Position;
}

/**
 * Room on the grid
 */
export interface Room {
  id: string;
  description: string;
  positions: Position[];
  centerPosition?: Position;
  properties?: { [key: string]: any };
}

/**
 * Passage connecting areas on the grid
 */
export interface Passage {
  id: string;
  type: string;
  description: string;
  fromPosition?: Position;
  toPosition?: Position;
  bidirectional: boolean;
  status: string;
  symbol?: string;
  width?: number;
  properties?: { [key: string]: any };
}

/**
 * Trap on the grid
 */
export interface Trap extends GridElement {
  type: string;
  description: string;
  properties?: { [key: string]: any };
}

/**
 * Puzzle on the grid
 */
export interface Puzzle extends GridElement {
  type: string;
  description: string;
  properties?: { [key: string]: any };
}

/**
 * Base interactive object
 */
export interface InteractiveObject extends GridElement {
  type: string;
  description: string;
  symbol: string;
  properties?: { [key: string]: any };
}

/**
 * Loot container on the grid
 */
export interface LootContainer extends GridElement {
  description: string;
  items?: string[];
  properties?: { [key: string]: any };
}

// For backwards compatibility
export interface Loot extends LootContainer {
}

/**
 * Item that can be found in the game
 */
export interface Item {
  id: string;
  name: string;
  type?: string;
  rarity?: string;
  properties?: { [key: string]: any };
}

/**
 * Item set with bonuses
 */
export interface ItemSet {
  id: string;
  name: string;
  items: Item[];
  setBonuses: { [itemCount: number]: string };
  properties?: { [key: string]: any };
}

/**
 * Loot table entry
 */
export interface LootEntry {
  id: string;
  chance: number;
  minRolls: number;
  maxRolls: number;
  items: Item[];
  properties?: { [key: string]: any };
}

/**
 * Loot table for random generation
 */
export interface LootTable {
  id: string;
  name: string;
  entries: LootEntry[];
  rarityWeights?: { [rarity: string]: number };
  typeWeights?: { [type: string]: number };
  properties?: { [key: string]: any };
}

/**
 * Magical feature types
 */
export enum MagicalFeatureType {
  ARCANE_RUNE = "arcane_rune",
  SACRED_SHRINE = "sacred_shrine",
  CORRUPTED_AREA = "corrupted_area",
  MAGIC_CIRCLE = "magic_circle",
  PLANAR_GATE = "planar_gate",
  LEY_LINE = "ley_line",
  SUMMONING_CIRCLE = "summoning_circle",
  TELEPORTATION_PAD = "teleportation_pad",
  SCRYING_ORB = "scrying_orb",
  HEALING_FOUNTAIN = "healing_fountain",
  ENERGY_NODE = "energy_node",
  WARD = "ward"
}

/**
 * Magic schools
 */
export enum MagicSchool {
  ABJURATION = "abjuration",
  CONJURATION = "conjuration",
  DIVINATION = "divination",
  ENCHANTMENT = "enchantment",
  EVOCATION = "evocation",
  ILLUSION = "illusion",
  NECROMANCY = "necromancy",
  TRANSMUTATION = "transmutation",
  UNIVERSAL = "universal",
  DIVINE = "divine"
}

/**
 * Magical feature in the dungeon
 */
export interface MagicalFeature extends InteractiveObject {
  magicType: string;
  school: string;
  powerLevel: number;
  isActive: boolean;
  activationMethod: string;
  magicalEffects?: { [key: string]: any };
}

/**
 * Natural feature types
 */
export enum NaturalFeatureType {
  VEGETATION = "vegetation",
  ROCK_FORMATION = "rock_formation",
  CHASM = "chasm",
  BRIDGE = "bridge",
  SLOPE = "slope",
  ALCOVE = "alcove",
  PILLAR = "pillar",
  LEDGE = "ledge",
  STALACTITE = "stalactite",
  STALAGMITE = "stalagmite",
  WATER_FEATURE = "water_feature",
  CRYSTAL_FORMATION = "crystal_formation"
}

/**
 * Natural feature in the dungeon
 */
export interface NaturalFeature extends InteractiveObject {
  featureType: string;
  isObstacle: boolean;
  providesCovers: boolean;
  environmentalEffects?: { [key: string]: string };
}

/**
 * Resource node types
 */
export enum ResourceNodeType {
  METAL_ORE = "metal_ore",
  PRECIOUS_METAL = "precious_metal",
  GEMS = "gems",
  HERBS = "herbs",
  RARE_HERBS = "rare_herbs",
  WOOD = "wood",
  STONE = "stone",
  CRYSTAL = "crystal",
  MAGIC_CRYSTAL = "magic_crystal",
  WATER_SOURCE = "water_source",
  FOSSIL = "fossil",
  ENCHANTED_MATERIAL = "enchanted_material",
  ALCHEMICAL_REAGENT = "alchemical_reagent"
}

/**
 * Resource node that can be harvested
 */
export interface ResourceNode extends InteractiveObject {
  resourceType: string;
  quantity: number;
  maxQuantity: number;
  harvestRequirement: string;
  harvestDifficulty: number;
  lastHarvestTime?: number;
  respawnTime?: number;
}

/**
 * Entity on the grid with enhanced stat system
 */
export interface Entity extends GridElement {
  type: string;
  name?: string;
  symbol?: string;
  properties?: Map<string, string>;

  // Stat block reference or quick stats
  statBlockId?: string;
  challengeRating?: number | string;
  hitPoints?: number;
  currentHp?: number;
  armorClass?: number;

  // Entity type classification - flexible to accept any string
  creatureType?: string;
  size?: string;
  alignment?: string;

  // Instance-specific fields - flexible to accept any string
  status?: string;
  attitude?: string;
  faction?: string;

  // Combat tracking
  initiative?: number;

  // Database references
  npcId?: number;
}

/**
 * Obstacle on the grid
 */
export interface Obstacle {
  id: string;
  type: string;
  positions: Position[];  // Multiple positions for multi-square obstacles
  properties?: { [key: string]: any };  // Properties like size, orientation, etc.
}

/**
 * Categories for furniture items
 */
export enum FurnitureCategory {
  SEATING = "seating",
  STORAGE = "storage",
  SLEEPING = "sleeping",
  TABLE = "table",
  LIGHT = "light",
  DECORATION = "decoration",
  CRAFTING = "crafting",
  RELIGIOUS = "religious",
  MISCELLANEOUS = "misc"
}

/**
 * Furniture extends Obstacle with additional properties
 */
export interface Furniture extends Obstacle {
  category: FurnitureCategory;
  uses?: string[];
  movable: boolean;
  blocksMovement: boolean;
  sizeWidth: number;
  sizeHeight: number;
}

/**
 * Map model with metadata and grid
 */
export interface MapModel {
  title: string;
  author: string;
  campaign: string;
  width: number;
  height: number;
  type: string;
  seed: number;
  algorithm: string;
  parameters?: { [key: string]: any };
  grid?: Grid;
}

/**
 * Room template for generation
 */
export interface RoomTemplate {
  id: string;
  name: string;
  description?: string;
  defaultFloorTerrain?: string;
  elementDistributions?: { [elementType: string]: string };
  properties?: { [key: string]: any };
}

/**
 * Marker on the grid
 */
export interface Marker extends GridElement {
  type: string;
  symbol: string;
  label?: string;
  color?: string;
  notes?: string;
  visible?: boolean;
  zIndex?: number;
  createdAt?: Date;
  updatedAt?: Date;
}

/**
 * Terrain effects that can be applied to terrain types
 */
export enum TerrainEffect {
  DAMAGE = "damage",
  HEALING = "healing",
  SLIPPERY = "slippery",
  SINKING = "sinking",
  SLOW = "slow",
  HASTE = "haste",
  STEALTH = "stealth",
  BURNING = "burning",
  FREEZING = "freezing",
  TOXIC = "toxic",
  DARKNESS = "darkness",
  BLESSED = "blessed",
  CURSED = "cursed"
}

/**
 * Terrain type with properties
 */
export interface TerrainType {
  id: string;
  name: string;
  symbol: string;
  description?: string;
  walkable: boolean;
  transparent: boolean;
  liquid: boolean;
  movementCost: number;
  effects?: TerrainEffect[];
  color?: string;
  textureId?: string;
  properties?: { [key: string]: any };
}

/**
 * Biome types available in the system
 */
export enum BiomeType {
  DUNGEON = "dungeon",
  CAVE = "cave",
  FOREST = "forest",
  DESERT = "desert",
  MOUNTAIN = "mountain",
  SWAMP = "swamp",
  ARCTIC = "arctic",
  VOLCANIC = "volcanic",
  UNDERWATER = "underwater"
}

/**
 * Quest objective types
 */
export enum QuestObjectiveType {
  KILL = "KILL",
  COLLECT = "COLLECT", 
  REACH = "REACH",
  INTERACT = "INTERACT",
  SURVIVE = "SURVIVE",
  ESCORT = "ESCORT",
  SOLVE = "SOLVE",
  DEFEND = "DEFEND",
  REACH_LOCATION = "REACH_LOCATION",
  KILL_ENTITY = "KILL_ENTITY",
  COLLECT_ITEM = "COLLECT_ITEM",
  INTERACT_OBJECT = "INTERACT_OBJECT",
  SOLVE_PUZZLE = "SOLVE_PUZZLE",
  TALK_TO_NPC = "TALK_TO_NPC",
  SURVIVE_TIME = "SURVIVE_TIME",
  ESCORT_NPC = "ESCORT_NPC",
  ACTIVATE_MECHANISM = "ACTIVATE_MECHANISM",
  DISCOVER_SECRET = "DISCOVER_SECRET"
}

/**
 * Quest objective
 */
export interface QuestObjective {
  id: string;
  description: string;
  type: QuestObjectiveType | string;
  targetId?: string;
  targetPosition?: Position;
  targetCount?: number;
  currentCount?: number;
  completed: boolean;
  progressPercentage?: number;
  properties?: { [key: string]: any };
}

/**
 * Quest status
 */
export enum QuestStatus {
  NOT_STARTED = "NOT_STARTED",
  IN_PROGRESS = "IN_PROGRESS",
  COMPLETED = "COMPLETED",
  FAILED = "FAILED",
  ABANDONED = "ABANDONED"
}

/**
 * Quest types
 */
export enum QuestType {
  FETCH = "FETCH",
  KILL = "KILL",
  ESCORT = "ESCORT",
  EXPLORE = "EXPLORE",
  PUZZLE = "PUZZLE",
  SURVIVAL = "SURVIVAL",
  INTERACT = "INTERACT",
  COLLECTION = "COLLECTION",
  BOSS = "BOSS",
  MULTI_STAGE = "MULTI_STAGE"
}

/**
 * Quest model
 */
export interface Quest {
  id: string;
  name: string;
  description: string;
  type: QuestType | string;
  objectives: QuestObjective[];
  rewards?: { [key: string]: any };
  properties?: { [key: string]: string };
  status: QuestStatus | string;
  recommendedLevel: number;
  difficultyRating: number;
  progressPercentage?: number;
}

/**
 * Story element types
 */
export enum StoryElementType {
  ACTOR = "ACTOR",
  LOCATION = "LOCATION",
  OBJECT = "OBJECT",
  EVENT = "EVENT",
  THEME = "THEME",
  ENVIRONMENTAL = "ENVIRONMENTAL"
}

/**
 * Story element
 */
export interface StoryElement {
  id: string;
  name: string;
  type: StoryElementType;
  description: string;
  tags: string[];
  properties: { [key: string]: string };
  requirements?: string[];
  effects?: string[];
}

/**
 * Story context
 */
export interface StoryContext {
  id?: string;
  theme: string;
  setting?: string;
  mainConflict?: string;
  storyElements?: { [id: string]: StoryElement };
  narrativeBeats?: string[];
  properties?: { [key: string]: any };
}

/**
 * Entity stat block definition (from ENTITY_STATS section)
 * Flexible format to accept data from multiple sources
 */
export interface EntityStatBlock {
  id: string;
  name: string;

  // CR can be number or string (e.g., "1/4", "1/2")
  challengeRating?: number | string;
  cr?: string;

  // HP with alternate names
  hitPoints?: number;
  hp?: number;
  hitDice?: string;
  currentHp?: number;
  maxHp?: number;

  // AC with alternate name
  armorClass?: number;
  ac?: number;

  // Size - flexible to accept any string
  size: string;

  // Type - flexible to accept any string
  type: string;

  alignment: string;

  // Ability scores - flexible format
  abilities?: {
    STR?: number;
    DEX?: number;
    CON?: number;
    INT?: number;
    WIS?: number;
    CHA?: number;
    [key: string]: number | undefined;
  };

  // Saves - flexible format
  saves?: {
    fort?: number;
    ref?: number;
    will?: number;
    [key: string]: number | undefined;
  };

  // Movement - can be string or object
  speed?: string | {
    base: number;
    fly?: number;
    swim?: number;
    climb?: number;
    burrow?: number;
  };

  // Skills - flexible format
  skills?: string[] | Array<{
    name: string;
    bonus: number;
  }>;

  // Other properties
  senses?: string;
  languages?: string[];
  immunities?: string[];
  resistances?: string[];
  vulnerabilities?: string[];
  traits?: string[];
  actions?: string[];
  attacks?: string[];
  reactions?: string[];
  legendaryActions?: number;

  // Combat bonuses
  bonuses?: {
    attack?: number;
    damage?: number;
    initiative?: number;
    naturalArmor?: number;
  };

  // Instance properties
  status?: string;
  attitude?: string;
  faction?: string;
  statBlockId?: string;
  position?: { x: number; y: number };
  entityType?: string;
  creatureType?: string;

  // Allow any additional properties
  [key: string]: any;
}

/**
 * Party configuration for encounter balancing
 */
export interface Party {
  size: number;
  level: number;
  difficulty?: 'easy' | 'medium' | 'hard' | 'deadly';
  position?: Position;
  restStatus?: 'fresh' | 'short_rest' | 'long_rest' | 'exhausted';
}

/**
 * Encounter group definition
 */
export interface Encounter {
  id: string;
  name: string;
  entityIds: string[];
  trigger?: 'proximity' | 'time' | 'event' | 'always';
  xpOverride?: number;
  treasure?: string;
}

/**
 * Grid map model
 */
export interface Grid {
  id: string;
  width: number;
  height: number;
  cells: string;

  // Grid type configuration for hex/square support
  gridType?: GridType; // Defaults to 'square' for backward compatibility
  gridConfig?: GridConfig;

  rooms: { [id: string]: Room };
  traps: { [id: string]: Trap };
  puzzles: { [id: string]: Puzzle };
  loot: { [id: string]: LootContainer };
  entities: { [id: string]: Entity };
  objects?: { [id: string]: InteractiveObject };
  obstacles: { [id: string]: Obstacle };
  furniture?: { [id: string]: Furniture };
  passages: { [id: string]: Passage };
  passagePositions?: { [key: string]: string };
  markers?: { [id: string]: Marker };
  entrance?: Position;
  entrancePosition?: Position;
  exit?: Position;
  exitPosition?: Position;
  roomPositions?: { [key: string]: string };
  corridorPositions?: { [passageId: string]: Position[] };
  terrainTypes?: { [id: string]: TerrainType };
  terrainMap?: { [key: string]: string };
  biomeType?: BiomeType | string;
  quests?: Quest[];
  storyContext?: StoryContext;
  narrative?: string;
  properties?: { [key: string]: any };

  // New entity system additions
  party?: Party;
  entityStats?: { [id: string]: EntityStatBlock };
  encounters?: { [id: string]: Encounter };

  // Original ANTLR/DSL text used to generate or describe this grid
  antlrText?: string; // Stores the DSL text for easy player sharing and regeneration
}

/**
 * Request for grid generation
 */
export interface GridGenerationRequest {
  width: number;
  height: number;
  type: string;
  seed: number;
  algorithm: string;
  parameters?: { [key: string]: any };
  storyTheme?: string;
  generateStory?: boolean;
  generateQuests?: boolean;
}

/**
 * Response from a grid generation request
 */
export interface GridGenerationResponse {
  gridId: string;
  grid: Grid;
  antlrRepresentation?: string;
  seed?: number;
  parameters?: { [key: string]: any };
}

// Alias for backwards compatibility
export interface GridResponse extends GridGenerationResponse {
}

/**
 * Request for TTRPG map generation from an existing grid
 */
export interface TTRPGMapGenerationRequest {
  title: string;
  author: string;
  campaign: string;
  parameters: { [key: string]: any };
}

/**
 * Request for TTRPG map direct generation
 */
export interface TTRPGMapDirectGenerationRequest {
  width: number;
  height: number;
  title: string;
  author: string;
  campaign: string;
  seed: number;
  algorithm: string;
  parameters: { [key: string]: any };
}

/**
 * Response from a TTRPG map generation request
 */
export interface TTRPGMapResponse {
  mapId: string;
  content: string;
}

/**
 * Response from a TTRPG map validation request
 */
export interface TTRPGMapValidationResponse {
  mapId: string;
  valid: boolean;
}

/**
 * Discovery state for saved grids
 */
export interface DiscoveryState {
  discoveredCells?: { [key: string]: boolean };
  currentViewCenter?: Position;
  zoomLevel?: number;
  markers?: { [id: string]: Marker };
  fogOfWarEnabled?: boolean;
  visibleCells?: string[];
  currentRoom?: string;
  exploredPassages?: string[];
  accessPoints?: Position[];
  revealedTraps?: { [id: string]: boolean };
  revealedSecrets?: { [id: string]: boolean };
}

/**
 * Saved grid model
 */
export interface SavedGrid {
  id?: number;
  gridId: string;
  name: string;
  description?: string;
  campaign?: string;
  gridType: string;
  width: number;
  height: number;
  seed: number;
  algorithm: string;
  gridData: string;
  ttrpgMapContent?: string;
  discoveryState?: string;
  parameters?: string;
  tags?: string;
  createdAt?: Date;
  updatedAt?: Date;
}

/**
 * Save grid request
 */
export interface SaveGridRequest {
  gridId: string;
  ttrpgMapId?: string;
  name: string;
  description?: string;
  campaign?: string;
  gridType: string;
  seed: number;
  algorithm: string;
  parameters: { [key: string]: any };
  discoveryState?: string;
  tags?: string;
}

/**
 * Load grid response
 */
export interface LoadGridResponse {
  gridId: string;
  grid: Grid;
  name: string;
  discoveryState?: string;
  ttrpgMapContent?: string;
  parameters?: string;
}

/**
 * Grid list response
 */
export interface GridListResponse {
  content: SavedGrid[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

/**
 * Marker type enum
 */
export enum MarkerType {
  PLAYER = 'player',
  IMPORTANT = 'important',
  DANGER = 'danger',
  NOTE = 'note',
  TREASURE = 'treasure',
  KEY = 'key',
  SECRET = 'secret',
  MONSTER = 'monster',
  NPC = 'npc',
  ENTRANCE = 'entrance',
  EXIT = 'exit',
  CUSTOM = 'custom'
}

/**
 * Marker configuration
 */
export interface MarkerConfig {
  label: string;
  symbol: string;
  color: string;
  category: string;
}

/**
 * Marker configurations
 */
export const MARKER_CONFIGS: Record<MarkerType, MarkerConfig> = {
  [MarkerType.PLAYER]: {
    label: 'Player Position',
    symbol: '●',
    color: '#4CAF50',
    category: 'navigation'
  },
  [MarkerType.IMPORTANT]: {
    label: 'Important Location',
    symbol: '★',
    color: '#FFC107',
    category: 'location'
  },
  [MarkerType.DANGER]: {
    label: 'Danger Zone',
    symbol: '⚠',
    color: '#F44336',
    category: 'hazard'
  },
  [MarkerType.NOTE]: {
    label: 'Note/Comment',
    symbol: '📝',
    color: '#2196F3',
    category: 'information'
  },
  [MarkerType.TREASURE]: {
    label: 'Treasure Location',
    symbol: '💎',
    color: '#FFD700',
    category: 'loot'
  },
  [MarkerType.KEY]: {
    label: 'Key Item',
    symbol: '🗝️',
    color: '#9C27B0',
    category: 'item'
  },
  [MarkerType.SECRET]: {
    label: 'Secret',
    symbol: '🔍',
    color: '#795548',
    category: 'hidden'
  },
  [MarkerType.MONSTER]: {
    label: 'Monster Location',
    symbol: '👹',
    color: '#E91E63',
    category: 'enemy'
  },
  [MarkerType.NPC]: {
    label: 'NPC',
    symbol: '👤',
    color: '#00BCD4',
    category: 'character'
  },
  [MarkerType.ENTRANCE]: {
    label: 'Entrance',
    symbol: '🚪',
    color: '#4CAF50',
    category: 'navigation'
  },
  [MarkerType.EXIT]: {
    label: 'Exit',
    symbol: '🚪',
    color: '#F44336',
    category: 'navigation'
  },
  [MarkerType.CUSTOM]: {
    label: 'Custom Marker',
    symbol: '?',
    color: '#9E9E9E',
    category: 'other'
  }
};

/**
 * Marker options
 */
export interface MarkerOptions {
  label?: string;
  notes?: string;
  symbol?: string;
  color?: string;
  visible?: boolean;
}