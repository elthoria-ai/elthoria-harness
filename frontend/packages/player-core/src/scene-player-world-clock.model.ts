export type ScenePlayerWorldClockStatus =
  | 'idle'
  | 'loading'
  | 'ready'
  | 'empty'
  | 'error';

export interface ScenePlayerWorldClock {
  readonly simulationId: number;
  readonly gameId: number;
  readonly name: string;
  readonly currentWeek: number;
  readonly season: string;
  readonly simulationStatus: string;
  readonly chaosFactor: number | null;
  readonly metrics: {
    readonly activeAgents: number;
    readonly activeRumors: number;
    readonly activeSecrets: number;
  } | null;
}

export interface ScenePlayerWorldClockState {
  readonly status: ScenePlayerWorldClockStatus;
  readonly clock: ScenePlayerWorldClock | null;
  readonly refreshing: boolean;
  readonly error?: string;
}
