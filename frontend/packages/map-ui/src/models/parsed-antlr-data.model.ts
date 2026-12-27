/**
 * Entity stat block with comprehensive character/creature statistics
 * This is a flexible version that accepts data from both ANTLR parsing and direct construction
 */
export interface EntityStatBlock {
  id: string;
  name: string;
  
  // CR can be string (e.g., "1/4", "1/2") or number
  cr?: string;
  challengeRating?: number | string;
  
  // HP and AC can have different names
  hp?: number;
  hitPoints?: number;
  
  ac?: number;
  armorClass?: number;
  
  hitDice?: string;
  
  size: string;
  type: string;
  alignment: string;
  
  // Ability scores - flexible format
  abilities?: { [key: string]: number } | {
    STR?: number;
    DEX?: number;
    CON?: number;
    INT?: number;
    WIS?: number;
    CHA?: number;
  };
  
  // Saves - flexible format
  saves?: { [key: string]: number } | {
    fort?: number;
    ref?: number;
    will?: number;
  };
  
  // Speed - can be string or object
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
  
  // Instance-specific properties
  currentHp?: number;
  maxHp?: number;
  status?: string;
  attitude?: string;
  faction?: string;
  statBlockId?: string;
  position?: { x: number; y: number };
  entityType?: string;
  creatureType?: string;
  
  // Additional properties
  additionalProperties?: { [key: string]: any };
  properties?: { [key: string]: any };
  
  // Allow any additional properties
  [key: string]: any;
}

/**
 * ParsedAntlrData model - represents parsed ANTLR data from the backend
 */
export interface ParsedAntlrData {
  header?: Record<string, any>;
  entities?: Record<string, any>;
  entityStats?: Record<string, EntityStatBlock>;
  loot?: Record<string, any>;
  traps?: Record<string, any>;
  puzzles?: Record<string, any>;
  rooms?: Record<string, any>;
  passages?: Record<string, any>;
  party?: Record<string, any> | null;
  terrainLegend?: Record<string, string>;
  symbolToEntity?: Record<string, any>;
  markers?: Record<string, any>;
}

/**
 * Response wrapper for parsed ANTLR data endpoint
 */
export interface ParsedAntlrDataResponse {
  gridId: string;
  parsedData: ParsedAntlrData;
}
