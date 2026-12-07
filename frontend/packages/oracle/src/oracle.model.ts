export type WorldOracleTableSource = 'mythic' | 'custom' | 'inline';
export type WorldOracleApplyTo = 'world' | 'npc' | 'both';

export interface WorldOracleTable {
  id: string;
  name: string;
  source: WorldOracleTableSource;
  concept: string;
  magnitude: number;
  weight: number;
  applyTo: WorldOracleApplyTo;
  domains: string[];
  entryCount: number;
}

export interface WorldOracleEvent {
  id: string;
  week: number;
  tableId?: string | null;
  tableName?: string | null;
  concept?: string | null;
  focus: string;
  meaning: string;
  entry?: string | null;
  magnitude: number;
  scope: 'world' | 'npc' | string;
  targetId?: string | null;
  targetName?: string | null;
  pressureSource?: string | null;
  chaosAtRoll: number;
  conceptAgentIds: string[];
}

export interface WorldOracleSnapshot {
  simulationId: number;
  chaosFactor: number;
  autoAdjustChaos: boolean;
  tables: WorldOracleTable[];
  recentEvents: WorldOracleEvent[];
}

export interface WorldOracleCatalogs {
  mythicNames: string[];
  customNames: string[];
}

export interface WorldOracleInlineEntry {
  value: string;
  weight: number;
}

export interface WorldOracleTableInjectionRequest {
  source: WorldOracleTableSource;
  name: string;
  concept?: string;
  magnitude: number;
  weight: number;
  applyTo: WorldOracleApplyTo;
  domains: string[];
  entries?: WorldOracleInlineEntry[];
}

export interface WorldOracleTableUpdateRequest {
  concept?: string;
  magnitude?: number;
  weight?: number;
  applyTo?: WorldOracleApplyTo;
  domains?: string[];
}

export interface WorldOracleTableResult {
  tableId: string;
  name: string;
  source?: WorldOracleTableSource;
  concept: string;
  magnitude: number;
  weight?: number;
  applyTo: WorldOracleApplyTo;
  domains?: string[];
  entryCount: number;
  chaosFactor?: number;
}

export interface WorldOracleFateCheckRequest {
  question: string;
  odds: string;
  logAsCanon?: boolean;
}

export interface WorldOracleRandomEventDetail {
  focus: string;
  meaning: string;
  entry?: string | null;
  table?: string | null;
}

export interface WorldOracleFateResult {
  question: string;
  odds: string;
  chaosFactor: number;
  roll: number;
  yesTarget: number;
  answer: string;
  exceptional: boolean;
  randomEvent: boolean;
  randomEventDetail?: WorldOracleRandomEventDetail | null;
  loggedAsCanon: boolean;
  narration: string;
}

export interface WorldOracleChaosRequest {
  level?: number;
  autoAdjust?: boolean;
}

export interface WorldOracleChaosState {
  chaosFactor: number;
  autoAdjustChaos: boolean;
}
